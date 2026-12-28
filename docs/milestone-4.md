# Milestone 4: exceptions, lambdas and hash maps

After this milestone a program can throw and catch exceptions, pass functions around, and use `HashMap` and `HashSet`. The design is in [design.md](design.md), sections 3 and 4. The research is in [A1](research/a1-method-calls-and-inference.md) (calls, inference, lambdas), [B5](research/b5-class-initialization.md) (initialization), [C1](research/c1-exception-handling.md) to [C4](research/c4-stack-traces.md) (exceptions, checks, stack overflow, traces), [F6](research/f6-library-algorithms.md) (`HashMap`) and [F11](research/f11-lambda-trial.md) (the trial with lambdas). The state of each step is in [status.md](status.md).

**Where the code starts from:** a failure is not an object today. `lib/qahwa/Fail.java` stores a name and a message, and nothing returns from it. `lib/qahwa/Uncaught.java` prints them at the end of the program. Steps 2 and 3 replace this, so they touch every place that can fail.

**In**

- **Exceptions:** `throw`, `try`, `catch` with one or several types, `finally`, try-with-resources, suppressed exceptions and causes, `throws`, and all rules about checked exceptions. Every failure that the program itself can cause is an object that it can catch, `StackOverflowError` included. An array that is too large throws an `OutOfMemoryError` that can be caught; memory that really runs out is still reported by the host.
- **Lambdas:** lambdas with an expression or a block, all kinds of method references, functional interfaces, also the program's own, captured variables, and their part of inference.
- **Library:**
  - `Throwable` with all its methods, `StackTraceElement`, `AutoCloseable`, `Closeable`, and the exception classes that our library throws or that programs commonly throw and extend
  - `Runnable` and the 43 interfaces of `java.util.function`
  - the methods that take functions, in the classes we have: `forEach`, `removeIf`, `replaceAll`, `Comparator.comparing` and its relatives, `Arrays.setAll`, `Objects.requireNonNullElseGet` and the like
  - `Map`, `Map.Entry`, `AbstractMap`, `HashMap`, `Set`, `AbstractSet`, `HashSet`, `Map.of`, `Set.of`, and the members of `Collections` for sets and maps
  - `System.exit`, because it must not run `finally`

**Out, with a clear "not supported yet" error:** `LinkedHashMap`, `LinkedHashSet`, `TreeMap`, `TreeSet`, `ArrayDeque`, `PriorityQueue`, `Optional`, `Random`, `String.format` and streams (milestone 5); enums, records, local interfaces, sealed classes, patterns and `X.class` (6). `HashMap` is built so that `LinkedHashMap` can extend it later, as in the JDK.

Each step ends with a command that proves it. Everything from the earlier milestones must keep passing. Each step from 2 to 12 also teaches the random programs its own feature, with runs of a minute or less.

| # | Step | Done when |
|---|---|---|
| 1 | Research and tests first. Answer the questions below in one note. Then write `tests/exceptions`, `tests/lambdas` and `tests/maps`, and small programs with errors, by the rules of JLS 8.4.6, 8.8.5, 9.8, 9.9, 11, 12.4.2, 14.18, 14.20, 15.13, 15.27, 16.2.15 and the parts of 14.22, 15.12 and 18 about exceptions and lambdas | recorded from the JDK; a table of rules in `RULES.md`, like the one in `tests/generics`, has a test or a named gap for every rule |
| 2 | Exceptions are objects: `Throwable` and its subclasses, `throw`, and every built-in failure as a thrown object with the same message and lines as now. At the end of the program the object's own `printStackTrace` runs | `tools/compare/failures` gives what it gave before; programs with their own exceptions end as in the JDK; compiling and running programs without exceptions is not measurably slower |
| 3 | `try`, `catch`, `finally`, every way out of them (`return`, `break`, `continue`, a new exception), failed static initializers (`ExceptionInInitializerError`, then `NoClassDefFoundError`), `System.exit` | `tests/exceptions` without resources pass; modules do not grow by nesting `finally`; `exit` runs no `finally` |
| 4 | Checked exceptions and flow: `throws` with overriding, constructors and initializers; `catch` that can never happen; rethrown exceptions with their exact types; definite assignment and unreachable code around `try` | the snippets agree with `javac`; `tests/student/BadUncheckedRule` passes |
| 5 | try-with-resources, suppressed exceptions, causes, `printStackTrace` with `Caused by`, `Suppressed` and `... n more`, `getStackTrace` | all of `tests/exceptions` pass except stack overflow |
| 6 | A stack overflow that can be caught: the counter of [design.md](design.md), section 4, only in programs that could notice it | recursion in `try` ends as in the JDK on Node 22, 24 and 26 with default stacks, for methods with small and with very large frames; programs without such a handler produce the same module as before |
| 7 | The library uses exceptions: iterators of `AbstractList` and `AbstractSequentialList` throw what the JDK's throw | the entry about them in "Known problems" is gone; `tools/compare/failures` agrees |
| 8 | Lambdas in the checker: functional interfaces, function types with wildcards, lambdas as arguments, inside conditionals and as results, their part of inference, exceptions thrown by their bodies, captured variables. The list in F11 says what the trial left open | the traces T1 and T2 have `javac`'s types where they need no streams; the snippets agree; nested lambdas with overloads end within the limits (`tools/fuzz/hostile.py`) |
| 9 | Method references in the checker: static, bound, unbound, constructor, array, `super::m`; which are exact, and choosing between overloads with them | the snippets agree; `tools/fuzz/calls.py` has lambdas and references and shows no new kind of difference |
| 10 | Running lambdas and references: one class each with the captured values, a shared object if there are none, casts and bridges, when `x::m` checks for null, class initialization, the lines in a stack trace | `tests/lambdas` pass; `tools/compare/failures` has failures inside lambdas; `tests/student/LambdaOps` passes |
| 11 | `java.util.function` and the methods that take functions | `tools/compare/methods` calls each with random functions and agrees with the JDK, order of calls included; `tools/api check` agrees |
| 12 | `HashMap`, `HashSet` and what belongs to them, with the JDK's order and its rules for changes during a loop | a new `tools/compare/methods Maps` sends one million random operations through every method and agrees, order included, also with many equal hashes |
| 13 | Speed: the benchmarks `Exceptions`, `IntegerMap`, `SortLambda` and `WordCount` next to TeaVM and the JDK; the time of each stage; the slowest part profiled. Calls of a lambda that is the only one possible are made direct | numbers in [speed.md](speed.md); each case where TeaVM is faster is fixed or explained |
| 14 | Review by someone who did not write it: one job for the checker, one for the generated code and the library | serious findings are fixed, each with a test |
| 15 | `docs/api.md`, the design, the README, the status and the sizes brought up to date | `tools/check` passes |

These programs must pass at the end, because they need nothing from later milestones: `BadUncheckedRule`, `ExceptionChain`, `FieldHiding`, `FinallyOrder`, `GenericStack`, `InterfaceGeneric`, `LambdaOps`, `LibrarySystem`, `ListRemoval`, `Recursion`, `UncaughtCustom`, `UncaughtNull` and `VendingMachine` of `tests/student`. The list comes from a search for names in the programs. If one needs something else after all, say so in the status.

**Order:** exceptions before lambdas, because the body of a lambda takes part in the rules for checked exceptions, and because both change the same flow rules. Step 3 needs 2; 4 and 5 need 3. Step 8 before 9 and 10; 11 needs 10; 12 needs 11 only for the methods that take functions. If step 8 stalls, step 12 can start without those.

**Questions for step 1**

1. A search for newer work, with its date: exception handling in WebAssembly, inference with lambdas, compact lambdas in WasmGC.
2. `HashMap` with many equal hashes: F6 has no model for removing from a bucket that became a tree, nor for resizing one. Find the rules by experiment. Where the JDK itself gives another order in each run, write that down and leave it out of the comparisons. The order of `Set.of` and `Map.of` is such a case.
3. In which order `javac` reports errors in lambda bodies, in arguments next to them, and in flow. In milestone 3 the order of errors cost more than anything else, so measure it before writing the checker.
4. How `javac` numbers and names the methods of lambdas, as seen in stack traces (`lambda$main$0`), also in nested and local classes.
5. How deep programs can go on the default stacks of Node 22, 24 and 26 with frames of different sizes, and which limit of the counter is safe. The numbers in C3 come from a simple recursion and partly assume a 64 MB stack, which we do not ask for ([decision 11](decisions.md)).

**Random programs.** There is no hour in this milestone. Abdullah put all long runs at the end of the project ([decision 20](decisions.md)).

**Size.** The compiler has 442,237 bytes, and the finished one may have 500 KB ([decision 18](decisions.md)). This is what milestone 4 will probably take:

| Part | Estimate | Basis |
|---|---:|---|
| Lambdas and references in the checker | 18 KB | the trial took 9 KB without blocks, exact errors and flow; real steps took about twice their trial or estimate |
| Exceptions in the checker and in flow | 8 KB | guess |
| Generated code for `try`, the counter and lambdas | 12 KB | guess |
| Library | 30 KB | about 450 members; the 962 of today take 86 bytes each, but interfaces with one method take less |
| Measured after step 5 | 477 KB | 35 KB for everything about exceptions so far |
| Measured after step 9 | 511 KB | 30 KB for lambdas and references in the checker instead of 18; the counter for the stack took 3 |
| Measured after step 12 | 560 KB | 19 KB for maps and sets, 29 for running lambdas, `java.util.function` and the methods that take functions |
| Measured at the end | 567 KB | 7 KB for what the reviews found, almost all in the checker |
| **Together** | **about 70 KB** | **about 510 KB after this milestone** |

Each part at the end, from `tools/sizes`. Its build keeps the names of functions, so it is about 4% larger than the compiler that is shipped:

| Part | Milestone 3 | Now | Grew by | Plan |
|---|---:|---:|---:|---:|
| Lexer and parser | 54 KB | 61 KB | 7 KB | none |
| Declarations and checks | 155 KB | 193 KB | 38 KB | 26 KB |
| Link and generated code | 84 KB | 112 KB | 28 KB | 12 KB |
| Rust's own library | 55 KB | 74 KB | 19 KB | none |
| Tables and texts | 21 KB | 27 KB | 6 KB | none |
| Java library, with the code that reads it | 93 KB | 125 KB | 32 KB | 30 KB |
| **Together** | **461 KB** | **593 KB** | **131 KB** | **about 70 KB** |

The Java library came out as planned. The checker and the generated code took more, and the plan forgot that new code also brings more of Rust's library.

So this milestone alone probably goes past 500 KB, and milestones 5 and 6 come after it. The savings known today are about 20 KB. Abdullah wants the cuts at the end, so being above 500 KB during the work does not stop it. But:

- `tools/check` keeps a limit. It goes up step by step, with the reason written here, never at once. 450 KB after step 2 (exceptions became objects with a library class each, and every call that fails makes one). 475 KB after step 4: `try` in the generated code, flow through `try`, and a walk of its own for checked exceptions with precise rethrow and `throws` in generic methods. 480 KB after step 5: resources and `StackTraceElement`. 485 KB after step 6: the counter for the stack. 505 KB after step 8: lambdas in the checker took 20 KB, twice the trial, as the estimate expected for lambdas and references together. 515 KB after step 9: method references, and what a random search over lambdas found, took 10 KB. 540 KB in step 10: running lambdas and references took 11 KB, and the 43 interfaces of `java.util.function` with their methods, which the tests need, 10 KB. 545 KB after step 11: 32 methods of the library that take functions (6 KB of trees), and what the random programs found (2 KB). 565 KB after step 12: maps and sets have 166 members (19 KB). 575 KB in step 14: what the review of the checker found took 6 KB, mostly rules about lambdas, wildcards and the order of errors.
- Count after steps 5, 9 and 12, and write the numbers next to this table.
- Tell Abdullah when the compiler passes 500 KB, and what the finished one will probably take.
- Prefer the smaller of two solutions that are equally right and equally fast.

**Risks**

| Risk | Plan |
|---|---|
| Making failures objects changes hundreds of messages and lines that are right today | `tools/compare/failures` has over 2,000 of them. Run it all after step 2, not only the part in `tools/check` |
| Exceptions make programs slower that never use them | The path without a failure stays as it is: a test and a jump to a cold place. Compare all benchmarks before and after steps 2, 3 and 6 |
| A handler catches what is not Java's, such as the host's way to end the program | Handlers name our tag only, never everything |
| Checking the body of a lambda once for each overload takes forever when they are nested | Keep the result of a body that does not depend on its target; the limits count these steps, too |
| The order of errors around lambdas takes as much time as in milestone 3 | Question 3 first. Rare kinds that are left go to "Known problems" with their frequency |
| The library's stored trees cannot hold `try`, lambdas or nested classes yet | Extend `store.rs` and `stored.rs` in the step that first needs it, with `tools/compare/stored` as the check |
