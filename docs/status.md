# Status

**Stage:** the design is approved. Milestone 1 is built and reviewed, and every review finding has a fix and a test; see [its plan](milestone-1.md). Milestone 2 is next. This page is updated after every step.

## Milestone 1

| Step | State |
|---|---|
| 0 Rules | tests for numbers and control flow are listed by rule in `tests/*/RULES.md`; gaps are named there |
| 1 Test runner | done: `tools/tests`, 376 recorded programs, of which 265 are for this milestone |
| 2 One check command | done: `tools/check` takes about 20 seconds; it was shown to fail for a wrong result and for a size over the limit |
| 3 Lexer and parser | done for the whole grammar: accepts all valid test programs. `tools/fuzz/crash` compiled 30 million damaged programs in 10 minutes on 10 threads without a crash, a hang or an invalid module, and it does find faults planted on purpose. Of 2,500 randomly damaged programs, 36 gave another first syntax error than `javac` (`tools/fuzz/errors.py syntax`) |
| 5 Checker | done for this milestone: all 265 tests give `javac`'s answer; `tools/snippets check` compares 593 small programs (all the same, 167 use later features); the review fixes below added tests for definite assignment, switch typing, limits and error positions. A class that the JDK has and we do not is "not supported yet" |
| 4 WebAssembly writer, 6 Emit | done for this milestone: all 265 tests pass in Node 22, 24 and 26 with `--liftoff-only`; `tests/lines` has 65 programs about stack traces |
| 7 Printing numbers | done, by library code written in Java: 5.25 million lines from 8 runs of `tools/compare/Printing.java`, a million each of `double`, `float`, `long` and `int` among them, are the same as the JDK's |
| 8 Uncaught exceptions | done for division by zero, also inside static initializers, with traces; `StackOverflowError` comes from the host |
| 9 Host files | done: `host/program.mjs` runs a module, `host/run.mjs` is the command line for it, `host/compiler.mjs` runs the compiler's WebAssembly build. Both builds give the same bytes for all 395 Java files here (`tools/both-builds`) |
| 10 Program generator | done: `tools/fuzz/programs.py` writes random programs and compares output, exit status, traces and first errors with the JDK. The generator now includes boolean switches, switches with mixed result types and expressions spread over several lines. 10,800 programs with 2.3 million lines of output gave no difference (one program where `javac` itself wrote unverifiable bytecode is skipped). `tools/fuzz/reduce.py` shrinks a program that differs |
| 11 Speed history | done: [speed.md](speed.md). First compilation of 4.8 KB: 2.9 ms (budget 5). Compiled programs are faster than TeaVM's on 6 of 8 benchmarks, equal on 1 (Digits), and 8% slower on Mandelbrot alone. Size 166 KB, under the 170 KB limit; see [the plan](milestone-1.md) |
| 12 Review | done: the independent reviewer's 5 serious and 7 smaller findings were reproduced and fixed, each with a recorded test: boolean switch flow (`tests/flow/SwitchBoolExpr`, `BadSwitchBoolUnassigned`, `SwitchBoolYield`), mixed switch typing (`tests/numbers/SwitchMixedContext`), `long >>> long` folding (`LongUshrLong`, `BadLongUshrCase`), constant locals (`BadConstLocalUnassigned`, `BadConstLocalRead`, `BadConstCaseLabel`), WebAssembly compiler recovery (`tests/host/compiler-reuse.mjs`), 1024-frame traces (`tests/lines/DeepTrace`, `DeepInitTrace`), package names (`PackageTrace`), `?:` lines (`Line51`-`Line54`), negative literal positions (`BadNegative*TooLarge`), error keys (`tests/snippets.txt`), limits (`Bad*TooLarge`/`BadCodeTooLarge`), surrogate printing (`PrintSurrogates`), abstract instance main (`AbstractMain`), control-Z (`CtrlZ`) and long constant chains (`ForwardConstants`) |

## Milestone 2

The [plan](milestone-2.md) is written.

| Step | State |
|---|---|
| 1 Tests first | done: 46 programs in `tests/objects`, `tests/arrays` and `tests/strings`, 167 error cases in `tests/snippets.txt`, and [a table of rules and gaps](../tests/objects/RULES.md) |
| 2 Types, 3 Declarations, 4 Calls, 5 Flow for fields | the checker is done: `tools/snippets check` gives `javac`'s first error on 1,105 of 1,152 small programs, and the other 47 use later features. `tools/fuzz/calls.py` compares random class families with overloads: of 18,000 programs, 9 gave another error first than `javac`, all with several errors in one class family; the chosen overload was always the same. Missing: programs of several files, `protected` between packages. Names that only the JDK has come from `compiler/src/jdk.bin`, written by `tools/jdk-names` |
| 6 to 13 | not started. Until step 6, programs with objects are checked but not compiled |

## Done before

- Research: one note for every question in the original research list, plus the ones we added. Start at the [index](research/README.md).
- [Design](design.md), corrected after four reviews. The cases are kept in [reviews](reviews/) and become tests.
- [Decisions](decisions.md).

## Known problems

- When a broken variable declaration sits inside a `switch` expression that is itself a method argument, `javac` reports another position (sometimes 1:1) or another error first. We do not copy that.
- Output is collected in a buffer of 8 KB. If the host kills a program, what is still in the buffer is lost.
- The time to check and link a program, and the size of the whole library's code, are targets or estimates, not measurements.
- Nothing was tested on Linux or on a slow server.
- Timings come from one Mac that was running other work. Repeat the ones a decision depends on when the machine is quiet.
- The Eclipse compiler used for comparisons is only in `/tmp`; `experiments/javac-behavior/README.md` says how to get it again.
- `"a".value`: the JDK has a private field there, so `javac` says it is private; we say it does not exist.
- Plain error sentences are in `host/compiler.mjs`, not in the WebAssembly compiler module, to keep the module small; the module gives keys and the loader adds the sentences. The library Java sources are trimmed of indentation and comments when built; the comments are in `lib/README.md`.
