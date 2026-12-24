# Optimizer experiments

Run from the repository root with the repository's test tools installed.

```sh
tools/bench mise x node@22.24.0 -- node --liftoff-only experiments/optimizer/measure.mjs
```

For assembly, validation, and correctness checks alone, append `--check` to the same command. The recorded run was on an Apple M6 (arm64), macOS 27.2.1 build 26B7131, Node 22.24.0, wasm-tools 1.264.0, and Binaryen 134.a. [Recorded results](results-node22.md) include median and minimum. Raw process, batch, lowering, and CLI samples are written to `out/survey/measurements.json`. The survey rebuilds its own modules in that directory. The inherited `workloads/build.mjs` can still build named WAT/Wasm fixtures separately.

## What is timed

- **Size** is uncompressed Wasm bytes after stripping custom sections from the original hand-written modules. Binaryen receives the same stripped input and is asked to strip debug sections from its output.
- **Load** is synchronous `WebAssembly.Module` plus `WebAssembly.Instance`, including the module start function if present. **First call** is the first exported `run(n)` and includes any deferred Liftoff compilation and input construction inside that call. **First total** measures both together. Each sample comes from a fresh Node process. File reading, Node startup, and a warm-up with an unrelated empty Wasm module are outside the interval. Node's lazy-compilation defaults stay enabled.
- **Warm** is the per-call time from nine batches on each same instance, with a bounded batch size selected by eight untimed calls. There are seven fresh processes per variant, with eleven for the two dispatch/boxing input sizes. The runner rotates variant order each round and shares samples when the same binary and input appear in another table. Medians and minima are over the raw first-run samples or pooled warm batch averages. GC during a sample counts toward its time. Tiny input results include JS-to-Wasm call overhead.
- **Lowering** times the tree or SSA conversion of one already-checked digit step into WAT. It uses eleven batches of 4,000 lowers after two batches per form for warm-up. The common module shell, assembly, and verification sit outside this interval. These are JavaScript lowering costs on a fixed input.
- **CLI** is wall time for five fresh `wasm-opt` executions, including process launch, parsing, pass execution, and file I/O. The rewrite-only row runs the same CLI with no optimization pass. The closed-world configuration runs `--closed-world -O3 --gufa -O3` on the scalar-boundary list and stream fixtures.

## Correctness and controls

Every binary passes `wasm-tools validate` and runs in Node 22 with `--liftoff-only`. Each selected input gets a fresh instance, with both its first and second outputs checked against an independent JavaScript reference. The timed processes also check the exported result. Inputs include list growth and box-cache boundaries, decimal carries, small and merge-sized sorts, and empty inputs where the fixture supports them. This is success-path checking for these fixtures. The inherit​ed prototypes use an undifferentiated exception tag and omit many Java cases such as observable wrapper identity, user-defined comparators, and observable map iteration.

- `dispatch-boxing` uses the inherited list's `i * 7 % 1000` values and sum with a fixed-capacity backing array and a monomorphic indexed getter. Switches independently vary `call_ref` versus `call` to the same target and boxed versus primitive storage. The explicit bounds check, target signature, receiver cast, loops, and startup cache remain in every variant. The same binaries run at 8 and 128 elements. The unused-function row adds 64 unreferenced functions to the boxed virtual module at 128 elements, each with the same signature and a distinct literal.
- `internal-form` compares direct tree emission with a small region-local SSA lowering over the inherited digit step. Both receive the same checked expression tree and emit the same stack code with sharing off and with it on. The runner asserts byte equality for both pairs. The borrowed loop shell implements the loop-carried state. Full control-flow SSA, effect modeling, and local assignment policy are outside this probe.
- The full list, linked list, expression tree, matrix multiply, arithmetic, stream, sort, builder and word-count variants are cumulative unless their labels explicitly identify a single toggle. The stream first call builds its source list, which later calls reuse. Matrix multiplication likewise reuses its prebuilt matrices. The builder returns a hash over every emitted UTF-16 code unit. The word counter uses a synthetic dictionary and checks counts in dictionary order. The sort checks sorted values by checksum.
