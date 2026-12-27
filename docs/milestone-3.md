# Milestone 3: generics and collections

Generic classes and methods, boxes, inner classes and the two lists, up to the point where a typical program with `ArrayList<Integer>` compiles. This milestone also gives the type checker its final structure. The design is in [design.md](design.md), sections 3 and 4. The research is in [A1](research/a1-method-calls-and-inference.md) to [A5](research/a5-javac-vs-spec.md), [B3](research/b3-generics-boxing-arrays.md) and, new for this plan, [F10](research/f10-lists-and-inner-classes.md). The state of each step is in [status.md](status.md).

**In**

- **Generics:** generic classes, interfaces, methods and constructors; bounds, wildcards, capture, raw types and unchecked conversions; inference (JLS 18) with the diamond, nested generic calls and `var`; `T...`; types that mix several, as in `x ? a : b`; bridges.
- **Boxes:** all eight with their methods, boxing and unboxing everywhere Java does it, `Number`, `Comparable`.
- **Classes:** inner, local and anonymous, with captured variables, `Outer.this`, `outer.new Inner()` and `outer.super(...)`.
- **Loops:** `for` over any `Iterable`, also one the program wrote itself. This needs `Iterator`, which the first plan listed under milestone 4.
- **Library:** `ArrayList`, `LinkedList` and the interfaces and abstract classes they are made of (`Iterable`, `Iterator`, `ListIterator`, `Collection`, `SequencedCollection`, `List`, `Queue`, `Deque`, `AbstractCollection`, `AbstractList`, `AbstractSequentialList`), and `List.of`. The first plan named only the two lists. Added, because list programs use them all the time: `Comparator` without the methods that take functions, `Objects`, and the common methods of `Arrays` and `Collections` (`toString`, `sort`, `fill`, `copyOf`, `asList`, `reverse`, `swap`, `min`, `max` and the like).

**Run-time errors, uncaught:** `IndexOutOfBoundsException`, `NoSuchElementException`, `ConcurrentModificationException`, `UnsupportedOperationException`, `IllegalArgumentException` and `IllegalStateException` from the library, `NullPointerException` from unboxing, `ClassCastException` wherever `javac` puts a cast.

**Out, with a clear "not supported yet" error:** `throw`, `try`, `throws`, lambdas, method references, and with them `forEach`, `removeIf`, `replaceAll`, `Comparator.comparing` and all of `java.util.function` (milestone 4); maps, sets, `ArrayDeque` and `PriorityQueue` (4 and 5); streams, `String.format` (5); enums, records, local interfaces, sealed classes, patterns (6). `javac`'s notes about unchecked operations are not printed.

Each step ends with a command that proves it. Everything from the earlier milestones must keep passing. Each step from 2 to 9 also teaches the random programs its own feature. In milestone 2 the generator could not write one ordinary kind of variable, and a serious bug stayed hidden behind that until a reviewer found it.

| # | Step | Done when |
|---|---|---|
| 1 | Tests first: `tests/generics`, `tests/boxes`, `tests/inner`, `tests/lists`, and small programs with errors, by the rules of JLS 4, 5, 8.1.2, 8.1.3, 8.4.4, 8.4.8, 14.3, 14.14.2, 15.9, 15.12, 15.25 and 18 | recorded from the JDK; `tests/generics/RULES.md` has a row with a test or a named gap for every rule |
| 2 | Boxes: the classes, the shared small values, conversions, phases 2 and 3 of a call, `? :` with boxes, `==`, `++` and `+=` | `tests/boxes` pass; the snippets agree; `tools/fuzz/calls.py` has overloads with boxes |
| 3 | Types: parameters, type arguments, wildcards, captures, mixed types; subtyping, containment, erasure, the common supertype of several types; the limits of [A3](research/a3-checker-limits.md) | the types of the traces T5 to T8 are `javac`'s; all hostile inputs of A3 end with an answer or a clean error; `tools/fuzz/crash` finds nothing |
| 4 | Generic declarations: bounds, members seen through a type, overriding, equal erasures, raw types, and the library's signatures in stored form with their generics | the snippets agree with `javac`; random generic class families in `calls.py` show no difference; compile time without generics does not grow by more than 5% |
| 5 | Running generics: every value goes through one conversion that looks at erased types only; the 26 places of [A4](research/a4-casts-for-soundness.md); bridges with their lines in the trace; generic arrays | the cases of `Pollution.java` that need no later feature fail in the same place with the same message (`tools/compare/failures`); all modules are valid |
| 6 | Inference: bounds with an undo log, resolution, the diamond, calls inside calls, conditionals, most specific generic method | the traces T3 and T4 and the parts of T1 and T2 without lambdas have `javac`'s types and errors; `calls.py` has generic methods, and also leaves out type arguments and exchanges types |
| 7 | A trial of what comes next: T1 (`groupingBy`) and T2 (overloads with method references) typed with lambdas on a branch that is thrown away | the types agree with `javac`, or the structure of step 6 is changed now |
| 8 | Inner, local and anonymous classes: outer objects, captured variables, creation order, names, access, flow rules for captured variables | `tests/inner` pass; random programs with nested classes show no difference |
| 9 | `for` over `Iterable`, the lists and their interfaces, then `Arrays`, `Collections`, `Objects`, `Comparator` and the sort of [F9](research/f9-more-library-behaviour.md) | `tests/lists` pass; `tools/compare/methods Lists` sends one million random operations through every method and agrees with the JDK, order of comparisons included; every failure is in `tools/compare/failures` |
| 10 | Size: measure `opt-level` again ([decision 13](decisions.md)), then make Rust's own library and the largest functions smaller | `tools/check` passes with the limit below |
| 11 | Speed: `ArrayListSum`, `LinkedLists` and a new benchmark for boxes next to TeaVM and the JDK; the time of each stage; the slowest part profiled. Small methods of generic classes put in place of their call; numbers without boxes only if the profile asks for it | numbers in [speed.md](speed.md); each case where TeaVM is faster is fixed or explained |
| 12 | Review by someone who did not write it: one job for the checker, one for the generated code and the library | serious findings are fixed, each with a test |
| 13 | A generated list of every supported class and method, checked against the JDK's signatures; the design and status brought up to date | the check is part of `tools/check` |
| 14 | Random programs for an hour, once, on the final code, with nothing else running | no difference |

The eleven programs of `tests/student` and the benchmarks that wait only for this milestone ([list](research/f10-lists-and-inner-classes.md)) must pass after step 9.

**Order:** 1 first. Boxes (2) come before generics, because they are useful alone, finish the three phases of a call and are easy to test. Then 3 to 6 in this order; each needs the one before. Step 8 does not depend on inference and can move forward if step 6 stalls. The list iterators in step 9 are inner classes, so 8 comes before 9.

**Random programs.** Every step uses runs of a minute or less. The long run is step 14, after the review, so no fix can make it worthless again. It uses the same generator as step 11 of [milestone 2](milestone-2.md), so one hour without a difference closes both. Since 2026-12-27 it comes at the end of the project ([decision 20](decisions.md)).

**Size limit:** 356,000 bytes for the whole compiler at the end of this milestone. Today it has 301,422, and `tools/check` allows 305,000. The limit goes up step by step, with the reason, never at once. The steps so far: 312,000 after step 2, because the boxes took 7,600 bytes, more than half of them for the four new classes and the new methods of the others; 345,000 during steps 3 and 4, because types with arguments, variables and wildcards took 29,400 bytes, about what the plan guessed for the whole checker; 350,000 at the end of step 4, because the rules for inherited methods that clash after their type arguments are filled in took 3,400 bytes. The random programs found them; 356,000 after step 5, because running generics took 6,600 bytes, 1,600 more than expected. Casts to several types and annotations on variables were not in the estimate; 371,000 during step 6, because inference took 13,500 bytes, about the 14,000 expected; 380,000 at the end of step 6, because comparing with `javac` on random programs found many more rules: raw types and wildcards in calls inside calls, the order of errors, and types that clash only in a type with several bounds; 406,000 after step 8, because classes inside classes took 27,000 bytes instead of 9,000: every place that looks for a name, a method or `this` has to know about the classes around it, captured variables have rules of their own, and an anonymous class with `<>` has to wait for inference. About 7,000 of them are for the order in which `javac` finds errors in arguments and nested classes, which the random programs showed. During step 9 it is 428,000: the plan expects 20,000 bytes for the lists, `Arrays`, `Collections`, `Objects` and `Comparator`; 448,000 at the end of step 9, because they took 34,600: every class has all of its members, not only the common ones, and the views, the unchangeable lists and `Arrays` with its eight kinds of elements are most of it. The lines of the JDK in stack traces took 3,100 more, and rules of `javac` that random programs with lists showed 1,100. Step 10 made the compiler 9,800 bytes smaller, so the limit was 438,000; it is 442,000 since step 11, because making objects without a call took 4,300, and 444,000 since the review of step 12. Since 2026-12-25 the finished compiler may have 500 KB ([decision 18](decisions.md)); the savings that are left are made at the end.

The parts, from `tools/sizes`, whose build is about 4% larger:

| Part | Before | Plan for the end | At the end | Budget when it was 400 KB |
|---|---:|---:|---:|---:|
| Lexer, parser, sources | 51 KB | 51 KB | 54 KB | 45 KB |
| Declarations, checks, flow, constants | 85 KB | 115 KB | 155 KB | 130 KB |
| Link and emit | 71 KB | 77 KB | 84 KB | 80 KB |
| Rust's own library | 35 KB | 27 KB | 55 KB | 20 KB |
| Constants | 17 KB | 17 KB | 21 KB | 20 KB |
| Library, with the code that unpacks it | 53 KB | 72 KB | 93 KB | 105 KB |
| **Total of the parts** | **312 KB** | **359 KB** | **461 KB** | **400 KB** |
| **Compiler** | **301 KB** | **about 347 KB** | **442 KB** | **400 KB** |

The checker took 70 KB more instead of 30. The reasons are in the steps above: inner classes, inference, and the order in which `javac` finds errors. The library has 962 members instead of about 420, but less space for each. Rust's own library grew instead of shrinking; it has to be looked at first when the savings are made. The budgets of the parts for 500 KB are set together with those savings.

**Limits for hostile input** stay as in the design, section 7: 100 nested questions about types, 10,000 steps per question, 5,000,000 per compilation (one per call was planned and not built). Reaching one is an error of its own and never means "not a subtype".

**Risks**

| Risk | Plan |
|---|---|
| Inference is right for simple calls and wrong for rare mixes | Follow the order of JLS 18 instead of shortcuts. Compare types, not only errors: a tool like `ShowTypes.java` prints the type of each expression from `javac` and from Qahwa |
| The structure of step 6 does not fit lambdas, and milestone 4 has to rebuild it | Step 7 tries the two hardest cases while a change is still cheap |
| Size: the checker takes more than 30 KB | Count after steps 4 and 6. If the total cannot stay below 400 KB, Abdullah has to decide, because the target is his |
| A cast is missing, and a wrong value goes on without an error | Casts depend on erased types only. A test build checks the class of every value where its Java type is known, and the random programs use it with unchecked casts |
| Common supertypes and captures grow without end; `javac` itself crashes on some | Limits count steps, not time. The interfaces that made `javac` slow in [A2](research/a2-type-representation.md) are a test with a fixed number of steps |
| Reading generic signatures makes every start slower | Decode a class's signatures when it is first used, and measure the start in step 4 |
| `ArrayList` in a loop is slow: a call, a cast and a box for each element | The benchmark exists already. Measure at step 9, not at the end |
