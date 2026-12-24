# F4. A checked tree, small SSA, or acyclic e-graphs

Searched 2026-12-23. Measured on an Apple M6 with Node 22.24.0 `--liftoff-only` and wasm-tools 1.264.0. [Repeat and measurement protocol](../../experiments/optimizer/README.md).

## Question

What should sit between Java checking and Wasm encoding, and when does an additional representation earn its cost?

## Short answer

Keep the checked tree as the input to structured emission. A small SSA region is a candidate when value sharing or a dataflow proof is awkward to express on that tree. A general CFG or acyclic e-graph needs measurements on work that actually requires its extra machinery.

## Evidence

- [measured] The prototype lowers one checked `int` digit step both ways. It uses the same containing arithmetic module, loops, source operands, and local declarations. The direct path recognizes the sibling quotient/remainder pattern by operand identity. The region-local SSA path numbers values, records the quotient once, and lowers the shared computation to a `local.tee`/`local.get` pair. It has single definitions for expressions and explicit in/out values, with loop-carried state handled by the shared Wasm shell. [Prototype](../../experiments/optimizer/workloads/internal-form.mjs).
- [measured] For each setting of quotient sharing, the driver requires the tree and SSA Wasm binaries to be byte-identical. Both forms use the same reference probes. This holds output encoding and runtime behavior constant across the representation comparison. The on/off pair tests whether sharing changes the resulting code's runtime and size. [Results](../../experiments/optimizer/results-node22.md#internal-form-n--3000).
- [read] The relevant arithmetic identity requires Java's integer quotient and remainder behavior. The region uses a positive constant divisor, so the transformation reassociates no effectful operations and cannot introduce a division exception. The bounded workload exercises positive digit steps. [JLS 25 §§15.17.2–15.17.3](https://docs.oracle.com/javase/specs/jls/se25/html/jls-15.html#jls-15.17.2).

## Where the frontier is

- [read] Fallin's 2026 Cranelift write-up compares its classical optimizer with its acyclic e-graph-based mid-end on Sightglass. The latter gave roughly 2% faster output with 7–8% more compilation time. Within that design, keeping multiple alternatives gave about 0.1% execution improvement over the eager choice on the tested suite. The results make its SSA-based representation with a CFG skeleton interesting by itself. They provide little basis for spending Qahwa's first-run budget on extraction and multiple alternatives this early. [Fallin, “Evaluation and tradeoffs”](https://www.cfallin.org/blog/2026/04/09/aegraph/#evaluation-and-tradeoffs).
- [read] TPDE demonstrates fast machine-code generation directly from existing SSA inputs. Its LLVM-IR benchmark reports 8–24× compilation speedup versus the LLVM `-O0` backend at similar output performance. This gives a target for avoiding data movement between representations. Qahwa emits structured Wasm and hands it to another compiler, so that machine-code result answers a different question. [Schwarz, Kamm and Engelke, TPDE, abstract and §5](https://arxiv.org/abs/2505.22610).

## Who chose differently

- [read] Carbon separates its parse tree from its semantic IR, which enables checking and lowering to consume semantic facts in a dedicated representation. Cranelift's mid-end takes the alternative of reusing SSA value storage while placing side-effecting operations in a CFG skeleton. Both illustrate keeping a representation only where later stages use it. [Carbon toolchain architecture](https://docs.carbon-lang.dev/toolchain/docs/), [Cranelift acyclic e-graph RFC](https://github.com/bytecodealliance/rfcs/blob/main/accepted/cranelift-egraph.md).

## What it means for Qahwa

Keep evaluation order, source positions, exceptional edges and required Java runtime checks explicit at the tree-to-Wasm boundary. Apply local arithmetic rewrites to already-proven primitive operations. Consider creating SSA regions on demand for shared computations, dominance-based proof of checks, and inlining that spans more than one block. Keep the proof and emission cost separate in benchmarks so that equivalent output stays an interpretable control.

## Still unknown

- The measured generator runs in JavaScript and outputs WAT for one fixed expression region. Its timings do not estimate Rust native or Rust-as-Wasm overhead, memory traffic, real byte encoding, or per-method SSA cost.
- Test both forms on multi-block loops and exceptions. Measure block parameters, critical edges, exceptional exits, restructured Wasm control flow and source positions. Include a case a direct tree peephole fails to recognize and one where SSA adds work without improving the output.
- Compare an acyclic value graph only after the chosen SSA pipeline has interacting rewrites worth testing. Report code size, peak allocation and first total as well as optimizer time.
