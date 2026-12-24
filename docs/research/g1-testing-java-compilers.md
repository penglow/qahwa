# G1. Testing Java compilers

Searched: 2026-12-23. Versions: Temurin 25.0.5.1+2, Python 3.14.10, macOS arm64 (Darwin 27.2). Agent organisation is in [h3](h3-agent-built-compilers.md).

## Question

How do others test Java compilers, and what should Qahwa's test pipeline be for milestone 1?

## Short answer

Hand-written tests with exact expected output are the base. Random program generators and mutators add volume. A second implementation decides what is right. Qahwa has the best possible second implementation, the real JDK, so most tests need no hand-written expected output. A harness that keeps one JVM alive answers for `javac` and `java` about 5.7 times faster than starting them per program.

## Evidence

How others do it:

- [read] `javac`'s test tool, jtreg, has `@compile/fail` (compilation must fail) and `/ref=<file>` (compiler output must equal a golden file). [jtreg tag specification](https://openjdk.org/jtreg/tag-spec.html)
- [read] Eclipse's compiler keeps its regression tests as Java classes, with separate files for negative, generic, lambda and per-release cases (203 entries in [the regression folder](https://github.com/eclipse-jdt/eclipse.jdt.core/tree/master/org.eclipse.jdt.core.tests.compiler/src/org/eclipse/jdt/core/tests/compiler/regression); only the names and one header were read).
- [read] J2CL splits its tests into `integration` (run the output), `readable` (golden output), `optimization` and `ported` folders. [Test tree](https://github.com/google/j2cl/tree/master/transpiler/javatests/com/google/j2cl). Only folder names were read.
- [read] TeaVM keeps `vm`, `classlib` and `runtime` tests plus a `junit` folder. [Test tree](https://github.com/konsoletyper/teavm/tree/master/tests/src/test/java/org/teavm). Only folder names were read.
- [read] Hephaestus generates type-heavy programs and also *mutates* them (erasing types to test inference, overwriting types to make ill-typed programs that must be rejected). Its site reports 262 bugs, 135 fixed, but only 11 in Java; Groovy has 196. [Results](https://hephaestus-compiler-project.github.io), [method summary](https://www.balab.aueb.gr/finding-typing-compiler-bugs.html). Thalia, from the same group, builds programs from real library APIs.
- [read] LeJit turns existing Java code into templates with holes, to test JIT compilers: 15 bugs in HotSpot, OpenJ9 and GraalVM. [arXiv 2403.11281](https://arxiv.org/abs/2403.11281)
- [read] Typed Template Fuzzing (2026) uses a model once to make typed templates, then mutates without it: 96% of mutants valid on average over 21 languages. [arXiv 2610.31342](https://arxiv.org/abs/2610.31342)

Our own harness, [`experiments/testing/oracle/`](../../experiments/testing/oracle/README.md):

- [measured] 10 programs, 3 runs each: stock `javac` + `java` took 1.98 s minimum, 1.99 s median; the server, including its JVM start, 0.35 s and 0.35 s. Machine busy (load 4.5). `tools/bench mise x java@temurin-25 -- python3 -B experiments/testing/oracle/bench.py`
- [measured] On three rejection files the server gives the same list of file, line, column and error key as stock `javac -XDrawDiagnostics`. `python3 experiments/testing/oracle/oracle.py diagnostics`
- [measured] **Default `javac` hides errors.** Errors reported by default, then with `--should-stop=ifError=FLOW`: `TypeAndFlow.java` 3 and 8 (confirmed with `javac` directly); `Many.java` 1 and 12; `Syntax.java` 1 and 2. The 3-versus-8 case is `TypeAndFlow.java`, not the `Messages` run-time fixture.
- [measured] On the run-time probes the server matches stock `javac` + `java` (stdout, stderr, exit status) on all but `Unstable`, which prints hash and iteration order on purpose and also changes from run to run. `oracle.py traps`
- [measured] **`javac -g` changes what a program prints.** A null error names `"<local1>"` without `-g` and `"local"` with it.
- [measured] **`java File.java` is not a safe reference.** Its stack traces differ from `javac` then `java` in two probes (`StaticFailure`, `Traces`).

## Where the frontier is

[read] For typing bugs, Hephaestus and Thalia; for throughput with valid programs, Typed Template Fuzzing. All of them find bugs in mature compilers, mostly by crashes or wrong accept/reject. [guessed] None targets Java compiled to WasmGC. Match their mutation ideas; do not adopt their tools yet.

## Who chose differently, and why

jtreg and Eclipse store golden diagnostics, because they *are* the reference and messages are part of the product. Qahwa can derive expectations from the JDK, but should still store them in the repository, so that tests run without Java and a JDK upgrade shows up as a diff.

## What it means for Qahwa

**Milestone 1 pipeline.** One test is one `.java` file (or folder) with optional stdin.

1. `record`: the oracle server runs `javac -XDrawDiagnostics` and `java`, and writes `expected` (accept, or the ordered `line:column: key` list; stdout, stderr, exit status). Plain `javac`, no `-g`; fixed locale, time zone and encoding. Record both error lists, default and `ifError=FLOW`.
2. `check` (no Java needed): Qahwa compiles; the module must pass `wasm-tools validate`; Node 22 runs it with `--liftoff-only`; compare with `expected`.
3. Verdicts stay separate: wrong output, wrong exit, wrong accept, wrong reject, wrong error position, compiler crash, invalid module, trap, timeout.
4. Before trusting it, feed the runner one deliberately bad case of each verdict (none of this is built yet).
5. Tag each test with JLS rows ([G3](g3-spec-coverage.md)).
6. Nightly, later: compare the recorded files against a fresh stock `javac`/`java` run, and check that two builds of the same input give identical bytes.

Order of growth: hand-written rule tests first; then mutants of them (change a type, delete a statement) checked for the same accept/reject; then a generator for the accepted subset; `cargo-fuzz` on the lexer and parser from the start, checking only "no crash, no hang".

Compare error *positions* first. Which of the two error lists Qahwa must match is a design decision (see [G3](g3-spec-coverage.md) and A5); [guessed] matching the first default error exactly and treating the rest as a superset check is the cheapest start.

## Still unknown

- The server's speed over thousands of programs, and how often state left by one program changes the next. The harness runs trusted code only. Compare a shuffled run with fresh-JVM runs.
- What share of student programs a random generator reaches. Measure compiler line coverage with and without it.
- Which `-source`/`--release` and class-path settings Leet70 uses with its current compiler (see I2).
