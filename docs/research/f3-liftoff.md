# Startup cost of unused WebAssembly functions in Liftoff

Searched 2026-12-23. Measured Node 22.24.0 (V8 12.4.254.21-node.57) and wasm-tools 1.264.0 on an Apple M6, macOS 27.2.1 (26B7131), arm64.

## Question

When Leet70 runs with `--liftoff-only`, how much startup time does including unreachable library code add?

## Short answer

[measured] Adding 1,000 unreachable GC bodies (83,005 extra bytes) added 124–147 µs to the median time through the first call in two lazy runs. Eager compilation added 1.39–1.42 ms. In lazy mode all of the extra bodies stayed uncompiled, and almost all of the added time was in `new WebAssembly.Module`.

## Evidence

- [read] Liftoff tracks Wasm stack values in registers, constants and spill slots while it emits native code in one pass. Its instruction selection can use immediates for some operations. The pinned Node build sends an `i32.add` with a suitable constant through the immediate path. [V8 Liftoff design, “Code generation in Liftoff”](https://v8.dev/blog/liftoff), [Node v22.24.0 V8 source, `BinOp`](https://github.com/nodejs/node/blob/v22.24.0/deps/v8/src/wasm/baseline/liftoff-compiler.cc#L2124-L2142).
- [read] In this Node release, lazy **compilation** is on by default and lazy **validation** is off. The module constructor still validates the lazily compiled bodies. `CompileLazy` performs baseline compilation when execution first reaches a function. The benchmark disables the native-module cache to measure a new compilation from bytes each time. [Node v22.24.0 V8 source, `CompileNativeModule`](https://github.com/nodejs/node/blob/v22.24.0/deps/v8/src/wasm/module-compiler.cc#L1896-L1936), [`CompileLazy`](https://github.com/nodejs/node/blob/v22.24.0/deps/v8/src/wasm/module-compiler.cc#L1090-L1140), [`NativeModuleCache`](https://github.com/nodejs/node/blob/v22.24.0/deps/v8/src/wasm/wasm-engine.cc#L201-L228).
- [measured] All variants have the same four types, one export and two reached functions. The added bodies have no imports, exports, initialization or references from live code. The tiny bodies do a parameter-dependent add. The GC bodies include a loop, dependent arithmetic, an array load, and struct reads and a write. The 100 GC and 1,000 tiny variants are close in byte size but have different body counts and operations.
- [measured] A separate code-printer run on the 1,000-GC-body module found no Wasm functions emitted during construction or instantiation with lazy compilation. It emitted function indexes 0 and 1 during the first call. With eager compilation it emitted all 1,002 during construction. Neither mode emitted additional Wasm functions on the second call. All variants passed wasm-tools validation and the timed calls matched their expected results. The tier check confirmed the entry ran in Liftoff. [Repeat both runs](../../experiments/liftoff/README.md#unreachable-library-bodies).

[measured] First recorded run. Times are µs, median / minimum across 31 samples per row. “Module” covers decoding, validation and any eager code generation. “Through first call” is measured directly from just before construction to the returned result.

| Mode | Added bodies | Wasm bytes | Module | Instance + export | First call | Second call | Through first call |
| --- | --- | ---: | ---: | ---: | ---: | ---: | ---: |
| Lazy | none | 118 | 37.88 / 25.04 | 1.92 / 1.50 | 3.71 / 3.21 | 0.08 / 0.04 | 43.29 / 31.38 |
| Lazy | 1,000 tiny | 9,122 | 132.42 / 96.29 | 3.88 / 1.88 | 3.79 / 3.25 | 0.08 / 0.04 | 139.17 / 102.25 |
| Lazy | 100 GC | 8,419 | 66.46 / 44.42 | 2.21 / 1.54 | 4.17 / 3.21 | 0.04 / 0.04 | 72.58 / 50.08 |
| Lazy | 1,000 GC | 83,123 | 181.63 / 158.96 | 3.88 / 2.08 | 4.00 / 3.38 | 0.08 / 0.04 | 190.21 / 165.00 |
| Eager | none | 118 | 40.38 / 21.17 | 1.79 / 1.04 | 0.21 / 0.17 | 0.08 / 0.04 | 41.83 / 22.54 |
| Eager | 1,000 tiny | 9,122 | 1,318.96 / 935.75 | 7.54 / 1.71 | 0.38 / 0.21 | 0.08 / 0.04 | 1,326.75 / 939.71 |
| Eager | 100 GC | 8,419 | 262.58 / 207.08 | 2.58 / 1.08 | 0.29 / 0.17 | 0.08 / 0.04 | 265.63 / 209.92 |
| Eager | 1,000 GC | 83,123 | 1,452.13 / 1,205.25 | 5.08 / 2.13 | 0.38 / 0.25 | 0.08 / 0.04 | 1,457.71 / 1,209.50 |

[measured] The second invocation reproduced the relative order in both modes. The two similarly sized variants differed by roughly a factor of two in lazy time through the first call. Body counts and instruction mix vary together in that comparison, so the data cannot split their effects.

| Added bodies | Lazy through first call, µs | Eager through first call, µs |
| --- | ---: | ---: |
| none | 52.38 / 31.96 | 44.83 / 22.29 |
| 1,000 tiny | 153.29 / 104.71 | 1,184.75 / 907.21 |
| 100 GC | 73.33 / 54.04 | 263.71 / 190.42 |
| 1,000 GC | 175.88 / 125.75 | 1,439.38 / 1,199.21 |

## Where the frontier is

[read] The CGO 2026 TPDE study compares baseline WebAssembly backends in Wasmtime. In its Sightglass/PolyBench setup, direct single-pass Winch compiled 1.53× as fast as the TPDE backend. TPDE still compiled 3.10× as fast as Cranelift with its fast register allocator, and TPDE's generated code ran 1.19× as fast as Winch's. Those numbers include translation and linking in Wasmtime and give no estimate for unused WasmGC code in Node. [Schwarz, Kamm and Engelke, §VI-B and Figure 5](https://aengelke.net/pubs/2602-cgo1.pdf#page=10).

## Who chose differently

[read] TPDE's Wasmtime prototype spends an analysis pass on lowered Cranelift IR so its one emission pass has information such as liveness. Its authors attribute 41% of compilation time to Wasm-to-CLIF translation. Liftoff targets fast startup by emitting directly from Wasm. Qahwa controls the input bytes here, so pruning the input is a lever it can use with the existing engine. [TPDE §VI](https://aengelke.net/pubs/2602-cgo1.pdf#page=9), [V8 Liftoff design](https://v8.dev/blog/liftoff).

## What it means for Qahwa

Use reachability to omit dead library methods from per-program binaries. Lazy compilation already avoids their native code generation, so count the expected engine savings mainly in construction and validation. Compare those savings and the byte reduction with the time Qahwa spends doing reachability on real programs.

## Still unknown

The timings start from in-memory bytes in warmed processes and use synthetic, unreferenced bodies. They exclude startup of Node itself, file I/O, encoding and linking in Qahwa, and any extra Wasm types, tables, globals, elements or data that a real library would add. The tens-of-nanoseconds second-call times approach timer resolution. Repeat the split for paired linked programs with and without dead-code elimination, on the production Node image and CPU quota, before using these figures for the Leet70 latency budget.
