# C1. WebAssembly exception handling

Searched and measured 2026-12-23. Node 22.24.0, V8 12.4.254.21-node.57, `--liftoff-only`, wasm-tools 1.264.0, Apple M6 arm64, macOS 27.2.1. [Reproduction and raw measurements](../../experiments/failures/README.md).

## Question

Which WebAssembly exception form should Qahwa emit, and what does throwing and catching cost with Liftoff?

## Short answer

Use standard `try_table` with a private Java tag carrying a WasmGC `Throwable` reference. Use `catch_ref` or `catch_all_ref` and `throw_ref` for paths that rethrow the same Wasm exception. Both standard and legacy handlers caught actual tagged Wasm throws on the tested Node. They had similar costs for shallow catches. The standard form interoperates with the current specification and can carry a caught exception out of a handler as an `exnref`. [Measured] [Read] [WebAssembly Core §4.6.4, Exception Handling](https://webassembly.github.io/spec/core/exec/instructions.html#exception-handling).

## Evidence

- [Measured] The support probe returned 42 from legacy and standard catches with a WasmGC object payload, from an `exnref` rethrow, and through an empty `try_table`. Both forms caught a JS `Error` via `JSTag` on Node 22.24.0. This establishes support on that patch. [Support probe](../../experiments/failures/c1-support.mjs).
- [Measured] The timed handlers read and accumulated the payload after each catch. Assertions also cover both tag matching and class filtering, the successful call paths, the rethrow chains and two return-code encodings. The no-throw versions of the direct, legacy and standard calls all run the same dependent increment. [Timing probe](../../experiments/failures/c1-exceptions.mjs).
- [Read] The legacy instruction set is specified in a separate addendum. Current Wasm places catch targets on surrounding blocks, and its `catch_ref` forms supply an exception reference as well as any tag payload. [Core §4.6.4](https://webassembly.github.io/spec/core/exec/instructions.html#exception-handling), [Legacy Exception Handling addendum](https://webassembly.github.io/spec/legacy/exceptions/core/).

- [Measured] Saved run in [`results-node22.txt`](../../experiments/failures/results-node22.txt), Node 22.24.0 with `--liftoff-only` on an Apple M6. Median / minimum nanoseconds:

| Step | Older form | `try_table` |
|---|---:|---:|
| Call inside a handler, nothing thrown (a bare call is 1.83 / 1.75) | 1.87 / 1.79 | 1.92 / 1.82 |
| Throw and catch in one function | 75.60 / 72.00 | 75.77 / 72.57 |
| Callee throws, caller catches | 93.36 / 91.19 | 92.98 / 89.24 |
| Pass through 10 frames that each catch and rethrow | 942.4 / 873.2 | 958.6 / 854.1 |

- [Measured] In the same run, a callee that also records the host's stack takes 3,130 / 2,930 ns, against 96.89 / 90.15 ns for one that only creates and throws the object. The cost of a Java exception is almost entirely the cost of its stack trace.
- [Measured] Returning a failure code through 10 frames instead of throwing takes 21.7 / 19.9 ns, and costs nothing measurable when nothing fails (20.5 / 18.6 against 21.1 / 18.4 ns). It would complicate every call for a rare case.

## Where the frontier is

[Read] TeaVM switched its WasmGC output to `try_table` in 0.15.0 in June 2026. Kotlin supports both encodings and currently defaults to legacy for `wasmJs` and standard for `wasmWasi`. This search found implementation and compatibility evidence. A comparable published Java-on-Liftoff measurement of the two encodings remains unknown. Qahwa can match TeaVM's use of the standard instructions and take its timing baseline from the checked local probe. [TeaVM 0.15.0, Wasm GC backend](https://github.com/konsoletyper/teavm/releases/tag/0.15.0#replace-try-with-try_table-instruction), [Kotlin/Wasm FAQ, exception handling version](https://kotlinlang.org/docs/wasm-faq.html#how-do-i-choose-the-exception-handling-version).

## Who chose differently

[Read] Kotlin's JavaScript target keeps the legacy default in a toolchain whose documented browser range includes older engines. The existing J2CL review also found legacy handlers at the revision examined. The deployable Node patch can be probed directly before Qahwa chooses its minimum version. [Kotlin/Wasm FAQ](https://kotlinlang.org/docs/wasm-faq.html#which-browsers-support-kotlin-wasm), [H1, J2CL](h1-j2cl.md).

## What it means for Qahwa

Retain the Java catch type test for a single `Throwable` tag. The cold path can create a subtype with its source location and throw it through the same tag. Use `throw_ref` after cleanup to retain the original exception, including a foreign exception when cleanup must run for one. Keep normal returns on the ordinary Wasm result path. Java observability still requires an independent design for stack traces and for failures that enter Wasm as traps. [C2, explicit checks](c2-explicit-checks.md).

## Still unknown

Run the support probe against Leet70's exact deployed image and representative browser or WASI engines before declaring a minimum version. Only 22.24.0 was measured here, so the Node patch thresholds in the handoff remain unverified. Measure Java Throwable allocation, source metadata and trace capture together in representative programs. The host `new Error()` test includes creating the Error with V8's frame capture and never reads its formatted stack.
