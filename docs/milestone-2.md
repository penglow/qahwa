# Milestone 2: objects

Classes, arrays and strings, up to the point where a typical first-year program without generics compiles. The design is in [design.md](design.md), sections 3 to 5. The state of each step is in [status.md](status.md).

**In:** classes with fields, constructors, `this(...)` and `super(...)`, initializer blocks; `new`; instance and static methods; inheritance, `abstract`, `final`, overriding, hiding; interfaces with abstract, default, static and private methods; access rules; `Object` with `toString`, `equals`, `hashCode` and `getClass().getName()`; `null`; casts and `instanceof` without patterns; arrays of every type and dimension, with initializers; `String` with `+`, `+=`, `switch` and its common methods; `StringBuilder`; the static methods of `Math`, `Integer`, `Long`, `Double`, `Character` and `Boolean` that need no boxes; static nested classes and interfaces; packages and imports of names we know; several source files.

**Run-time errors, uncaught:** `NullPointerException`, `ArrayIndexOutOfBoundsException`, `StringIndexOutOfBoundsException`, `ClassCastException`, `ArrayStoreException`, `NegativeArraySizeException`, with Java's messages and traces.

**Out, with a clear "not supported yet" error:** generics, boxing, `for` over a collection, inner, local and anonymous classes (milestone 3); `throw`, `try`, `throws` checks and lambdas (4); enums, records, patterns (6). `for` over an array is in.

Each step ends with a command that proves it. Everything from milestone 1 must keep passing.

| # | Step | Done when |
|---|---|---|
| 1 | Tests first: `tests/objects`, `tests/arrays`, `tests/strings`, recorded from the JDK, by the rules of JLS 6, 8, 9, 10, 12, 15 | every rule for these features has a row with a test or a named gap |
| 2 | Types: classes, arrays and `null` in one table with numbers, subtyping, assignment, casts, `==` on references | the snippets for types agree with `javac`, errors included |
| 3 | Declarations: headers, members, inheritance, overriding, access, constructors, shadowing, cyclic inheritance | the same for declarations |
| 4 | Method calls on objects: phases 1 to 3 without generics, most specific method, `super.m()` | the same for calls; overloads compared by random programs |
| 5 | Flow for fields: blank finals, constructors, `this(...)`, initializer blocks | the same for definite assignment |
| 6 | WebAssembly types and objects: one group of struct types, class numbers, headers, `new`, fields, null checks in Java's order | `tests/objects` without calls through a table pass with `--liftoff-only` |
| 7 | Reachability and dispatch: classes created, methods reached, direct calls, comparisons, shared table, interface tests, method families | all of `tests/objects` pass; an unused method adds no byte |
| 8 | Arrays: creation, access, store checks, `length`, initializers, `clone`, for-each | `tests/arrays` pass |
| 9 | Strings: constants, joining, `StringBuilder`, methods, `switch` | `tests/strings` pass; one million random strings through every method agree with the JDK |
| 10 | Store the library as checked trees and signature tables instead of Java text (decision 10) | the module does not change by a byte compared with compiling the text; the compiler gets smaller and faster |
| 11 | Random programs with classes, arrays and strings | an hour without a difference |
| 12 | Speed: the object benchmarks of `experiments/baseline/bench` next to TeaVM and the JDK; the size of the compiler | numbers in [speed.md](speed.md); each case where TeaVM is faster is fixed or explained |
| 13 | Review by someone who did not write it | serious findings are fixed, each with a test |

**Order:** 1 first. Then 2 to 5 in the checker and 6 in the emitter side by side, then 7, 8 and 9. Step 10 waits until the emitter's input has settled, because changing a stored form is more work than changing text.

**Size limit:** until step 10, `tools/check` allows 260,000 bytes for the compiler *without* the text of the library (`tools/sizes limit`). The text is 128 KB of Java that step 10 removes, so counting it would say nothing. The compiler had 251,479 bytes after step 9; the rest is room for steps 10 to 13. Step 10 replaces this by one limit for everything.

**The target is 400 KB** for the finished compiler, uncompressed, with every planned feature. Abdullah decided this on 2026-12-24, after the count below. The old target was 300 KB, and the plain estimate is about 515 KB, so each part has a budget that is lower than its estimate:

| Part | After step 9 | Finished, estimate | Budget |
|---|---:|---:|---:|
| Lexer, parser, sources | 48 KB | 45 to 50 KB | 45 KB |
| Declarations, checks, flow, constants | 74 KB | 130 to 170 KB, with generics, inference, lambdas, records and patterns | 130 KB |
| Link and emit | 62 KB | 80 to 100 KB, with exceptions, lambdas, pattern `switch` and inlining | 80 KB |
| Rust's own library | 39 KB | 25 to 40 KB | 20 KB |
| Constants | 36 KB | 25 to 35 KB | 20 KB |
| Library code | 128 KB as text | 100 to 150 KB as trees: about 52 KB for what exists, counted by tokens, not yet stored that way | 70 KB |
| Library signatures | in the text | about 41 KB, measured in [E9](research/e9-library-code-size.md) for the whole list | 35 KB |
| **Total** | **379 KB** | **about 515 KB, range 445 to 590 KB** | **400 KB** |

The second column is measured (the parts come from `tools/sizes`, whose build is about 3% larger); the estimate is a guess from it. Compressed with gzip, today's module with the text is 148 KB.

**Risks**

| Risk | Plan |
|---|---|
| Size: milestone 1 used 168 KB, and the target for everything is 400 KB | After step 9, count the bytes per part and estimate the total again. Storing trees removes the 15 KB of Java text. Every milestone compares the parts with their budgets above. If the total cannot stay below 400 KB, Abdullah has to decide again, because the target is his |
| The checker of milestone 1 knows only primitive types and may not stretch | Rewrite its type part once, now, in the form that generics need (types as numbers in one table), instead of twice |
| Method families and a shared table are new and easy to get wrong | Start with one function type per method name and arity family, always through the table; then add direct calls and comparisons one at a time, each with the random programs as a check |
