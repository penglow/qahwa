# E3. Precompiled library method bodies

Searched and measured 2026-12-23. Apple M6 (arm64), macOS 27.2.1,
Rust 1.100.1 with LLVM 23.1.5, and Node 22.24.0 with `--liftoff-only`.
The [experiment README](../../experiments/stencils/README.md) has the repeat command.

## Question

Can Qahwa emit reachable library methods by copying precompiled Wasm bytes
and filling in final function indices, and what does that save over emitting
the same body opcode by opcode?

## Short answer

[Measured] Yes for direct calls in this fixture. At 127 body copies, median
complete-module emission fell from 5.92 to 1.08 µs for the native emitter and
from 14.66 to 1.89 µs for the Wasm emitter. Both paths produced identical
bytes. The saved work is small in absolute terms on these synthetic modules.

## Evidence

[Read] The `call` immediate is a function index encoded as unsigned LEB128.
Index 127 takes one byte (`7f`), while 128 takes two (`80 01`). Each code
entry carries its own byte length, and the code section carries a payload
length. Final indices can therefore affect both prefixes.
[Core spec, binary instructions § Control Instructions](https://webassembly.github.io/spec/core/binary/instructions.html#control-instructions),
[binary values § Integers](https://webassembly.github.io/spec/core/binary/values.html#integers),
[binary modules § Sections, Indices, and Code Section](https://webassembly.github.io/spec/core/binary/modules.html).

[Measured] A native build tool encodes one synthetic `(i32) -> i32` method
before the two emitter builds. It records the byte offset and helper ID at
each call immediate and leaves that immediate out of the saved bytes. The
runtime emitter copies the prefix, bytes between the fixups, and tail while
inserting the two shortest-form indices. The ordinary path emits the
same 17 arithmetic rounds and two calls using the shared Rust body recipe.
Both paths append directly to the code-section buffer and share body-length
calculation and module framing.

[Measured] The exported function chains either 1, 16, 127, 128, or 256
distinct function indices with copies of that body. All copies call two
shared helpers at indices `N` and `N + 1`. Node checked byte equality and
`WebAssembly.validate` for both paths on both builds, then instantiated
all 20 modules and compared five signed inputs per module against a
JavaScript reference. The 127-copy check also reads the two call encodings
from the code section and checks the first body's length of 128 bytes.

[Measured] The table is the second of two runs through `tools/bench`.
Each case used 3 warmup pairs and 13 timed pairs with alternating path
order. Each batch emitted `ceil(131072 / N)` modules. Values are elapsed
nanoseconds per complete module, including buffer allocation and section
writing. Rust `Instant` times native batches within the process. Node
`performance.now()` times each Wasm batch around one export call. The
timed region starts with an already running emitter and excludes
precomputation, output transfer or validation, and execution of the
emitted code.

| Body copies | Output bytes | Native opcodes median / min (ns) | Native stencil median / min (ns) | Wasm opcodes median / min (ns) | Wasm stencil median / min (ns) |
|---:|---:|---:|---:|---:|---:|
| 1 | 191 | 352.4 / 308.7 | 307.9 / 267.8 | 365.1 / 355.7 | 267.6 / 258.4 |
| 16 | 2,156 | 1,034.4 / 955.6 | 421.1 / 385.4 | 2,032.1 / 1,978.7 | 444.3 / 425.7 |
| 127 | 16,957 | 5,916.9 / 5,470.9 | 1,084.2 / 1,044.8 | 14,656.3 / 14,035.2 | 1,887.5 / 1,788.9 |
| 128 | 17,218 | 5,882.3 / 5,594.8 | 1,198.3 / 1,099.9 | 15,053.9 / 14,330.9 | 2,176.6 / 1,945.9 |
| 256 | 34,498 | 11,794.2 / 11,309.8 | 2,185.3 / 1,999.9 | 32,708.7 / 29,623.0 | 4,586.7 / 3,685.2 |

[Measured] Across the two runs, median speedups were 1.14–1.15× native
and 1.36–1.37× Wasm at one copy. For 127 through 256 copies, they were
4.91–5.69× native and 6.92–7.91× Wasm.

[Measured] The stored stencil is 129 bytes, comprising 125 body bytes and
two two-byte fixup records. The linked body takes 127, 128, or 129 bytes
before its length prefix. Fixups add zero emitted bytes relative to ordinary
emission. Two five-byte call slots would use 8, 7, or 6 extra bytes per
copy, respectively, plus a byte in the length prefix for the 127-byte
body. The stripped binaries containing both strategies are 360,672 bytes
native and 22,577 bytes Wasm. The ordinary path encodes from a Rust recipe.
Sizing against serialized compact IR requires a separate comparison.

## Where the frontier is

[Read] Xu and Kjolstad's OOPSLA 2021 copy-and-patch compiler used
precompiled machine-code fragments. Their Wasm-to-machine-code experiment
reported 4.9–6.5× the compilation speed of the Liftoff version they tested.
CGO 2026's TPDE emits machine code from SSA with a single code generation
pass. Its Wasmtime case study reported compilation 3.10× faster than
Cranelift with fast register allocation and 1.53× slower than Winch.
Both papers time engine-side compilation. This experiment times producing
portable Wasm bytes before the engine loads them. The search found no
comparable method-body storage and emission measurement for this task.
[Copy-and-Patch Compilation, abstract](https://arxiv.org/abs/2011.13127),
[TPDE, § VI-B and Fig. 5](https://aengelke.net/pubs/2602-cgo1.pdf).

## Who chose differently

[Read] LLVM's Wasm object convention uses five-byte function-index
relocation fields so a linker can write any index at a fixed offset.
`wasm-ld --compress-relocations` strips the extra bytes, but its manual
documents that this option is incompatible with debug output because
offsets move. This fixture starts with no bytes reserved for the indices
and computes lengths as it writes the final module.
[Wasm linking conventions § Relocation Sections](https://github.com/WebAssembly/tool-conventions/blob/main/Linking.md#relocation-sections),
[WebAssembly lld documentation § Usage](https://lld.llvm.org/WebAssembly.html#usage).

## What it means for Qahwa

Keep span copying as a candidate for already-lowered, stable library bodies.
Assign final indices after reachability, derive each body size from its fixed
bytes and relocated immediates, then write its prefix and spans. Bodies that
need call-site specialization or inlining still need a representation that
can be transformed.

## Still unknown

The fixture reuses one hot stencil with two cheaply resolved symbols and
preselected reachable methods. Cold startup, reachability cost, real
library coverage, and end-to-end Java compilation remain open. A production
format would also need to handle larger offsets, imports, type and tag
indices, WasmGC type groups, and debug-offset remapping. The next comparison
should use diverse Java library bodies, including tiny and relocation-dense
methods, and measure both emission time and packed storage against compact
opcode IR under the same module layout.
