# F1 and F2. Optimizing code that runs once

Searched 2026-12-23. Measured on an Apple M6 with Node 22.24.0 `--liftoff-only`, wasm-tools 1.264.0, and Binaryen 134.a. [Repeat and measurement protocol](../../experiments/optimizer/README.md).

## Question

Which optimizations save more time on one Liftoff run than Qahwa would spend applying them, and which deserve further work?

## Short answer

Start with reachability and direct calls at sites that have a proven target. Gate inlining, check elimination, and representation changes on proof and code size. Treat first execution as the budget for a run-once compiler. Warm throughput alone cannot establish that budget. A heavier pipeline needs an end-to-end result that includes analysis, code generation, Wasm load, and the first call.

## Evidence

- [measured] The indexed-list control keeps the getter body and signature constant when changing `call_ref` to `call`. It can separately replace the boxed backing array with `i32` storage while retaining the same initialization and loop shape. All variants use the same data and sum. The 8-element case stays in the `Integer` cache and the 128-element case crosses it. [Control and run sizes](../../experiments/optimizer/README.md#correctness-and-controls).
- [measured] The other fixtures change more code at once. The full list adds inlining, iterator scalar replacement, check removal, then a specialized backing array. The push-stream probe compares the original sink chain, a fused loop with boxed direct lambdas, and a loop with primitive intermediates. The stream source stays boxed and is initialized on the first invocation. [All variant rows](../../experiments/optimizer/results-node22.md).
- [measured] Headline results. "First" is load plus first call, the figure that matters for one run; "warm" is per call after warm-up. Each cell is naive to best variant, median µs, with the speed-up from medians and, in brackets, from minima. One busy-machine run; hand-written modules, so no compile time is included. Repeat: `tools/bench mise x node@22.24.0 -- node --liftoff-only experiments/optimizer/measure.mjs` ([all rows](../../experiments/optimizer/results-node22.md)).

| Program | Changes that gave most | First | Warm |
|---|---|---|---|
| list, n=2000 | devirtualize (1.17x alone), then unboxed array | 243 to 168, 1.45x (1.48x) | 50 to 9.6, 5.3x |
| linked walk | devirtualize (1.30x alone), inline, checks | 199 to 126, 1.58x (1.42x) | 70 to 11, 6.1x |
| expression tree | one switch function in place of virtual calls | 201 to 160, 1.25x (1.34x) | 64 to 30, 2.2x |
| matrix multiply | range checks proven (1.46x), against 1.61x with no checks | 383 to 262, 1.46x (1.43x) | 243 to 126, 1.9x |
| stream pipeline | fuse (1.33x), then no boxes and inlined lambdas | 256 to 157, 1.63x (1.61x) | 48 to 2.7, 18x |
| word count | String-keyed map, unboxed values, one lookup | 439 to 283, 1.55x (1.57x) | 196 to 85, 2.3x |
| sort with lambda | inline the comparator, remove checks | 315 to 208, 1.51x (1.52x) | 142 to 34, 4.2x |
| StringBuilder and ints | `array.copy`, digits written straight into the buffer | 230 to 176, 1.30x (1.37x) | 59 to 24, 2.4x |
| digit arithmetic | constant-divisor rules | 109 to 96, 1.13x (1.08x) | 17 to 11, 1.5x |

- [measured] Binaryen's closed-world `-O3 --gufa -O3` took the naive list from 243 to 165 µs and the naive stream from 256 to 203 µs, but `wasm-opt` took about 20 ms, against 10 ms for a run with no passes (process launch and file I/O included). `-O1` gained nothing on either. (Same command.)
- [read] Evaluating a Java invocation still requires argument evaluation, receiver-null behavior, and the selected implementation's normal or abrupt completion. Boxing and unboxing have identity and null rules, and Java's left-to-right evaluation and required division behavior constrain rewrites. [JLS 25 §§15.7, 15.12.4 and 15.17.2](https://docs.oracle.com/javase/specs/jls/se25/html/jls-15.html), [JLS 25 §§5.1.7–5.1.8](https://docs.oracle.com/javase/specs/jls/se25/html/jls-5.html#jls-5.1.7).

The effort column describes the implementation work to investigate. It carries no estimate of Qahwa's measured pass latency.

| Optimization | Evidence or opportunity | Effort and proof needed |
|---|---|---|
| Whole-program devirtualization | [measured] The controlled getter, full list, linked walk, and expression tree cover one and several possible targets. | Low when a final receiver or allocated class proves the target. More work when propagating receiver types through bodies and tracking reachable overrides, erased bridges and class initialization. |
| Inlining | [measured] List helpers, sort comparator and linked getters give direct-call versus inline examples. | Low for a bounded set of direct leaf bodies. Code size, first compilation and additional live values limit larger cases. Preserve argument evaluation, exceptions and source locations. |
| Scalar replacement | [measured] The list's `+escape` variant gives the iterator a scalar cursor and expected modification count. | Medium for fresh, nonescaping, non-identity-observed allocations with known reads and writes. Interprocedural escape and alias analysis are a separate cost. |
| Removing boxing | [measured] The control isolates an `i32` array from a boxed array. The full list and word count change collection representation. | Low for locally proven box/unbox pairs. High across collection or generic boundaries because representation can escape via nulls, identity, aliases, callbacks, reflection, or erased casts. |
| Repeated null, bounds and cast checks | [measured] Matrix and full list vary checks. Matrix rows and sizes originate from the same initializer in this workload. | Start with local dominance, known types and fixed array lengths. Propagating proofs through calls and loops requires alias and effect facts. A hardware trap cannot stand in for a Java exception. |
| Generic and lambda specialization | [measured] The word counter specializes string keys and the sort specializes its comparator. | Medium for a closed in-package body and a small number of clones. Budget clones by call sites and bytes. Preserve erased entry points, bridges and null/cast checks for other paths. |
| Stream fusion | [measured] The sequential, pure `filter/map/reduce` probe exhibits the combined gain from fusion, dispatch and boxing changes. | High for general pipelines. Encounter order, short-circuiting, stateful ops, callbacks and failure behavior need explicit rules. Start with a narrow set of library patterns with differential tests. [Java SE 25 Stream package specification](https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/util/stream/package-summary.html). |
| Strength reduction | [measured] Digit sum variants compare power-of-two masks, multiplication for constant division, and sharing a quotient and remainder. | Low for a few proven typed rules. Reusing a validated quotient precedes choosing a target-dependent reciprocal sequence. Use signed edge cases and guard against index and loop overflows. |

## Where the frontier is

- [read] Google Sheets reports that speculative inlining and devirtualization together sped up Chrome calculation time by roughly 40%. V8's speculative `call_indirect` inlining plus deoptimization reports over 50% average speedup on Dart microbenchmarks and 1–8% on its larger benchmarks. These results include machinery enabled by optimizing tiers. Qahwa's comparison uses static proofs and a Liftoff-only engine. [Google Sheets case study, “A hard road pays off”](https://web.dev/case-studies/google-sheets-wasmgc), [V8, “Speculative Optimizations for WebAssembly”](https://v8.dev/blog/wasm-speculative-optimizations).
- [read] Streamliner reports parity with imperative code on 10 of 11 microbenchmarks and successful optimization of 77% of 6,879 observed stream pipelines. A 2026 alternative fuses maps and filters using `mapMulti`, allowing the pipeline to remain in the library. These JVM results establish useful alternatives for finding fusion candidates. The open comparison is first-run cost and coverage for source-to-Wasm under Liftoff. [Streamliner evaluation](https://cs.au.dk/~amoeller/papers/streamliner/), [Compile-Time Java Stream Fusion via `mapMulti`, §§3–4](https://arxiv.org/abs/2605.02691).

## Who chose differently

- [read] Binaryen's GUFA propagates facts across the Wasm module and requires a closed world. Its guide recommends considering later local passes to exploit those facts. This operates after Wasm lowering. Qahwa can recognize some exact receivers, erased bridges and library operations from Java types before encoding the module. [Binaryen WasmGC Optimization Guidebook, “GUFA” and “Closed World”](https://github.com/WebAssembly/binaryen/wiki/GC-Optimization-Guidebook#gufa).

## What it means for Qahwa

Use shared reachability facts to remove unreferenced library bodies and resolve exact call sites. Measure the extra generation time against the reduction in first total. Inline under a byte budget for hot-looking leaf sites. Prioritize straightforward small-region arithmetic rewrites and check proofs next. Keep representation specializations local until null, type, alias and identity proofs extend to their callers and callees. The Binaryen lane supplies an external comparison for experiments.

## Still unknown

- The JS-generated modules have no Java parser, reachability solver, escape analysis, or production code generator. Measure those pass costs and the actual end-to-end break-even on small Leet70 answers on the deployed Linux image.
- The fixtures do not resolve behavior for escaping references, wrapper identity, erased bridge failures, exceptions, dynamic dispatch with changing receivers, or callback effects. Add on/off output and exception differentials against Java before enabling a pass generally.
- Record per-site call or allocation counts and retest inlining and specialization with an output size cap. The exact budget follows from first-run results on the representative workload mix.
