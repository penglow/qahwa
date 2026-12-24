# Status

**Stage:** the design is approved. Milestone 1 is in progress; see [its plan](milestone-1.md). This page is updated after every step.

## Milestone 1

| Step | State |
|---|---|
| 0 Rules | tests for numbers and control flow are listed by rule in `tests/*/RULES.md`; gaps are named there |
| 1 Test runner | done: `tools/tests`, 293 recorded programs, of which 228 are for this milestone |
| 2 One check command | done: `tools/check` takes 13 seconds; it was shown to fail for a wrong result and for a size over the limit |
| 3 Lexer and parser | done for the whole grammar: accepts all valid test programs. `tools/fuzz/crash` compiled 1.6 million damaged programs without a crash, a hang or an invalid module, and it does find faults planted on purpose. Of 2,500 randomly damaged programs, 36 gave another first syntax error than `javac` (`tools/fuzz/errors.py syntax`) |
| 5 Checker | done for this milestone: all 172 tests give `javac`'s answer; `tools/snippets check` compares 422 small programs (all the same, 33 use later features); `tools/fuzz/errors.py meaning` changed 10,000 programs at random and found 7 differences, all rare syntax errors but one. Unknown class names are "not supported yet" until the library's names exist |
| 4 WebAssembly writer, 6 Emit | done for this milestone: all 172 tests pass in Node with `--liftoff-only`, and so do 56 more about line numbers |
| 7 Printing numbers | done, by library code written in Java: 5.25 million lines from 8 runs of `tools/compare/Printing.java`, a million each of `double`, `float`, `long` and `int` among them, are the same as the JDK's |
| 8 Uncaught exceptions | done for division by zero, also inside static initializers, with traces; `StackOverflowError` comes from the host |
| 9 Host files | done: `host/program.mjs` runs a module, `host/run.mjs` is the command line for it, `host/compiler.mjs` runs the compiler's WebAssembly build. Both builds give the same bytes for all 312 Java files here (`tools/both-builds`) |
| 10 Program generator | not started |
| 11 Speed history | first numbers in [decision 13](decisions.md): 2.6 ms for the first compilation of 5 KB, budget 5 ms. Size 168 KB, over the first budget of 110 KB; see [the plan](milestone-1.md) |
| 12 Review | not started |

## Done before

- Research: one note for every question in the original research list, plus the ones we added. Start at the [index](research/README.md).
- [Design](design.md), corrected after four reviews. The cases are kept in [reviews](reviews/) and become tests.
- [Decisions](decisions.md).

## Known problems

- The time to check and link a program, and the size of the whole library's code, are targets or estimates, not measurements.
- Nothing was tested on Linux or on a slow server.
- Timings come from one Mac that was running other work. Repeat the ones a decision depends on when the machine is quiet.
- The Eclipse compiler used for comparisons is only in `/tmp`; `experiments/javac-behavior/README.md` says how to get it again.
