# Java invocation inference

From the repository root, use the installed Temurin 25.0.5.1+2 and macOS Python 3. The command compiles the fixtures with the JDK, checks the public compiler API's type and diagnostic traces, runs both branches of the null fixture, and prints the bounded timings.

```sh
tools/bench /usr/bin/python3 -u experiments/inference/repeat.py "$(mise where java@temurin-25.0.5.1+2.0.LTS)/Contents/Home"
```

Add `--traces` at the end to check only the types and diagnostics (about 5 s, no timing, no lock needed). Other commands:

```sh
mise x java@temurin-25 -- tools/bench experiments/inference/lub.sh      # lub growth, N = 5 to 8, about 20 s; saved in results/lub.txt
(cd experiments/inference/types && mise x rust -- cargo test -- --nocapture)   # Rust sketch for A2, rustc 1.100.1
mise x java@temurin-25 -- javac -proc:none -d /tmp/t7 experiments/inference/traces/T7Expansive.java   # javac dies with StackOverflowError
```

`T8Cycle` and `T8Growing` are run like `T7Expansive`. The first must be rejected, the second also kills javac. These three are not part of `repeat.py`.

- T1 covers streams and `groupingBy`. T2 covers overloaded references and ambiguity. T3 covers conditional typing and runs both branches. T4 covers recursive bounds and intersection types. T5 covers wildcard capture and projection. T6 covers where javac cuts a recursive least upper bound. The three `bad` fixtures must fail compilation. Compare the attributed types and diagnostic codes against [the saved traces](results/traces.txt). Javac sometimes assigns recovery types to erroneous expressions.
- `Blowup` runs one family, input size, and diagnostic setting per JVM. After 12 small quiet warmups it times three compiler tasks through analysis and flow, excluding JVM startup and class emission. Quiet tasks use a diagnostic collector without verbose resolution notes. Verbose tasks collect the experimental notes, then format them with `Diagnostic.getMessage` after analysis. No formatted notes are sent to a terminal or file. `leaf notes` counts emitted resolution diagnostics at the position of `leaf(0)`. The counter can't see a compiler pass that emits no such note.
- `BodyChecks` runs five quiet pairs of cheap and expensive bodies in alternating order. The expensive expression contains 40 `Map.ofEntries` entries. Compare the added cost to the bare control as an independent check for large amounts of repeated work. This difference is a cost proxy and includes parsing and all subsequent analysis.
- Each fixture process has a four-second limit and each benchmark process has a five-second limit. Each measured `Blowup` analysis or formatting stage also has a two-second limit and prints a stack sample when censored. The JVM heap is capped at 1 GiB. Class files and JVM temp files are placed in a temporary directory under `.tools`. Use [the saved run](results/bench.txt) as a reference for timings, which vary by run.

Interpretation is in [A1](../../docs/research/a1-method-calls-and-inference.md) and [A2](../../docs/research/a2-type-representation.md).
