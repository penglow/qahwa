# WasmGC failure probes

Run from the repository root. The scripts use `.tools/bin/wasm-tools`, installed by `tools/setup`, and the Node 22 installation selected by mise. Each timed command uses the repository's benchmark lock.

```sh
tools/bench mise x node@22 -- node --liftoff-only experiments/failures/c1-support.mjs
tools/bench mise x node@22 -- node --liftoff-only experiments/failures/c1-size.mjs
tools/bench mise x node@22 -- node --liftoff-only experiments/failures/c1-exceptions.mjs
tools/bench mise x node@22 -- node --liftoff-only experiments/failures/c2-checks.mjs
tools/bench mise x node@22 -- node --liftoff-only experiments/failures/c2-loops.mjs
tools/bench mise x node@22 -- node --liftoff-only experiments/failures/c3-catchable.mjs
tools/bench mise x node@22 -- node --liftoff-only experiments/failures/c3-depth.mjs
tools/bench mise x node@22 -- node --liftoff-only experiments/failures/c4-stacks.mjs
mise x node@22 -- node experiments/failures/c3-memory.mjs
mise x node@22 -- node experiments/failures/c3-memory-worker.mjs
mise x node@22 -- node --liftoff-only experiments/failures/c3-worker-depth.mjs
```

[Recorded output](results-node22.txt) includes two independent processes for `c2-loops.mjs`. The run on 2026-12-23 used Node 22.24.0, V8 12.4.254.21-node.57, wasm-tools 1.264.0, and mise 2026.12.5 on an Apple M6 (arm64), macOS 27.2.1 build 26B7131. For the same Node patch, replace `node@22` with `node@22.24.0`. Pass paths to additional installed Node binaries to `c1-support.mjs` to probe their feature support. `c1-exceptions.mjs` and `c2-loops.mjs` accept `--verify-only` after the script path. `c1-exceptions.mjs --short` omits the two depth tables.

| Script | What it checks |
|---|---|
| `c1-support.mjs` | Catch a WasmGC payload using each EH form, rethrow an `exnref`, and probe `JSTag`. A successful payload probe returns 42. |
| `c1-size.mjs` | Wasm function body and Liftoff machine code sizes for representative handlers and two ways to share a `finally` body. |
| `c1-exceptions.mjs` | Checksums from actual catches, rethrows and propagation by return code, at two iteration counts. Times success, throw/catch, and unwind or propagation through more frames. |
| `c2-checks.mjs` | Success-path costs and checksums for unrolled null, bounds, arithmetic, cast, and array allocation forms. Branch-only forms isolate instruction shape. |
| `c2-loops.mjs` | Array sum, matrix multiply, linked list, and sieve. Verifies their independent checksums and every matrix cell. Array reads and a simple store exercise real tagged failures, including competing faults and observable evaluation order. |
| `c3-catchable.mjs` | Checks whether a typed Wasm throw, engine traps and host throws reach handlers with a direct call, a plain JS relay, or a JS relay that converts a host-visible error to a tagged Wasm exception. |
| `c3-depth.mjs` | Cost per call of a depth counter and of a shadow stack, and the recursion depth on the main thread. |
| `c3-worker-depth.mjs` | Recursion depth inside a worker at several `stackSizeMb` values. |
| `c3-memory.mjs`, `c3-memory-worker.mjs` | What running out of memory does on the main thread and in a worker with `resourceLimits`, and the trap for a huge array. |
| `c4-stacks.mjs` | The offsets `Error.stack` reports for traps and host errors, the instructions at them, and the cost of capturing and formatting. |

Each workload warms and calibrates before timing, then runs interleaved rounds in a fixed order. The single-step C1 table has 21 rounds, each C1 depth table 11, and both C2 scripts 31. The tables report the median and minimum of the same samples. The eight-way unrolled C2 microprobe reports ns per operation. The loop probe reports µs per whole traversal, matrix multiply or sieve.

The timing scripts assemble and compile before measuring. Timed samples include one JS-to-Wasm call per batch and include allocations where the workload performs them. The code-size subruns force eager Liftoff compilation in a separate Node process and read V8's reported `codesize`. Wasm sizes count function body bytes including local declarations, with shared helpers and module sections outside those figures. Machine sizes include emitted instructions for the function, with exception tables and other runtime metadata outside the figure. The experiments use warm runs on one engine and machine. The C3 and C4 scripts were run once each; their output is quoted in the [C3](../../docs/research/c3-stack-overflow-and-memory.md) and [C4](../../docs/research/c4-stack-traces.md) notes, not in `results-node22.txt`. The JDK depths (46,600 to 123,484, varying by run) come from `mise x java@temurin-25 -- java experiments/failures/Depth.java` (Temurin 25.0.5.1, default flags).

See the [C1 note](../../docs/research/c1-exception-handling.md) and [C2 note](../../docs/research/c2-explicit-checks.md) for what the comparisons support.
