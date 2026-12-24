# Status

**Stage:** the design is approved. Milestone 1 is in progress; see [its plan](milestone-1.md). This page is updated after every step.

## Milestone 1

| Step | State |
|---|---|
| 0 Rules | tests for numbers and control flow are listed by rule in `tests/*/RULES.md`; gaps are named there |
| 1 Test runner | done: `tools/tests`, 237 recorded programs, of which 172 are for this milestone |
| 2 One check command | not started |
| 3 Lexer and parser | working for the whole grammar: accepts all 222 valid test programs. Of randomly damaged programs, about 97% give the same first syntax error as `javac`, at the same place (`tools/fuzz/syntax.py`). Left: the crash fuzzer, and the rare differences it lists |
| 5 Checker | **in progress**: names, types, constants and overloads for primitive types, then flow analysis |
| 4, 6 to 12 | not started |

## Done before

- Research: one note for every question in the original research list, plus the ones we added. Start at the [index](research/README.md).
- [Design](design.md), corrected after four reviews. The cases are kept in [reviews](reviews/) and become tests.
- [Decisions](decisions.md).

## Known problems

- The time to check and link a program, and the size of the whole library's code, are targets or estimates, not measurements.
- Nothing was tested on Linux or on a slow server.
- Timings come from one Mac that was running other work. Repeat the ones a decision depends on when the machine is quiet.
- The Eclipse compiler used for comparisons is only in `/tmp`; `experiments/javac-behavior/README.md` says how to get it again.
