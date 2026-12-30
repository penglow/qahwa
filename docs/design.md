# Design

Approved by Abdullah on 23 December 2026. It rests on the notes in [`research/`](research/README.md); each decision links to its note. Three labels mark how sure we are:

- no label: read in a specification or measured, in the linked note. Times are medians unless they say minimum
- **[idea]**: our own idea, not yet tried
- **[target]**: a number we aim for, not one we measured

All measurements are from Node 22.24.0 with `--liftoff-only` on an Apple M6, while other work ran on the machine.

Qahwa is a general Java compiler. Leet70 is its first user, and nothing in the design may depend on it.

## In short

1. Seven passes. Each method of the student's program is walked a few times after parsing: once for its types, twice for what can be reached and which variables have a value, once to find what it needs, and once to write its code.
2. The library is parsed and checked when Qahwa itself is built, and stored as compact trees. At run time only the methods a program reaches are turned into WebAssembly, by the same code that handles the student's program.
3. The whole program is known, so most calls become direct calls. The rest go through one shared table indexed by class number.
4. Every Java failure is a real Java exception, thrown by explicit checks. Engine traps are never relied on.
5. The checker is built for the full language from the start, with limits that turn hostile input into an ordinary error.

## 1. Stages

| # | Pass | Reads | Writes | Guarantees afterwards |
|---|---|---|---|---|
| 1 | Lex | source bytes | tokens, interned names, matching brackets | every token has a position |
| 2 | Parse | tokens | one flat tree in postorder, a list of declarations | nesting is at most the limit; a syntax error stops here |
| 3 | Declare | declarations, library tables | classes, members, supertypes | no cyclic inheritance; every signature resolved |
| 4 | Check | every method body | a type and a symbol per node, constants, errors, a summary per method | no errors, or no output |
| 5 | Link | the checked trees | what is reachable, class numbers, call targets, which constructors need no call, all indices | every index is final |
| 6 | Emit | trees and pass 4 results, for reachable methods of the program and the library | code bytes, positions | valid WebAssembly |
| 7 | Assemble | section buffers | the module | same input, same bytes |

From [E4](research/e4-few-passes.md). Rules between passes:

- A pass is a function from input arrays to output arrays. No pass changes the output of an earlier one.
- There is no separate intermediate form for method bodies. The checked tree is turned into WebAssembly directly, because Java's control flow is already structured ([F4](research/f4-internal-form.md)). A small SSA region may be added where a measurement shows a gain.
- The plan had a **summary** of each method for pass 5. It was not needed: pass 5 reads the trees of the methods it reaches, which takes 0.34 ms for a 5 KB program.
- The tree is flat arrays with number ids, not linked nodes: parsing is 2.7 times faster this way and the tree is 2.5 times smaller ([E1](research/e1-fast-front-end.md)).

**Parsing** is recursive descent without backtracking. Only three decisions look far ahead, and matching brackets in the lexer makes each cheap ([A7](research/a7-parsing-java.md)). Chains that lean left (`a + b + c`, `x.f().g()`) and `else if` chains are loops, so they do not use up depth.

## 2. Source positions

- Every token has a byte offset; every tree node points to a token. Lines are computed only when something is printed.
- Pass 6 records (code offset, method, line) for each call and each place that can throw. This becomes a custom section in the module.
- When a `Throwable` is created, the host captures its own stack (1 to 8 µs with at most 10 frames kept; 56 µs for 1,000). The offsets are turned into Java lines only if the trace is printed. Running code pays nothing ([C4](research/c4-stack-traces.md)).
- An inlined call maps to the whole chain of methods, so inlining never hides a frame.

## 3. The type checker

### Types

From [A2](research/a2-type-representation.md):

- A type is a number into one table that only grows. Equal types have equal numbers.
- Bounds never live inside a type. Type parameters, captured wildcards and inference variables are numbers with their bounds in side tables. That is what makes `Enum<E extends Enum<E>>` and self-referencing captures ordinary.
- A failed attempt is undone from a log of "new variable" and "new bound". Errors and node types from an attempt are written only for the winner.
- As built: `compiler/src/generic.rs` has the types and the questions about them, `infer.rs` the bounds with their log, `resolve.rs` the choice of a method, and `lower.rs` the step from types with arguments to what is left of them at run time, with the casts and bridges.
- A 453-line Rust sketch without `unsafe` tests these points (`experiments/inference/types/`).

### Checking a method call

From [A1](research/a1-method-calls-and-inference.md), following JLS 15.12 and chapter 18:

1. Find members by name, access, number of arguments and shape of the arguments.
2. Try the three phases in order: no boxing, boxing, variable arity. Only arguments "pertinent to applicability" take part. Implicitly typed lambdas and inexact method references wait.
3. Choose the most specific method among those of the first phase that worked.
4. For the winner, keep the bounds found in step 2, add the target type, then handle the waiting arguments in order of what they depend on.
5. Resolve the remaining variables, and check lambda bodies against the resulting types.

A lambda body is checked once per set of parameter types, and the result is shared between candidates. New bounds revisit only the variables they touch: `Map.ofEntries` with 80 entries takes `javac` 383 ms, five times the time for 40.

### Five hard examples

| Program | What happens |
|---|---|
| `words.stream().filter(..).collect(groupingBy(w -> w.length(), TreeMap::new, counting()))` | The receiver fixes `String`. `collect`'s target links `T :> String` and `R = M`. The lambda waits. The lambda's parameter becomes `String`, its body gives `int`, so `K = Integer`. `counting()` gives `D = Long`. `TreeMap::new` needs no input types, so it contributes `M :> TreeMap<..>` itself. With `M <: Map<K, D>` this gives `M = TreeMap<Integer, Long>`. |
| `map(ints, String::valueOf)` | `String::valueOf` is overloaded, so it waits. `ints` fixes `A = Integer`. The reference is then resolved for one `Integer`: phase one finds `valueOf(Object)`, so `valueOf(int)` is never considered. |
| `Integer x = b ? list.get(0) : 0` | Both arms count as numeric, so the type is `int` and a null element throws `NullPointerException`. With `b ? null : 0` it is a reference conditional and null survives. Classification happens before any target type is used. |
| `Collections.max(List<Timestamp>)`, where `Timestamp` is `Comparable<Date>` | `T extends Object & Comparable<? super T>`: `Timestamp <: Comparable<? super Timestamp>` holds, because `Date` is a supertype. If `max` asked for `Comparable<T>` instead, `T` would become `Date`, and assigning the result to a `Timestamp` would be the error. |
| `static <T> void swapHelper(List<T> l)` called with `List<?>` | The argument is captured once into a fresh type `C1`, and `T = C1`. `same(x, x)` captures twice, so `T` would need to equal two different types: an error, as in Java. |

### Patterns

From [F14](research/f14-new-language-parts.md), in `patterns.rs`:

- A pattern knows its type and whether it is **total**: then every value that comes there fits, also `null` inside a record. Type arguments that a record pattern leaves out follow from the type of the value (JLS 18.5.5).
- **Is there a case for every value?** The patterns are the rows of a matrix with one column for each value. The first column is split by its type: a record into its components, an enum into its constants, an abstract sealed type into its permitted classes that the value can belong to; a mix of types needs only one of its parts to work. The search has a limit of a million rows; a `switch` beyond it is "not supported yet".
- `javac` only looks into a sealed type if a pattern is about something below it, so we do the same.
- This question is asked during flow analysis, like in `javac`, so it does not appear beside a type error.

### Annotations

From [F14, annotations](research/f14-annotations.md), in `notes.rs`:

- An annotation interface is an interface whose class has a mark. Its elements are ordinary abstract methods; a default value is only checked. Nothing about annotations gets into the output, because they cannot be read at run time.
- One routine checks all annotations of a declaration or a type: the names and types of the values, that they are constants, what is missing, what is given twice, and whether the annotation may stand there. The places are bits of a number, and so is what `@Target` allows.
- The annotations of the library (`@Override`, `@Target` and the others) are real classes, but the stored library has no annotations. What theirs would say is a small table in `notes.rs`, in the order of `lib/files`.
- A receiver parameter (`void m(A this)`) is checked and then left out.
- The value of an annotation can need a member that has not been entered yet. Then the check is done again when all members are there (`late_notes`), and only its second answer counts.

### Errors

From [A6](research/a6-error-recovery.md) and [A5](research/a5-javac-vs-spec.md):

- One error type is compatible with everything. Only the function that reports an error can create it, so an error can never be swallowed or repeated.
- Stages gate each other as in `javac`: syntax errors hide everything else, and once any error is reported, flow analysis (definite assignment, unreachable code, checked exceptions) is skipped from there on.
- Follow `javac` where it differs from the specification, with a written list of exceptions. Do not copy its wrong rejections.
- "Your program is wrong" and "Qahwa does not support this yet" are two kinds of error, in the type and in the output.

## 4. Mapping to WebAssembly

### Objects and calls

From [B1](research/b1-object-layout.md) and [B2](research/b2-interface-calls-and-type-tests.md):

- An object starts with two numbers: its **class number** and its identity hash (0 until asked for). There are no table references in objects. An empty object takes 24 bytes, against 48 in Kotlin's shape.
- Most new objects are made without a call: a constructor that only stores its parameters in the order of the fields becomes one `struct.new` where the `new` stands ([speed.md](speed.md)).
- Class numbers are given in pass 5, to concrete classes only, so that every subclass tree is one range.
- A variable of an interface type has the type `Object` in WebAssembly.

| A call that can reach | Becomes | Time (minimum) |
|---|---|---:|
| one method | a direct call | 1.7 ns |
| 2 to 4 methods, told apart by at most 4 comparisons | comparisons of the class number, then direct calls | 1.9 to 2.5 ns |
| more | the shared table at *class number + a constant for the method* | 2.5 ns |

In code that runs only once, the table is slightly cheaper than comparisons (4.1 against 4.4 ms for 2,000 calls with two targets); comparisons win after about 35 runs per place with two targets and 260 with four ([B6](research/b6-calls-in-cold-code.md)). The difference is too small to change the rule.

Interface slots, the usual design, take 3.5 to 4.6 ns. The table loses this lead in Node 26, so the choice sits behind one function in the code generator.

`x instanceof T t` gives its variable a value where the test succeeds. Which code may use the variable is decided by the checker with the rules of JLS 6.3.1 (`compiler/src/flow.rs` checks that it has a value there).

`instanceof` and casts to a class use `ref.test` and `br_on_cast_fail`. For an interface: up to three class-number ranges, else a byte per class in a table.

```java
interface Shape { double area(); }
record Circle(double r) implements Shape { public double area() { return 3 * r * r; } }
static double twice(Shape s) { return 2 * s.area(); }
```

With `Circle` as the only shape created, `twice` is:

```wat
(func $twice (param $s (ref null $Object)) (result f64)
  (block $null
    (return (f64.mul (f64.const 2)
      (call $Circle.area (ref.cast (ref $Circle) (br_on_null $null (local.get $s)))))))
  (call $throwNull (i32.const 17))   ;; 17 names this place in the source
  (unreachable))
```

The cast cannot fail: only `Circle` was ever created among the shapes, and a value of another class cannot reach `s`, because casts to interfaces are checked. It is only there for the validator.

**When the null check happens.** Java evaluates the arguments first and only then notices a null receiver, so `x.f(say())` runs `say()` even if `x` is null. The same holds for the value in `x.f = say()` and for `a[i] = say()`. So the receiver goes into a local, the arguments are evaluated, and the check comes last, just before the call or store. It may come first only when the arguments are constants or locals, as in `twice`, which has none. Three cases go the other way, because Java checks before evaluating the rest: compound assignment (`q.f += say()`, `a[i] += say()`), which reads the old value first; `outer.new Inner(say())`; and `x::method`, which checks `x` when the reference is created.

**Function types.** Two interfaces can declare the same method with different result types, and one method can implement both. WebAssembly's function types have a single parent, so such a method could not fit both. All selectors that share an implementing method therefore form one family with one function type, using the common result type. A caller that needs more casts the result. Families can include library methods, for example when a student's interface declares `Object getMessage()`. That works because library methods are written out after the families are known. A class can also reach a call without having the method, when unchecked code or separate defaults leave it abstract; its row then throws `AbstractMethodError`, after the arguments.

### Enums, records and patterns

- **An enum constant** is a static field; its class has the name and the number of the constant as hidden first fields of `Enum`, filled when it is made. The array behind `values()` is one more static field.
- **A class object of an enum** gets its constants from `Mem.constants`: for the class number of an enum it calls that enum's `values()`, so the enum starts as it does for any call, and for every other class it gives null. The compiler writes that choice from the enums that have class numbers, and the linker makes their `values()` reachable when the built-in is used.
- **A record** is written out by the parser: its fields, accessors and constructor become ordinary nodes, and `made.rs` adds `equals`, `hashCode` and `toString` as checked trees that call small helpers in `Record`. The last component is compared first, like in the JDK.
- **A `switch` on an enum** reads the number and uses a jump table.
- **A `switch` with patterns** (`matching.rs`) is a list of rows. Each row is a list of steps: test a value for a type, read a component. A row begins with the steps it has in common with the row before; their results are kept in locals. If a step fails, the code goes on at the next row that does not have this step in common. So every row is written once, and accessors run as often and in the same order as with `javac`. The variables get their values after the last step, except a component that only has a name: it is read right into its variable. Before a cast the code looks for null first, so that the engine tests the type only once.
- **The simple name** of a class is the end of its name; a table by class number has its length. A local class in the value of a field has its whole name there, as in the JDK.
- **A sealed type** is only a rule for the checker: which classes may extend it, which casts can never work and which cases a `switch` needs.
- A component is read straight from its field unless the program wrote the accessor. What such an accessor throws comes back inside a `MatchException`.

### Generics, boxing, arrays, strings

- **Generics** are erased. A bridge method is a method of its own in the table.
- **Casts** are decided from erased types only, never from the checker's belief that they are unnecessary: Java's type system has a hole where that belief is wrong without any warning. One routine converts a value from the type it is stored as to the type its use needs, and [A4](research/a4-casts-for-soundness.md) lists the 26 places. Casts to interfaces are always checked, even though WebAssembly would not notice.
- **Boxing, arrays and strings:** see [B3](research/b3-generics-boxing-arrays.md) and [B4](research/b4-strings.md), summarized at the end of this section.
- Every conversion between types goes through one routine: box, unbox, widen, narrow, cast, to string. J2CL spreads this over seven passes ([H1](research/h1-j2cl.md)).

### Lambdas

A lambda or method reference is a class with one method, whose fields are the captured values. If nothing is captured, one shared object is used. Lambdas for the same interface get neighbouring class numbers. When only one lambda can reach a call, the call is direct and can be inlined.

### Class initialization

From [B5](research/b5-class-initialization.md). The order of events is measured on the JDK. The rules for leaving checks out are **[idea]**: always checking is correct, and is what we build first. Each class is in one of three groups:

1. **Nothing to run**, for example only constants. No check.
2. **Safe to run at program start:** no visible effect and cannot fail. Added later, if profiles ask for it.
3. **Lazy.** A check exactly where Java requires it. It is dropped when an earlier check on every path **completed normally**; one that threw inside a `try` does not count. It is dropped inside the class itself only if the initializer cannot fail. A check made for a subclass never replaces the superclass's own, because the two can end differently. Creating a lambda is also a trigger, for an interface that has default methods and something to run. It is never moved ahead of code that may not run, such as a loop with no iterations.

A failed initializer throws `ExceptionInInitializerError` once, or the original object if it was already an `Error`, and `NoClassDefFoundError` afterwards.

### Exceptions and checks

From [C1](research/c1-exception-handling.md) and [C2](research/c2-explicit-checks.md):

- One WebAssembly tag carries the Java `Throwable`. `catch` tests the class and rethrows the original if it does not match, using the form that keeps the exception reference. The current form (`try_table`) is used; it costs the same as the older one.
- **Handlers catch only our tag, never everything.** This overrides C1, which suggested a catch-all for cleanup. A catch-all would also catch the host's way of stopping the program, and `System.exit` would run `finally` blocks ([D3](research/d3-built-in-operations.md)).
- `finally` is written once. Each way out of the `try` stores a number, and the block ends by jumping to the matching place. The output cannot grow by nesting `finally`.
- Extra cost, by minimum times: null, `br_on_null` to a cold exit, 0.01 ns; bounds, one unsigned comparison, 0.15 to 0.30 ns; division, a test for 0 and, when needed, for -1, 0.02 to 0.04 ns. Each place has its own cold exit, so the failing line is exact.
- Bounds checks are the expensive ones: a matrix multiply takes 1.6 times as long (median) as with engine traps. Proving them away is worth real work.

**Stack overflow** ([C3](research/c3-stack-overflow-and-memory.md)). The engine's own error cannot be caught inside WebAssembly. So:

- If nothing in the program could notice, there is no counter, and the host prints Java's `StackOverflowError` message.
- If a `finally`, a try-with-resources or a `catch` in the student's code could see it, the whole program is compiled with a depth counter (0.3 to 0.5 ns per call) and a real Java exception. The note proposed skipping `finally` blocks; we do not, because output would silently be missing. There is no exemption for handlers that rethrow, since they may print first. A caller that adds its own code around a program, as Leet70 does, can name files whose handlers do not count; the host then prints what they would have.
- Library methods are counted too, since they can call back into the student's code. They are written out per program, so this needs nothing special.
- The counter adds up estimated frame sizes, not calls. A method with 200 `long` variables uses up the stack many times sooner than a small one, so a plain count would be wrong for one of them. How much stack there is, the program finds out at the start: a small function calls itself until the engine stops it, which takes 0.2 to 1 ms.
- **No special stack size is needed.** Programs run on whatever stack the host gives. Our own command-line host uses a worker with Node's default of 4 MB: 82,392 levels of a small method, where Java reached 46,600 to 123,484. Small frames, through reuse of locals, are the way to go deeper.

**Out of memory** is reported by the host from outside the program. An impossible array size throws a real `OutOfMemoryError`.

### Boxing, arrays and strings in detail

- **Strings** are our own objects around an array of 16-bit units, with a cached hash. `+` writes the right part behind the left one in the same array when there is room, so adding in a loop does not copy each time ([decision 16](decisions.md)). Adding one character 1,000 times takes about 27 µs this way, 175 µs with plain copying and 15 µs with the host's strings. Host strings take 4.7 ns for `charAt` and four times as long for `hashCode`. The price of the link is a test in `charAt`: 3.2 ns through a helper, against 1.9 ns without it ([B4](research/b4-strings.md)).
- **Equal constants** are one object, so `==` on them works as in Java.
- **Boxes** are real objects, with one shared cache for -128 to 127. WebAssembly's small integers (`i31ref`) are faster, but `==` would then give answers Java does not ([B3](research/b3-generics-boxing-arrays.md)).
- **Arrays** are objects with the usual header, an element type and the data. All arrays of references share one storage type. Storing a reference checks the element type (about 0.8 ns) unless the value is null, the element class is final, or the array was made here and the value fits the type it was made with.
- **Bridges** are needed only where the Java erasure of a parameter gets narrower. This compares Java types, not WebAssembly types: `Consumer<Runnable>` needs a bridge that casts to `Runnable`, although both are `Object` in the output. A narrower result needs none, because of the families above.

## 5. The library

- Written in Java by us, from the public documentation and black-box experiments. About a dozen built-in operations need compiler support: hidden hash, class of an object, two array and copy operations, four bit conversions, square root, input and output, clocks, exit and stack capture ([D3](research/d3-built-in-operations.md)).
- `Math` functions are ours. The host's give different bits: 658 of 20,000 results for `pow`, 8,016 for `hypot`.
- Observable behaviour is copied exactly: `HashMap` order including the size rules, comparator calls when sorting, seeded `Random` and `shuffle`, `PriorityQueue`'s array order, `%.2f` rounding on the shortest decimal digits ([F6](research/f6-library-algorithms.md), [F9](research/f9-more-library-behaviour.md)).
- `double` and `float` are printed by one routine, and parsed with the same power-of-ten code. There are no tables: the one power needed is computed. A prototype had no mismatch with the JDK in 10 million random values of each type. As a WebAssembly module from Rust, the `double` half takes 2.2 KB, and one print costs 0.1 to 2 µs. Hexadecimal text and the exact messages of `NumberFormatException` match too ([F8](research/f8-printing-numbers.md)).
- Where we cannot match yet, the program stops with a clear message. The known case is a removal that leaves a crowded `HashMap` bucket with fewer than 9 keys ([F9](research/f9-more-library-behaviour.md)).

### Streams, formatting and input

- **A stream** is a source and a chain of steps (`lib/java/util/stream/Pipe.java`). Nothing runs until a last operation starts: then the source gives one element after the other to the first step, each step hands on what it lets through, and a step that has enough says so. `sorted` collects everything first. Streams of `int`, `long` and `double` share this code; only the steps that hold numbers exist for each kind. What a program can see is copied from experiments: the order of all calls, which steps are left out when the size is known, and when the source is asked for its elements ([F13](research/f13-streams-format-input.md)). A parallel stream runs in one thread, like any other.
- **`format`** reads the pattern each time (`lib/qahwa/Format.java`) and rounds the shortest decimal digits, as the JDK does.
- **Input** comes from the host's `read` when the program asks for it, so a question is on the screen before the program waits. A browser page cannot wait; there the program runs in a worker or gets all its input at the start ([embedding.md](embedding.md)).

### How it is stored

Two parts, both made when Qahwa is built. Together they are packed with copies and code lengths, as gzip does (`compiler/pack.rs`, `src/packed.rs`): 70 KB instead of 114. Each instance of the compiler unpacks them once, at its first compilation, in 0.6 ms:

1. **Signature tables** for the checker, in a dense variable-length form. The names, the classes and the types above them are entered at the start of a compilation. The members of a class are read when something first looks into it (`Checker::read`); their numbers are fixed, so the order does not matter for the module. The sampled API (175 types, 2,865 members) takes 41 KB in a form that still leaves some details out.
2. **Bodies as compact checked trees**, described in `compiler/src/stored.rs`. The build script of the compiler checks the sources in `lib/` with the compiler's own checker and writes them, so no generated file can be out of date. A body is unpacked when a program first reaches it. They hold what pass 4 produces, so nothing in the library is parsed or checked at run time. Pass 6 reads them like the student's own code.

**Why trees and not ready WebAssembly.** The first version of this design stored ready code with holes for the numbers. Measuring 82 real methods changed that ([E9](research/e9-library-code-size.md)):

| Form | Per method | Estimate for the whole library, about 1,700 methods |
|---|---:|---:|
| Ready WebAssembly with holes | 104 bytes | 200 KB (110 to 310) |
| Compact tree | 31 bytes | 65 KB (40 to 110) |

Ready code alone could use up half of the whole budget. Trees also need no special treatment for virtual calls and inlining, because they are written out after all choices are known. That leaves one path for all code, which is simpler.

**What trees cost** is the time to write out the reachable methods. For 100 real methods it is 0.03 ms warm, against 0.01 ms for copying, and 0.27 ms in a fresh process, against 0.05 ms. About 0.2 ms of that is the engine compiling the emitter, which the student's code needs anyway, so both must use the same one. All 82 test methods came out byte for byte as expected ([E10](research/e10-emitting-from-trees.md)). Not included yet: inlining, finding the reachable methods, and numbering types and functions per program. The emitted code has not been run. Ready code for the 50 most common methods would save only 8 to 17 µs, so we do not add it.

### What ends up in the output

Pass 5 starts at `main` and follows summaries. A virtual call adds the methods of classes created so far, and a newly created class adds its methods to calls seen so far, until nothing changes ([D2](research/d2-reachability.md)). Naming a class is not creating it. A static field of the library gets its first value only if some code uses the field, because its initializer does nothing that a program could notice; otherwise one constant of `Collections` would bring `TreeMap` into every program that sorts a list. Unused code costs little in the engine (about 0.13 ms per 1,000 methods), but it costs bytes ([F3](research/f3-liftoff.md)).

## 6. Host interface

**A compiled program** has one small linear memory, used only to pass bytes to and from the host. This works without JavaScript.

| Import | Meaning |
|---|---|
| `write(stream, at, count)` | output, as UTF-8 |
| `read(at, count) -> n` | input, 0 at the end |
| `clock(kind) -> f64` | milliseconds since 1970, or nanoseconds from any start |
| `random() -> f64` | from 0 to below 1; random numbers without a seed start with it |
| `exit(status)` | does not return |
| `trace() -> externref` | capture the stack for a new `Throwable` |
| `frames(trace, class, at, room) -> length` | write its Java lines as text into the memory, using the module's position table |

| Export | Meaning |
|---|---|
| `memory` | the buffer |
| `run(at, length) -> status` | runs `main` with the arguments found in the memory; an uncaught exception is printed as Java prints it, and gives status 1 |
| `probe`, `left` | only if the program could notice a full stack: it then counts what it uses |

[embedding.md](embedding.md) says how another project uses all this.

The module itself puts a trace together (causes, suppressed exceptions, `... n more`) and sends it to whichever stream the program chose. An uncaught exception goes through the object's own `printStackTrace`, as in Java, so an override is respected. Up to 1,024 frames are kept, Java's default.

Imports that a program does not use are left out. All state is in the instance, so a new instance is a fresh start.

**The compiler as WebAssembly** imports nothing. Exports: `alloc(len)`, and `compile(ptr, len)`, which takes named files and returns either a module or a list of errors with kind, code, file, line, column and message.

Leet70's sandbox cannot start programs, so it would use the WebAssembly build and one new host file ([I2](research/i2-leet70-interface.md)). That is a change to Leet70, not to Qahwa.

## 7. Limits

`javac` has none: a program of five lines can crash it, and another keeps it busy for over ten seconds ([A2](research/a2-type-representation.md), [A3](research/a3-checker-limits.md)). Ours count work, not time, so the result is the same on every machine. The values are judgment. The table says what the code has after milestone 3.

| Limit | Value |
|---|---:|
| Source nesting, all kinds together | 256 |
| Nested type questions | 100 |
| Steps for one type question | 10,000 |
| Steps for all type questions of one compilation | 5,000,000 |
| Bounds in the inference of one call | 10,000 |
| Types created | 1,000,000 |
| Nodes in one type, written out; its nesting | 10,000; 250 |
| Array dimensions, method parameters | 255 |
| String constant | 65,534 bytes |
| Classes above one class, in a row; with interfaces | 60; 256 |
| Constants that depend on each other, in a row | 256 |
| Source, all files | 8 MB, because positions have 24 bits |
| Errors shown | 100 |

- Planned but not built: limits for one method call, for all string constants together, for the output module and for the tables of calls and classes. The question whether a `switch` with patterns has a case for everything has its own limit (section 3). Until now only methods that do nothing but return a value that cannot fail are inlined, so nothing grows.
- A least upper bound nested 32 deep becomes `?`, which is a correct wider type.
- The class depth comes from the engine: Node 22 refuses a chain of 65 struct types. It also refuses more than 50,000 locals, 10,000 fields, or 10,000 elements in one array instruction, so long array initializers are written in pieces.
- Any other limit stops the compilation with an error that names it. It never counts as "no", because overload resolution might then quietly choose another method.
- Lengths of constants are checked before joining them. Long chains (`a + b + ...`), superclass chains and constants that use each other are followed with loops or counted depth, never plain recursion.
- A type question that comes back to itself is not a limit. The answer is "no", as in `javac`.
- `javac` accepts deeper nesting (1,000 parentheses), so this limit rejects some programs that are valid but contrived. Leet70's 25 Java files nest at most 7 levels. [E1](research/e1-fast-front-end.md) suggests about 2,000 with a larger stack. We start at 256, because the checker and the emitter use more stack per level than the parser that was measured, and raise it once they can be measured.

## 8. Speed and size

### Where the time goes today

Leet70's current compiler needs 1.0 to 1.8 s for the first program and 118 ms (median) for later ones. `javac` is about 10 ms of that; the rest is TeaVM converting library bytecode ([I1](research/i1-leet70-baseline.md)). Qahwa does that work once, when it is built.

### Time budget

For a 5 KB program, WebAssembly build, on the development Mac, first compile in a fresh process, without starting Node.

| Step | Budget | Basis |
|---|---:|---|
| Load the compiler (0.3 MB) | 2 ms | [target]; the 57 KB parser takes 0.19 ms |
| Lex and parse | 0.5 ms | 1.15 ms for 60 KB, first run |
| Declare and check | 4 ms | [target], not measured |
| Link | 1 ms | [target], not measured |
| Emit and assemble | 1.5 ms | [target] |
| **Total** | **9 ms** | [target], over 100 times faster than today |
| Later compiles | 3 ms | [target], against 96 ms at best today |

The native build should be 2 to 3 times faster, as the parser is.

### Size budget

For the WebAssembly build, uncompressed.

The target was 300 KB until 2026-12-24, when Abdullah set 400 KB, 500 KB on 2026-12-25, and 650 KB on 2026-12-29 ([decision 18](decisions.md)). The parts are counted in [milestone-3.md](milestone-3.md), [milestone-4.md](milestone-4.md), [milestone-5.md](milestone-5.md) and [milestone-6.md](milestone-6.md).

Rust settings: `opt-level = "z"` for the WebAssembly build and `"s"` for the native one ([decision 13](decisions.md)), one code unit, link-time optimization, stop on panic. Compiling the parser for three tree types made it 4.3 times bigger, so no large generic code ([E6](research/e6-small-fast-rust.md)). The same is true for Rust's iterators: each `map`, `filter` or `collect` with another closure is compiled again. Written as loops with an index, the checker, the linker and the emitter became 47 KB smaller in milestone 6, with the same output for 17,475 programs, byte for byte. So the compiler has plain loops where Rust code usually has chains.

### Optimizations, in order of expected gain

First-run gains from hand-written modules ([F1](research/f1-optimizations.md)). Load time is included, compile time is not. These are medians on a busy machine.

| # | Optimization | First run | Milestone |
|---|---|---|---|
| 1 | Direct calls where one target exists | 1.17 to 1.30x alone | 2 |
| 2 | Inlining small methods, with locals reused | about 1.1x more; the base for the others | 2, 3 |
| 3 | Proving bounds and null checks away | up to 1.46x (matrix) | 1, 2 |
| 4 | Numbers without boxes, where proven local | list with 1 to 3: 1.45x | 3, 7 |
| 5 | Library: digits straight into the buffer (1.3x with other builder changes), one map lookup instead of two (1.1x) | 1.1 to 1.3x | 2, 4 |
| 6 | Stream chains into loops | 1.6x | 5, 7 |
| 7 | Arithmetic rules for constants | 1.1x | 1 |

- Locals must be reused after inlining. With 13 locals instead of 12, one small function went from 1.7 to 8.1 ns, because Liftoff starts clearing stack memory ([F3](research/f3-locals.md)). Java's nested scopes make reuse simple: a slot is free when its scope ends.
- Every optimization can be switched off, and tests compare both ways.

### Against others

| | Best known | Qahwa |
|---|---|---|
| Java source to WebAssembly, later compile | TeaVM with `javac`: 96 ms or more | target 3 ms |
| Correct Java failures | TeaVM in strict mode; J2CL drops them | all of them |
| Interface calls with a simple engine | slots: 3.5 ns or more | 2.5 ns or less |
| Library code | converted from bytecode for each program (TeaVM), or optimized by eleven rounds of `wasm-opt` (J2CL) | checked in advance, written out only where reached |

## 9. The whole language

| Group | How it fits |
|---|---|
| Classes, interfaces, nested, inner, local, anonymous | structs; captured variables and the outer object are fields, stored **before** `super(...)` runs, because a superclass constructor may call a method that reads them; statements before `super(...)` run after allocation and before the superclass constructor |
| Enums, records, sealed types | ordinary classes with generated members; `values()` copies an array |
| Initialization order | section 4; allocation gives default values, so a method called from a superclass constructor sees them |
| Generics, inference, erasure, bridges | sections 3 and 4 |
| Overloads, boxing, varargs, promotion, constants | pass 4 decides, one conversion routine writes them; constants are computed on demand with a cycle check |
| Lambdas, method references, captures | section 4 |
| Exceptions, `finally`, try-with-resources, suppressed | section 4; try-with-resources is written out as nested `try` during emission |
| `switch`, patterns, exhaustiveness, dominance | dense numbers use `br_table`, strings use hash then `equals`, patterns are tests in order; `MatchException` when nothing fits, and around an exception from a record's accessor during matching |
| `_`, module imports, compact files, instance `main` | parser and pass 3; a compact file is a class without a name. Launching follows JLS 12.1.4: `main(String[])` wins over `main()`, static or not, and an inherited `main` counts |
| `var`, for-each, labels, text blocks, concatenation, Unicode escapes | escapes in the lexer; the rest in passes 2 and 4 |
| Definite assignment, unreachable code, checked exceptions | two walks of their own at the end of pass 4 (`compiler/src/flow.rs`), as in `javac`, only if there are no errors so far |
| Annotations | section 3; checked, then left out |
| `assert`, `synchronized`, `strictfp`, `volatile` | `assert` is off, as in Java by default; with one thread, `synchronized` checks for null and runs the block |
| Threads, reflection, files, networking, class loading | a clear "not supported" error that names the feature |

## 10. Risks, worst first

| # | Risk | Earliest test |
|---|---|---|
| 1 | The finished compiler does not fit in 650 KB. After milestone 6 it has 601 with the whole language. The everyday parts of regular expressions, big numbers and dates take about 30 more, all of their members 47 to 69 ([trials](research/f15-library-trials.md)) | The size check, after every step |
| 2 | The checker is wrong in rare mixes of overloads, generics and lambdas | Milestone 3: the traces of A1 and A2 as tests, then generated programs against `javac` |
| 3 | Writing library methods from trees is too slow in a cold run | Measured for 100 methods: 0.27 ms cold ([E10](research/e10-emitting-from-trees.md)). Again in milestone 2, with real classes, inlining and numbering |
| 4 | Checking is slow under Liftoff | Milestone 1: time every pass in both builds from the first working program |
| 5 | Library behaviour differs from Java in something students see | Each class is compared with the JDK, method by method |
| 6 | An engine we have not tested lacks a feature or behaves differently | Run the tests on Node 22, 24 and 26. Later also on other engines; the support probe runs in seconds |
| 7 | Deep recursion works in Java but not here | Milestone 1: recursion of 10,000 and 50,000 levels, on Node's default 4 MB worker stack |
| 8 | The cost of cold code was never measured for calls | Milestone 2: count targets and time first runs of real answers |

## 11. Rejected

| Idea | Why |
|---|---|
| Compile the library from source each time | parsing and checking it again is wasted work, and source is bigger |
| Store the whole library as ready WebAssembly | about three times the size of trees ([E9](research/e9-library-code-size.md)) |
| Snapshot of a started compiler | saves 0.1 ms and stores twice the bytes ([E2](research/e2-snapshots.md)) |
| A separate library module shared by programs | whole-program calls and inlining would be lost at the border |
| Method tables in objects, interface slots | slower here and bigger objects ([B2](research/b2-interface-calls-and-type-tests.md)) |
| Custom descriptors | no Node version accepts them without a flag, and calls were 25 to 41% slower ([F7](research/f7-new-wasm-features.md)) |
| SSA or e-graphs for everything | translating forms costs more than it gains in a run-once program ([F4](research/f4-internal-form.md)) |
| Engine traps for null, bounds and casts | cannot be caught, so Java programs would behave differently |
| Returning error codes instead of exceptions | makes every call bigger for a rare case ([C1](research/c1-exception-handling.md)) |
| A shadow stack for traces | the engine already knows the offsets ([C4](research/c4-stack-traces.md)) |
| SIMD in the lexer | slower on ordinary code ([E1](research/e1-fast-front-end.md)) |
| Binaryen as a last step | 10 to 20 ms, more than our whole budget |

## Not known yet

- How long it takes to enter the signatures of the whole library, which every compilation does. With 41 public classes it is most of the 0.08 ms that the check of a tiny program takes in the native build.
- Speed on Linux and on slow servers.
- Whether the parts still marked **[idea]** work.
