# I1: what Leet70's current Java compiler does and costs

Searched: 2026-12-23. Versions: Node 22.24.0 (V8 12.4.254.21), Temurin javac 25.0.5.1, the teavm-javac files vendored in Leet70 (downloaded 2026-12-23). Apple M6, 12 cores, macOS. The machine was busy (load 3 to 6, other agents building), so minima are given with medians.

## Question

What are the numbers to beat, and where does today's compiler behave differently from Java?

## Short answer

- A cold process needs about 1.0 s (hello) to 1.6 s (a heavier answer) before the first module exists. A later compile takes 118 ms at the median (96 to 335 ms), but about 0.9 s for a repeated compile of the one answer of the 25 that calls `String.format`.
- TeaVM, not `javac`, is nearly all of it: `javac` is about 10 ms of a later compile.
- A typical module is 26 KB; the largest of 25 is 255 KB.
- 47 of 77 small probe programs behave differently from the JDK.

## Evidence

The timing harness was checked against Leet70's unmodified runner: 12 case results and one compile error were identical [measured: `verify.mjs`].

### Compiler files [measured: `all.mjs`]

| File | Bytes | gzip |
|---|---|---|
| `compiler.wasm` | 4,858,640 | 1,882,922 |
| `runtime-classlib-teavm.bin` | 2,440,417 | 2,405,164 |
| `compile-classlib-teavm.bin` | 210,164 | 209,137 |
| `compiler.wasm-runtime.mjs` | 17,549 | 6,065 |

### All 25 Java answers, one process, `--liftoff-only` [measured: `all.mjs`, one run]

All 117 cases passed, each answer run in a worker with the production limits.

| | First (answer 1) | Later 24, median | Later 24, min to max |
|---|---|---|---|
| Module bytes | 255,306 | 26,336 | 21,458 to 48,165 |
| Compile, wall | 1,409 ms | 118 ms | 96 to 335 ms |
| Compile, CPU of all threads | 1,685 ms | 141 ms | 114 to 417 ms |
| of which `javac`, wall | 41 ms | 10 ms | 8 to 46 ms |
| Worker: start, compile module, all cases | 37 ms | 16 ms | 15 to 30 ms |

Loading comes before the first compile: compiler module 135 ms, class libraries 96 ms.

### Cold and warm, three rounds [measured: `compile.mjs`, `results/compile-verified.json`]

Median (min) in ms. "Ready" is load plus compile; process start-up of Node is not included.

| Program | Module bytes | Cold ready | Warm compile |
|---|---|---|---|
| hello world | 18,981 | 1,035 (990) | 115 (106) |
| answer 1 (formats text) | 255,306 | 1,752 (1,743) | 917 (899) |
| answer 13 | 32,697 | 1,022 (1,002) | 211 (185) |
| answer 25 | 26,924 | 1,019 (922) | 134 (129) |

Leet70's own docs report 1 to 5 s for a Java answer, and 7 to 17 s for the first without warm-up, on a quarter of a processor [read: Leet70 `docs/code-runner.md`, "Cost"].

### Memory

- [measured: `all.mjs`] The compiler process holds 422 MiB resident after loading, peaks at 587 MiB, and keeps 71 to 136 MiB of JavaScript heap. This is macOS resident size; Leet70's docs say the Linux process peaks near 200 MB [read], so compare only like with like.
- [measured: `bench.mjs`] A process running one compiled benchmark holds 44 to 116 MiB.
- Not measured: whether memory grows over hundreds of compiles (`memory.mjs` exists but was not run).

### Run time of compiled programs

[measured: `bench.mjs`, `ROUNDS=1`, `results/bench-all.json`] All 20 of our own benchmarks, one run each, so these are single samples on a busy machine. "TeaVM" is the first run under `--liftoff-only`; "JDK first" is the first call of `main` in a fresh JVM, "JDK warm" the median of later calls.

| Benchmark | TeaVM ms | JDK first ms | JDK warm ms | Module bytes |
|---|---|---|---|---|
| ArrayListSum | 100 | 27 | 10 | 23,565 |
| BinaryTrees | 84 | 34 | 24 | 20,408 |
| CommonSubsequence | 192 | 28 | 6 | 21,002 |
| DispatchMany | 191 | 38 | 32 | 22,216 |
| DispatchOne | 91 | 51 | 43 | 20,360 |
| Exceptions | 94 | 57 | 42 | 21,203 |
| Fib | 188 | 23 | 19 | 19,995 |
| IntegerMap (output differs) | 86 | 39 | 8 | 26,557 |
| LinkedLists | 99 | 33 | 11 | 23,909 |
| LongMix | 58 | 52 | 49 | 20,352 |
| MatrixMultiply | 145 | 25 | 17 | 21,071 |
| PrintDoubles (output differs) | 102 | 37 | 14 | 35,105 |
| PrintLines | 1.2 | 7 | 0.4 | 19,861 |
| Sieve | 50 | 28 | 18 | 20,358 |
| SortLambda | 89 | 53 | 25 | 29,877 |
| StreamChain | 65 | 23 | 6 | 38,494 |
| StringBuild | 143 | 27 | 12 | 21,271 |
| StringCompare | 97 | 16 | 5 | 22,695 |
| TreeMapOrder | 48 | 25 | 13 | 30,079 |
| WordCount (output differs) | 57 | 38 | 11 | 26,723 |

Three print something else than the JDK (map iteration order or number text is the likely reason [guessed]). A second run of the same module in the same process is at most about 11% faster, so lazy compilation is not the cost. A three-round check of `ArrayListSum`, `Fib` and `StringBuild` gave the same figures within 9% (`results/bench-verified.json`), with module load under 0.5 ms.

### 77 probes against the JDK [measured: `probes.mjs`, then `classify.mjs`]

30 printed the same stdout and stderr and ended the same way. Two of those 30 (uncaught exceptions) match too kindly: the JDK printed a trace and TeaVM printed nothing, which the harness does not reproduce. In Leet70 the test's own `catch` prints the exception, so it matters less there. The probes were chosen to find trouble, so 30 of 77 is not a pass rate for student programs.

| Cause of the other 47 | Count | Examples |
|---|---|---|
| Iteration order of `HashMap`, `HashSet` | 5 | four of five map probes differ |
| Exception of the right class, message missing or different | 13 | `/ by zero`, index messages, `NumberFormatException` text |
| Exception of the wrong class | 2 | `substring`, empty iterator |
| Exception not thrown or not catchable, or other wrong behaviour | 8 | negative array size, unused bad cast and array store silently dropped, `StackOverflowError` not catchable, `assert` runs, class-initializer failure |
| Unsupported API | 3 | `Scanner`, threads, a `String.format` specifier |
| Compiler rejects valid source | 2 | the smallest `double` and `float` literals |
| Non-ASCII output | 2 | characters outside ASCII are printed wrongly |
| Numbers and their text | 5 | `x % 0`, format rounding, `Math.exp(1)`, `Double.toString` |
| Other library behaviour | 3 | `Random` with a bound, `shuffle`, record `hashCode` |
| Language semantics | 2 | `Long` cache; subclass static block runs before superclass's |
| Fixed by the host, not the compiler | 2 | the clock is 0; `System.exit` status is ignored |

Follow-ups [measured: `probes.mjs --follow-ups`]: when the value is used, the bad cast does throw `ClassCastException`; the array store and negative size become engine traps that Java code did not catch.

## Where the frontier is

This note measures one rival; J2CL and other compilers are in H1 and H2. Beat it on every row.

## Who chose differently

TeaVM translates bytecode, so it needs `javac` first, and its library is its own, not the JDK's [read: Leet70 `code-runner/vendor/README.md`]. That is where most of the behaviour differences come from [guessed].

## What it means for Qahwa

- **Speed targets.** Ready in well under 100 ms cold and under 10 ms warm would be a clear win; the floor to beat is 1.0 s cold and 96 ms warm. The quarter-processor host multiplies every millisecond of CPU.
- **Do the library work once.** A program that reaches formatting costs TeaVM 0.9 s even when warm. Library code must be checked and lowered ahead of time, so that reaching it costs copying, not compiling.
- **Run speed.** On 19 of 20 benchmarks TeaVM under Liftoff is 1.1 to 8 times slower than the JDK's first call (`PrintLines`, which only prints, is faster); `Fib`, plain calls and arithmetic, is at the slow end. Beat TeaVM on every benchmark, and treat the JDK's first call as the stretch target.
- **Keep modules small.** Aim at or below 20 KB for a typical answer, and much below 255 KB for formatting.
- **Behaviour is a second way to win.** Match the JDK's `HashMap` order, exception classes and messages, integer and floating-point rules, `Double.toString`, `Random`, UTF-8 output, and initialization order. Put these probes in the test suite.
- Keep measuring on the real host shape (one core, limited) before claiming a margin.

## Still unknown

- Times on the hosted quarter processor: run `all.mjs` in the Linux image with a CPU quota.
- Memory growth across many compiles: `tools/bench mise x node@22.24.0 -- node experiments/baseline/memory.mjs` (takes minutes).
- How often real students hit each kind of difference; only reference answers exist.
- Why a raw UTF-8 byte write also printed wrongly under TeaVM.
