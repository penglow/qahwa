# Status

**Stage:** research and design are done. Waiting for Abdullah to approve the design. No compiler code exists yet.

## Done

- Research: one note for every question in the original research list, plus the ones we added. Start at the [index](research/README.md).
- [Design](design.md), first version, corrected after four reviews: Java it got wrong (twice), inputs that could make it slow or hang, and claims its sources did not support. The cases are kept in [reviews](reviews/) and become tests.
- 237 test programs in [tests](../tests/README.md), with results recorded from JDK 25, and the tool that compares a compiler with them.
- [Decisions](decisions.md) and the [plan for milestone 1](milestone-1.md).

## Next

1. Abdullah approves or changes the design.
2. Milestone 1: finish step 0, then step 2. Step 1, the test runner, is done.

## Known problems

- The time to check and link a program, and the size of the whole library's code, are targets or estimates, not measurements.
- Nothing was measured on Leet70's own server. Its exact Node version is unknown.
- Timings come from one Mac that was running other work. Repeat the ones a decision depends on when the machine is quiet.
- The Eclipse compiler used for comparisons is only in `/tmp`; `experiments/javac-behavior/README.md` says how to get it again.
