# Milestone 1: numbers and control flow

The first working path from Java source to a running module, in both builds. The design is in [design.md](design.md), approved on 23 December 2026.

**In:** `int`, `long`, `double`, `float`, `boolean`, `char`, `byte`, `short`; operators and compound assignment; `if`, loops, labels, old and new `switch` on numbers; static methods, static fields and overloads on primitive types; string constants, only as an argument to `print` and `println`; `main` in a class or in a compact file.

**Out, with a clear "not supported yet" error:** objects, arrays, other uses of strings, generics, exceptions in source.

Each step ends with a command that proves it.

| # | Step | Done when |
|---|---|---|
| 0 | Read JLS 5, 15, 16 and 14.22, and list their rules with `experiments/testing/jls`. Started: `tests/numbers/RULES.md` and `tests/flow/RULES.md` | every rule for these features has a row with a planned test |
| 1 | Test runner: record results from the JDK server, compare output, exit status, and error code, line and column. Done: `tools/tests` | it reports each kind of failure correctly on one deliberately wrong case per kind |
| 2 | One command, `tools/check`, for everything, with a quick version of about a minute; module size check | it fails when a test, the validator or the size limit fails |
| 3 | Lexer and parser for the whole Java 25 grammar, flat tree, depth limit | accepts and rejects the same files as `javac` over the parser corpus; both builds give identical trees; the fuzzer finds no crash in an hour |
| 4 | WebAssembly writer | modules from hand-made input pass `wasm-tools validate`, and the same input gives the same bytes |
| 5 | Declare and check for primitive types: promotion, constants, overloads, definite assignment, unreachable code | the first error matches `javac` for every rejected test |
| 6 | Emit: expressions, control flow, slot reuse, division checks, positions | all accepted tests give the JDK's output under `--liftoff-only` |
| 7 | Printing numbers, including `float` and `double` | one million random values, all edge cases and all 661 powers of ten match, with the value sets of `experiments/printing` ([F8](research/f8-printing-numbers.md)) |
| 8 | Uncaught `ArithmeticException` and `StackOverflowError`: message, trace, exit status 1 | output matches the JDK, lines included |
| 9 | Host files: `qahwac` for the command line, and the compiler as WebAssembly in Node | both builds produce the same bytes for every test |
| 10 | Program generator for this part of the language, comparing with the JDK | one hour without a new difference |
| 11 | Speed history: time per pass in both builds, cold and warm; run time; sizes | numbers recorded next to TeaVM's, and compared with the budgets in the design |
| 12 | Review by someone who did not write it | serious findings are fixed, each with a test |

**Order:** 0, 1 and 2 first. Then 3 and 4 side by side. Then 5, 6, 7 and 8, with one owner for the checker. Steps 9 to 11 start as soon as step 6 prints its first number.

**Budget for this milestone:** the compiler's WebAssembly build stays under 170 KB, and a first compile of a 5 KB program takes under 5 ms on the development Mac.

The first size budget was 110 KB, and it was missed: the build has 168 KB. That number was a guess that forgot the library (15 KB, stored as Java text until milestone 2 stores trees) and the parts of Rust's own library that we use (about 30 KB, with the texts of its error messages). The parts that the design has a budget for are inside it: lexer and parser 40 of 45 KB, checker 38 of 85 KB, link and emit 15 of 35 KB. But the design's total of 300 KB forgot Rust's own library too, so that target is in danger. `tools/sizes` lists what takes the space, and `tools/check` fails above 170 KB.
