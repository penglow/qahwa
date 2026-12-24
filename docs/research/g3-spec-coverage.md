# G3. Measuring how much of the specification is covered

Searched: 2026-12-23. Versions: JLS SE 25 HTML (SE 21 for comparison), Python 3.14.10.

## Question

How can we measure how much of the Java Language Specification the tests cover?

## Short answer

Count rules, not sections. The HTML specification gives paragraphs stable anchors, so each sentence gets a name such as `15.17.2-210#3`. A test cites it in a comment, and a script reports what has no test. The tool exists and passes its own tests. It covers 7,021 sentences; only 5 are cited so far.

## Evidence

All from [`experiments/testing/jls/`](../../experiments/testing/jls/README.md).

- [measured] `jls.py extract` gives 7,021 rows from 5,574 paragraphs in 557 sections of chapters 3–16 and 18. Its 7 tests pass and the stored table matches the cached edition. `python3 -B -m unittest discover -s experiments/testing/jls -v`
- [measured] **Sentence names do not collide.** 2,522 names use `#`; no name appears twice, and the reader stops if one ever does.
- [measured] **Compile-time error rules in JLS 25:** 515 sentences, in 510 paragraphs, contain the words "compile-time error" (2 of them say there is no error). By chapter the largest are 15 (144), 8 (124), 9 (67), 14 (62) and 7 (45).
- [measured] The tool's `error` class is wider, 687 rows, because it also counts "syntax error", "not permitted", "not allowed", "illegal" and "ill-formed".
- [measured] 78 further paragraphs without an anchor (notes and examples) mention a compile-time error and are not rows.
- [measured] Rows by kind: error 687, warning 21, throws 335, must 1,119, run 999, static 2,594, text 1,266. The default report counts the first five, 3,161 rows. `python3 experiments/testing/jls/jls.py counts`
- [measured] Cited today: 5 of 3,161, by the run-time probes. `python3 experiments/testing/jls/jls.py report experiments/testing/oracle/traps`
- [measured] **The specification moves.** Against SE 21: 6,550 rows unchanged, 189 changed, 282 gone, 115 new. `jls.py check --edition 21`
- [measured] Some anchors carry a different section number from the heading they sit under (for example `4.2.4-310` under 15.4). Rows are grouped by heading; names keep the anchor.
- [read] Chapter 19, the grammar, and chapter 17, threads and memory, are not extracted. Threads are outside Qahwa's scope.

Limits of the number:

- One sentence can hold several conditions, and "it is an error if any of the following" puts the conditions in list items that may not repeat the phrase. So neither 515 nor 687 is the number of distinct checks.
- The kinds come from word patterns. They are a filter, not a judgement.
- A citation says a test *means* to exercise a rule. Only the comparison with the JDK shows the behaviour is right, and nothing proves the test reaches the rule.

## Where the frontier is

[guessed] No public Java compiler publishes rule-by-rule coverage of the JLS; this was not searched thoroughly. The method is cheap enough to do anyway.

## Who chose differently, and why

[guessed] Mature compilers track regressions by bug number, since their suites grew from reports. Code coverage of the compiler is the usual measure. It shows which code ran, but cannot show a rule that was never implemented.

## What it means for Qahwa

Use three numbers together:

1. **Rules cited**, per chapter. Every error row Qahwa claims to support needs one rejected test and, where meaningful, one accepted neighbour. A feature is done when `report --section N --empty --complete` passes, with an explicit waiver and reason for each row left out.
2. **Error keys matched**: the set of `javac` diagnostic keys the tests produce, and the share where Qahwa gives the same line and column.
3. **Compiler line coverage** (`cargo llvm-cov`) to find code no test runs.

Do not set a global percentage target early. For milestone 1 require full citation only for the sections of the features in it, and grammar coverage by listing chapter 19's productions separately (not built).

Store only names, kinds and hashes, as the tool does now; the specification's license does not let us copy its text.

## Still unknown

- How many of the 687 error rows apply to the supported language. Settle by waiving section by section as each feature is built.
- How well the word patterns sort rows. Hand-check a random 100.
- Grammar-production coverage: needs its own extractor for chapter 19.
