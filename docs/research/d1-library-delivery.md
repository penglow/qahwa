# D1. Library delivery and size

Searched: 2026-12-23. Measured with Temurin 25.0.5.1+2, Python 3.14.10, wasm-tools 1.264.0 and Node 22.24.0 Liftoff on an Apple M6. Repeat with `sh experiments/library/repeat.sh`.

## Question

What library material must be distributed with the compiler, and how much must go into each compiled program?

## Short answer

The compiler needs access to all supported declarations and the bodies or compiler-supplied implementations that future programs may reach. A self-contained program needs only its reachable implementations and the associated types, initializers, constants, and dispatch data. The bounded sample measures the distinction. It provides no estimate of total library implementation bytes.

## Evidence

**[measured] API inventory.** Batched `javap -protected` and JDK reflection agreed per type on declared public and protected methods, constructors, fields, abstract methods and native methods. The sample is the explicit list in [`api/count.py`](../../experiments/library/api/count.py) plus the 43 `java.util.function` interfaces. It includes a wider group, some dependency types and all visible overloads on those types, including APIs outside Qahwa's initial scope. Inherited members count at their declaration, and private helpers and class initializers are outside the tally. [JDK 25 `javap` options](https://docs.oracle.com/en/java/javase/25/docs/specs/man/javap.html#options), [Java SE 25 `Class.getDeclaredMethods`](https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/lang/Class.html#getDeclaredMethods()).

| Group | Types | Methods | Constructors | Fields | Abstract | Native | Methods or constructors with JDK bodies |
|---|---:|---:|---:|---:|---:|---:|---:|
| lang | 33 | 753 | 51 | 125 | 22 | 15 | 767 |
| exceptions | 30 | 16 | 95 | 0 | 0 | 0 | 111 |
| util | 50 | 1,090 | 56 | 4 | 184 | 0 | 962 |
| wider | 10 | 293 | 25 | 11 | 4 | 4 | 310 |
| stream | 9 | 264 | 0 | 3 | 149 | 0 | 115 |
| function | 43 | 79 | 0 | 0 | 41 | 0 | 38 |
| Total | 175 | 2,495 | 227 | 143 | 400 | 19 | 2,303 |

**[measured]** Reflection flags 112 bridge methods and 112 synthetic members in these rows. The handoff's 2,322 was the number of non-abstract methods and constructors, including the 19 native methods. These numbers describe the JDK sample. Qahwa's supported surface and count of Java implementations depend on its manifest, overload choices, bridge generation, and reuse of shared bodies.

**[measured] Signature sizes.** Normalized `javap` declarations are 166,166 bytes raw, 18,824 with zlib level 9, and 16,656 with xz preset 9. The handoff's lossy packed sketch still totals 41,417 bytes raw after placing member names in ID order. It is 18,333 with zlib and 15,392 with xz. The sketch omits information such as `throws`, full member type names and class modifiers, and has no complete decoder. Even the normalized text omits information needed for a full checker, such as constant values and annotation defaults. Compression results exclude decoder code, indices and loading work. The size target is uncompressed and includes the compiler.

**[measured] Output accounting.** A hand-authored `i32` library has six bodies. The app calls `adjust`, which calls `addOne` and `doubleIt`. Each stripped module was validated with wasm-tools and exercised in Node on three inputs, including signed overflow. The split module exposes all six routines. Retention was specified explicitly for this fixture.

| Delivery in this fixture | Bytes needed for the first program | Library bodies in the program module |
|---|---:|---:|
| Full library merged with the app | 97 | 6 |
| Reachable library bodies merged with the app | 67 | 3 |
| Separately precompiled library and importing app | 199 (library 144 + app 55) | 0 |

The full six-body library is needed across possible programs. In the merged case, the compiler distribution is responsible for storing those bodies in some form. The 67-byte sample output is the output cost with trimming, not the size of that compiler-side representation. In the split case the full dependency can be cached across programs, and the app contains an import and its caller. This fixture has no shared GC types or class initialization across modules.

## Where the frontier is

**[read]** TeaVM 0.17 feeds WasmGC generation more directly from its own intermediate form, avoiding a detour through the representation used by its JavaScript backend. Its release notes describe the pipeline change without a matching split of shipped versus per-app library bytes or library preparation time for a Liftoff-only compiler. The [H2 note](h2-other-java-to-wasm.md#teavm-java-bytecode-to-wasmgc-javascript-c) identifies its class-file library. Qahwa can skip more runtime preparation by distributing its own already-checked form. [TeaVM 0.17.0 release notes, Wasm GC backend](https://teavm.org/docs/release-notes/0.17.0.html).

## Who chose differently

**[read]** TeaVM ships Java class files and converts them through its dependency and output pipeline. A split Wasm library can cross module boundaries via exports and imports, as the sample does. Emscripten's dynamic linking convention additionally specifies loader and table/linear-memory conventions. It is useful precedent for the cost of the loader and ABI. The convention does not establish a Qahwa WasmGC class, class initialization or exception-tag ABI. [H2, TeaVM](h2-other-java-to-wasm.md#teavm-java-bytecode-to-wasmgc-javascript-c), [WebAssembly dynamic linking, Overview](https://github.com/WebAssembly/tool-conventions/blob/main/DynamicLinking.md#webassembly-dynamic-linking).

## What it means for Qahwa

| Candidate | What ships | Work per program |
|---|---|---|
| Compile Java library source each time | Source, or a lossless source archive | Lex, parse and check requested declarations and bodies, then lower and link the closure. Useful reference for the benefit of prechecking. |
| Embed a checked tree | Checked declarations and bodies, with indices for lazy lookup | Read signatures on demand, walk and lower selected bodies, then link. |
| Embed compact checked internal code | Signature/index tables, bodies and dependency summaries | Discover reachability from summaries, lower only the bodies selected for output, then link. |
| Precompiled runtime module | Signature data plus a library Wasm module and its ABI | Emit an importing app and arrange to supply the full runtime module. The sample proves the accounting for a simple function ABI. |

**[read, measured]** Distribute a versioned signature table with build-time checked bodies and explicit dependency summaries as the first candidate to measure. Keep the signature row, reachable-body directory and relocation numbers distinct so final numbering follows the closure. Use [D2](d2-reachability.md) for reachability and [E2](e2-snapshots.md) for load state. [E3](e3-precompiled-library.md) owns the comparison with relocatable instruction stencils.

## Still unknown

The real body bytes, private helper closure, lossless signature representation with O(1) access to frequently used names, and compile time for source versus checked tree versus checked internal code. Compare identical original implementations of a string operation and a collection on stripped raw size and decode/check/link time, then report output retention on Leet70 cases. Test a separate module only if there is a use case for caching the runtime across programs, with shared GC types, exception tags and class initialization included in its ABI test.
