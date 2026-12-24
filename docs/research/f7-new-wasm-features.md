# Custom descriptors and newer WebAssembly features

Searched 2026-12-23. Measured Node 22.24.0 (V8 12.4.254.21-node.57), Node 24.23.0 (V8 13.6.233.17-node.66), Node 26.14.0 (V8 14.6.202.34-node.58), and wasm-tools 1.264.0 on an Apple M6, macOS 27.2.1 (26B7131), arm64.

## Question

Can Qahwa put each class's method table in a WebAssembly custom descriptor, and what does that change for Liftoff?

## Short answer

[measured] None of the three Node builds accepted either descriptor encoding without an experimental flag. With the flag, Node 24 accepted the older encoding and Node 26 accepted the current encoding. On flagged Node 26, the descriptor layout removed one explicit field per receiver and made median dispatch 25–41% slower in the test. Allocation results varied between runs.

## Evidence

- [read] A descriptor is a WasmGC struct value associated with an allocation. It can hold a class's method table. `struct.new_desc` takes an exact descriptor reference, which excludes descriptor subtypes at the allocation site. `ref.get_desc` retrieves it, including through a base type where the result may be an inexact reference. The proposal also defines descriptor-based casts. [Custom Descriptors overview, “Exact Types” and “New Instructions”](https://github.com/WebAssembly/custom-descriptors/blob/main/proposals/custom-descriptors/Overview.md#exact-types).
- [read] The Community Group advanced Custom Descriptors and JS Interop to phase 3 on 2026-01-27. Upstream V8 staged the core part on 2026-03-26 and kept JS interop separately flagged. The tested Node 26 release embeds V8 14.6, where descriptors are pre-staged and off by default. The upstream staging change therefore does not establish support in this Node binary. [Phase 3 vote](https://github.com/WebAssembly/meetings/blob/main/main/2026/CG-2026-01-27.md#update-on-custom-descriptors-thomas-lively), [proposal tracker](https://github.com/WebAssembly/proposals#phase-3---implementation-phase-cg--wg), [V8 staging commit](https://chromium.googlesource.com/v8/v8/+/351bc5208a7d9fa3bfff869a70b856198c8c2e6b), [Node v26.14.0 V8 feature flags](https://github.com/nodejs/node/blob/v26.14.0/deps/v8/src/wasm/wasm-feature-flags.h#L66-L117).
- [read] Node 24's V8 decoder reads a descriptor operand from ordinary `struct.new` when the target type has a descriptor. The current encoding uses the separate `struct.new_desc` opcode 0xFB 0x20. The probe varies just that opcode between its two descriptor fixtures. [Node v24.23.0 V8 decoder, `PopDescriptor` and `DecodeGCOpcode`](https://github.com/nodejs/node/blob/v24.23.0/deps/v8/src/wasm/function-body-decoder-impl.h#L4629-L4653), [proposal binary encoding](https://github.com/WebAssembly/custom-descriptors/blob/main/proposals/custom-descriptors/Overview.md#binary-format).
- [read] In the tested Node 26 version, Liftoff's `RefGetDesc` loads the object's map and then the descriptor from that map. A direct WasmGC field read can fetch the explicitly stored table in one field load. Both timed variants still have to read the table slot and do `call_ref`. The extra dependent lookup is consistent with the observed slowdown. [Node v26.14.0 V8 `RefGetDesc`](https://github.com/nodejs/node/blob/v26.14.0/deps/v8/src/wasm/baseline/liftoff-compiler.cc#L7602-L7615).

### Installed engines

[measured] “Runs” means the binary validates and both exports run in Liftoff with results checked against a JS checksum. The standard fixture also passed the independent wasm-tools validator, and the current fixture passed it with `custom-descriptors` enabled. [Repeat the probes](../../experiments/liftoff/README.md#custom-descriptors).

| Node | Explicit WasmGC field | Current descriptor encoding | Legacy descriptor encoding |
| --- | --- | --- | --- |
| 22.24.0 | Runs | Rejects descriptor type. Flag is unrecognized. | Same rejection. |
| 24.23.0 | Runs | Requires flag, then rejects opcode `fb20`. | Runs with `--experimental-wasm-custom-descriptors`. |
| 26.14.0 | Runs | Runs with `--experimental-wasm-custom-descriptors`. | Requires flag, then rejects ordinary `struct.new` on a described type. |

[measured] `node --v8-options` also reports branch hinting off by default in the tested Node 22 and 24 builds and on by default in Node 26. Compilation hints are experimental and off by default in all three. Branch probabilities and compile priorities could matter to a future target. This experiment did not test whether either kind of hint changes generated Liftoff code or startup. [Node v26.14.0 V8 feature flags](https://github.com/nodejs/node/blob/v26.14.0/deps/v8/src/wasm/wasm-feature-flags.h#L59-L65).

### Dispatch and allocation costs

[measured] Both binaries were timed on Node 26 with the same flags. Two distinct shared tables target different functions, and receiver payloads vary with the seed and array index. Allocation timing includes writing each new receiver into the WasmGC array. Dispatch timing includes the array read, table lookup, indirect call and checksum addition. Numbers are ns per object or call, median / minimum over 21 samples per variant in each of two invocations.

| Run | Layout | Wasm bytes | Allocate + store per object | Load + dispatch + sum per call |
| --- | --- | ---: | ---: | ---: |
| 1 | Explicit field | 395 | 5.65 / 4.11 | 5.69 / 4.52 |
| 1 | Descriptor | 398 | 4.83 / 3.78 | 8.05 / 6.10 |
| 2 | Explicit field | 395 | 4.94 / 4.24 | 5.97 / 4.81 |
| 2 | Descriptor | 398 | 5.86 / 3.93 | 7.48 / 5.72 |

## Where the frontier is

[read] Google identified J2CL as the first toolchain with descriptor support. It reported a potential 9–10% reduction in the Wasm heap for Sheets on V8 from the core feature. The Community Group discussion also called out higher fixed memory when the compiler loses type-merging opportunities. Those findings concern a production-scale workload and an engine configuration different from this Liftoff test. [Blink intent to experiment, August 2025 reply](https://groups.google.com/a/chromium.org/g/blink-dev/c/_uPKlWwz_Lw), [May 2025 CG notes](https://github.com/WebAssembly/meetings/blob/main/main/2025/CG-05-20.md), [January 2026 CG notes](https://github.com/WebAssembly/meetings/blob/main/main/2026/CG-2026-01-27.md#update-on-custom-descriptors-thomas-lively).

## Who chose differently

[read] J2CL supports descriptors as an emitter option. Its default public build uses a method-table reference field on each object. Its optional descriptor path uses the same idea of a shared method table with `ref.get_desc` for lookup. [J2CL source review, “Type layout and calls”](h1-j2cl.md#type-layout-and-calls).

## What it means for Qahwa

Keep the baseline layout on standard WasmGC. Represent class identity and method-table lookup independently of their eventual Wasm storage so a later emitter can choose where to put the table. Consider a descriptor emitter when the deployed engine can validate and run the desired encoding without experimental flags and real-program measurements show a worthwhile memory or interoperability benefit.

## Still unknown

The fixture has two tables for one object type and uses a warm loop. It does not measure descriptor cast instructions, subtype hierarchies, JavaScript interop, cold execution or retained heap size. Garbage collection and array write barriers can affect the allocation samples. To measure the memory and speed tradeoff, compare peak and retained heap, first result and steady-state execution on paired Java workloads with realistic inheritance and the deployed Node binary.
