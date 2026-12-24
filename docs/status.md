# Status

**Stage:** the design is approved. Milestone 1 is built and in review; see [its plan](milestone-1.md). This page is updated after every step.

## Milestone 1

| Step | State |
|---|---|
| 0 Rules | tests for numbers and control flow are listed by rule in `tests/*/RULES.md`; gaps are named there |
| 1 Test runner | done: `tools/tests`, 345 recorded programs, of which 234 are for this milestone |
| 2 One check command | done: `tools/check` takes about 20 seconds; it was shown to fail for a wrong result and for a size over the limit |
| 3 Lexer and parser | done for the whole grammar: accepts all valid test programs. `tools/fuzz/crash` compiled 30 million damaged programs in 10 minutes on 10 threads without a crash, a hang or an invalid module, and it does find faults planted on purpose. Of 2,500 randomly damaged programs, 36 gave another first syntax error than `javac` (`tools/fuzz/errors.py syntax`) |
| 5 Checker | done for this milestone: all 172 tests give `javac`'s answer; `tools/snippets check` compares 590 small programs (all the same, 168 use later features); `tools/fuzz/errors.py meaning` changed 10,000 programs at random and found 7 differences, all rare syntax errors but one. Unknown class names are "not supported yet" until the library's names exist |
| 4 WebAssembly writer, 6 Emit | done for this milestone: all 172 tests pass in Node with `--liftoff-only`, and so do 56 more about line numbers |
| 7 Printing numbers | done, by library code written in Java: 5.25 million lines from 8 runs of `tools/compare/Printing.java`, a million each of `double`, `float`, `long` and `int` among them, are the same as the JDK's |
| 8 Uncaught exceptions | done for division by zero, also inside static initializers, with traces; `StackOverflowError` comes from the host |
| 9 Host files | done: `host/program.mjs` runs a module, `host/run.mjs` is the command line for it, `host/compiler.mjs` runs the compiler's WebAssembly build. Both builds give the same bytes for all 312 Java files here (`tools/both-builds`) |
| 10 Program generator | done: `tools/fuzz/programs.py` writes random programs and compares output, exit status, traces and first errors with the JDK. After one fix (a variable read in its own initializer), 47,700 programs with 9.7 million lines of output gave no difference. `tools/fuzz/reduce.py` shrinks a program that differs. The hour of running that the plan asks for has started |
| 11 Speed history | done: [speed.md](speed.md). First compilation of 4.8 KB: 2.9 ms (budget 5). Compiled programs are faster than TeaVM's on 5 of 8 benchmarks, equal on 2, and 8% slower on one. Size 169 KB, over the first budget of 110 KB; see [the plan](milestone-1.md) |
| 12 Review | running: one independent reviewer in a separate checkout |

## Milestone 2

The [plan](milestone-2.md) is written.

| Step | State |
|---|---|
| 1 Tests first | done: 46 programs in `tests/objects`, `tests/arrays` and `tests/strings`, 167 error cases in `tests/snippets.txt`, and [a table of rules and gaps](../tests/objects/RULES.md) |
| 2 to 13 | not started; the review of milestone 1 comes first, because its fixes touch the same files |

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
