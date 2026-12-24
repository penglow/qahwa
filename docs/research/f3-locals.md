# F3. Can local reuse change whether inlining pays on Liftoff?

**Measured on 23 December 2026.** Yes. On Node 22 Liftoff on ARM64, fresh inlining was faster than direct calls with 10–12 declared `i32` locals and slower with 13–14. Reusing the slots of the two sequential inline copies kept the kernel at 5–9 locals and beat direct calls at every padding level. At the 13-local boundary, the first run took 4.12 ns per iteration with calls, 8.10 ns with fresh locals, and 1.69 ns with reused locals. Two repeats kept that ordering.

## Evidence

The handoff points to the optimizer's [recursive Fibonacci variants](../../experiments/optimizer/workloads/fib.mjs). This experiment uses one straight-line helper and two sequential sites. The two inline variants execute the same Wasm instructions except for local indices. Each padding level changes the number of declared locals without changing the arithmetic or their use. The common driver enters the kernel on every iteration, so the kernel's prologue is paid every time. See the [experiment README](../../experiments/locals/README.md) for the repeat command.

**Measured.** All three runs used Node `v22.24.0`, V8 `12.4.254.21-node.57`, and wasm-tools `1.264.0` on an Apple M6 running macOS `27.2.1` (Darwin `27.2.0`, ARM64). The table gives median / minimum nanoseconds per driver iteration from 21 samples of one million iterations per module in each process. The Wasm byte counts are the same across runs and include the driver. The local counts describe the kernel and exclude its parameter.

| Padding | Variant | Kernel locals | Wasm bytes | Run 1 median / min (ns) | Run 2 median / min (ns) | Run 3 median / min (ns) |
| ---: | --- | ---: | ---: | ---: | ---: | ---: |
| 0 | call | 0 | 154 | 4.14 / 3.93 | 4.81 / 4.17 | 4.20 / 3.91 |
| 0 | inline fresh | 10 | 193 | 1.70 / 1.64 | 2.25 / 1.63 | 1.80 / 1.67 |
| 0 | inline reused | 5 | 193 | 1.68 / 1.64 | 2.22 / 1.64 | 1.92 / 1.64 |
| 1 | call | 1 | 156 | 4.10 / 3.96 | 4.43 / 3.98 | 4.24 / 3.96 |
| 1 | inline fresh | 11 | 193 | 1.72 / 1.63 | 2.33 / 1.67 | 1.79 / 1.63 |
| 1 | inline reused | 6 | 193 | 1.72 / 1.63 | 2.09 / 1.65 | 1.83 / 1.65 |
| 2 | call | 2 | 156 | 4.11 / 3.92 | 4.46 / 3.96 | 4.42 / 3.92 |
| 2 | inline fresh | 12 | 193 | 1.69 / 1.64 | 2.16 / 1.66 | 1.75 / 1.63 |
| 2 | inline reused | 7 | 193 | 1.69 / 1.63 | 1.89 / 1.65 | 1.82 / 1.65 |
| 3 | call | 3 | 156 | 4.12 / 3.94 | 4.62 / 3.88 | 4.36 / 4.05 |
| 3 | inline fresh | 13 | 193 | 8.10 / 7.97 | 8.99 / 8.01 | 8.13 / 7.95 |
| 3 | inline reused | 8 | 193 | 1.69 / 1.64 | 2.30 / 1.67 | 1.69 / 1.63 |
| 4 | call | 4 | 156 | 4.16 / 3.92 | 4.41 / 4.01 | 4.25 / 3.97 |
| 4 | inline fresh | 14 | 193 | 8.50 / 8.34 | 9.23 / 8.34 | 8.64 / 8.40 |
| 4 | inline reused | 9 | 193 | 1.75 / 1.64 | 2.16 / 1.64 | 1.76 / 1.65 |

All 15 modules passed both validators in each run. Every edge-case, warmup, and timed checksum matched the JavaScript reference. Printing and comparing the assembled Wasm confirmed that each inline pair differs only in its local declarations and indices. Both inline variants are 193 bytes because their local counts and indices fit in one byte, and each has the same instruction count and one group of same-typed locals in the binary. Inlining grew the complete module by 37–39 bytes.

**Read in source.** In this Node version, Liftoff keeps initial integer locals as constants through its spill cutoff and allocates and zeroes their stack slots above it. The cutoff depends on the target's count of integer cache registers and excludes parameters. The ARM64 zeroing routine uses straight-line stores for small ranges and a loop for larger ones. [Liftoff's `SpillLocalsInitially` and `StartFunctionBody`](https://github.com/nodejs/node/blob/v22.24.0/deps/v8/src/wasm/baseline/liftoff-compiler.cc#L756-L875), [ARM64 `FillStackSlotsWithZero`](https://github.com/nodejs/node/blob/v22.24.0/deps/v8/src/wasm/baseline/arm64/liftoff-assembler-arm64-inl.h#L1202-L1254).

**Measured in the disassembly.** V8 identified all three inspected kernels as Liftoff code. At 12 fresh locals and at 8 reused locals, the function reserved 16 bytes after the frame header and emitted no clearing loop. At 13 fresh locals it reserved 128 bytes and emitted a loop that stores zero in 4-byte steps. Thus the count crossed both into initial spilling and into the loop on this build. The disassembly also showed 148 instruction bytes at 12 fresh or 8 reused locals, versus 168 bytes at 13 fresh locals.

## What it means for Qahwa

Estimate the declared slot count after reuse when evaluating inlining on Liftoff. For sequential inline sites with non-overlapping lifetimes, a shared bank of correctly typed locals can preserve the benefit of removing the calls. Function entry frequency matters because the extra initialization is in the prologue.

## Limits

The sweep uses deliberate padding to isolate declared count and one integer helper with short, non-overlapping lifetimes. It measures warmed execution with a kernel entry on every iteration. Cold compilation, instantiation, and first-call costs are outside these timings, and a kernel entered once around a long loop would amortize its prologue differently. Reference locals, other V8 builds and architectures, and production Java workloads remain unmeasured. A production check should repeat the sweep on the deployed Node build and measure both first-call and warmed execution on a representative Java workload with inlining.
