# C2. Explicit null and bounds checks

Searched and measured 2026-12-23. Node 22.24.0, V8 12.4.254.21-node.57, `--liftoff-only`, wasm-tools 1.264.0, Apple M6 arm64, macOS 27.2.1. [Reproduction and raw measurements](../../experiments/failures/README.md).

## Question

Can cold exits preserve the exact failing Java operation and the order of failures while reducing the cost of required null and bounds checks?

## Short answer

Give each access its own cold stub, reached with `br_on_null` for null and one unsigned compare for bounds. Null checks cost almost nothing this way. Bounds checks cost the most, up to 1.7 times on a matrix multiply. In the probes this kept the exact failure location. Each access branches to its own cold stub. The stubs share the exception helper, and the site ID, exception kind, signed index and array length reach a real Wasm handler. On successful paths, no site marker is stored. Proofs that eliminate redundant checks are a separate optimization.

## Evidence

- [Read] Array reads evaluate the array and index expressions before checking for null and then checking the index. Simple array assignment evaluates the right-hand side before the null and bounds checks. Compound assignment must check and read the old element before evaluating its right-hand side. [JLS 25 §15.10.4](https://docs.oracle.com/javase/specs/jls/se25/html/jls-15.html#jls-15.10.4), [§15.26.1](https://docs.oracle.com/javase/specs/jls/se25/html/jls-15.html#jls-15.26.1), [§15.26.2](https://docs.oracle.com/javase/specs/jls/se25/html/jls-15.html#jls-15.26.2).
- [Read] WasmGC's built-in array checks trap on null or out-of-bounds. A nullable struct access can also trap. [WebAssembly Core §4.6.7, Array Instructions](https://webassembly.github.io/spec/core/exec/instructions.html#array-instructions), [§4.6.6, Structure Instructions](https://webassembly.github.io/spec/core/exec/instructions.html#structure-instructions).
- [Measured] The two cold forms use `ref.is_null` with `br_if`, or `br_on_null`, to branch to a per-site exit. Each array exit calls the same helper with a constant site ID and the already evaluated reference and index. The helper uses the saved reference to distinguish null and bounds and reads the immutable length only for bounds. Bounds in the hot path use one unsigned `index >= length` comparison, which also rejects negative indices. The inline variant shares the same tag and payload shape.
- [Measured] At two batch sizes every available variant produced independent checksums of 3,000 (array sum), 1,828,224 (matrix), 499,500 (list) and 168 (sieve), per run. Every matrix result cell was checked as well. The 46 failure/order assertions include positive controls, a null array at the loop condition, a failing simple store whose RHS was evaluated, two potential null or bounds failures, a right-hand bounds failure before the left would fail in the next iteration, and first failures at both access sites. The post-catch order marker verifies exactly which index expressions ran. [Loop probe](../../experiments/failures/c2-loops.mjs).

Some concrete assertions from the fixture. Calls with a negative array length pass a null reference to the access functions.

| Left and right input | First failure | Observed index evaluation |
|---|---|---|
| Null and null | Left null, site 41 | Left |
| Empty and null | Left bounds, site 41, index 0, length 0 | Left |
| Length 1 and empty | Right bounds, site 42, index 0, length 0 | Left, right |
| Length 2 and length 1 | Right bounds, site 42, index 1, length 1 | Left, right, left, right |
| Length 1 and length 1 | Left bounds, site 41, index 1, length 1 | Left, right, left |
| Null left with index −1 | Left null, site 41 | Left |

Cost of one whole run, first saved process, in microseconds (median / minimum). The second process gave the same order. [Saved output](../../experiments/failures/results-node22.txt), Node 22.24.0 with `--liftoff-only` on an Apple M6.

| Program | Engine traps (not valid Java) | Inline checks | Cold exit, `br_on_null` | Checks proven away |
|---|---:|---:|---:|---:|
| Array sum | 1.09 / 0.93 | 1.63 / 1.41 | 1.45 / 1.23 | 0.93 / 0.82 |
| Matrix multiply | 33.55 / 27.74 | 61.62 / 53.37 | 53.29 / 46.63 | not built |
| Linked list | 1.05 / 0.92 | 1.42 / 1.23 | 1.13 / 1.01 | 1.13 / 1.02 |
| Sieve | 2.40 / 2.18 | 3.29 / 2.90 | 3.04 / 2.57 | 2.29 / 2.04 |

[Measured] Per operation, the extra minimum time over the trapping form is 0.01 ns for a null check with `br_on_null`, 0.30 ns for a bounds check (0.15 ns with the length already in a local), 0.02 to 0.04 ns for the division checks, and 0.22 ns for a checked class cast with `br_on_cast_fail`. Bounds checks are therefore the ones worth proving away. Null checks are nearly free in this form.

## Where the frontier is

[Read] TeaVM 0.17.0 reports removing redundant bounds, null and division checks and uses explicit checks in its strict WasmGC path. Kotlin/Wasm enables explicit bounds checks by default and offers a trapping mode. This search found no published per-site cold exit measurements for equivalent checks on Node 22 Liftoff. The local probes establish a baseline for that choice. [TeaVM 0.17.0 release](https://github.com/konsoletyper/teavm/releases/tag/0.17.0), [H2, TeaVM](h2-other-java-to-wasm.md#teavm-java-bytecode-to-wasmgc-javascript-c), [Kotlin/Wasm FAQ, Bounds Checking](https://kotlinlang.org/docs/wasm-faq.html#how-does-kotlinwasm-handle-out-of-bounds-array-access).

## Who chose differently

[Read] J2CL's Wasm target at the revision examined relies on traps for null dereferences and bounds failures. Its documented choice gives up the catchable Java behavior, so its unchecked cost is a control for this study. [H1, Java semantics](h1-j2cl.md#faithfulness-to-java).

## What it means for Qahwa

Give each potentially throwing operation a stable source position and keep exact evaluation order. Several stubs can share a helper when their operands are still available and the helper is invoked within the same effective Java handler scope. The fixture's `try_table` wraps the callee. For a catch in the same Java method, place the cold stub inside the protected Wasm region or preserve equivalent handler routing. A handler must also see the locals and side effects in place when that operation failed.

Track non-null facts for a specific value and signed index ranges under dominating guards. The array sum fixture first checks the array length, then uses the positive induction range below that length. The list uses its loop exit to refine the current node. The sieve's fresh array and fixed loop limits make its explicit checks redundant. The matrix probe keeps all checks because it assumes no shape guarantee for the input arrays and rows. `array.get` and `array.set` still have their Wasm safety checks.

## Still unknown

Repeat on Leet70's deployment engine and with programs measured from first invocation. Large methods may need a different block layout because nesting depth, code size and register pressure can change. Add differential Java cases for source mapping, writes with side effects, compound assignments, nested exception regions and array-store type checks when the compiler has those features. A site ID in this fixture exercises identity and ordering. Source lines and JVM-compatible messages require separate metadata.
