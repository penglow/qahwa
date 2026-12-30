# F18: The dense form of cold code, and the plain form the interpreter runs

Searched: 2026-12-30. This session made no new web search; the frontier is from [F17](f17-cold-code.md) and the reading recorded there. Versions: Node 22.24.0 (V8 12.4.254.21-node.57) run with `--liftoff-only`, Binaryen 134, Rust 1.100.1 with the sysroot in `.tools/rust-wasm`, Python 3.14.10, Apple M6. All runs are in [`experiments/dense-form`](../../experiments/dense-form/README.md); the compiler is still 615,078 bytes.

## Question

1. How dense can cold WebAssembly code get when every function can still be read by itself? Count tables, indexes and codes; test the ideas in steps (a) to (g); report bytes for limits 1, 2, 5, 10 and 20; verify that a decoder rereads every function. Can the decoder stay near 1.5 KB and decode under 25 ns per instruction with `--liftoff-only`?
2. Which plain form is fastest and simplest for a tiny `no_std` Rust interpreter compiled to WebAssembly at `opt-level` z and s: a stack machine with `match`, the same with fused pairs, a register form, or table dispatch with a loop or tail calls? Measure warm and first-run time per original WebAssembly instruction, interpreter bytes, `br_table` scaling, calls between compiled and interpreted code, and whether decoding 40,000 instructions once plus executing 150,000 stays under 0.8 ms.

## Short answer

- **The density goal is met and beaten.** At limit 5 the best exact form is **117,880 bytes from 290,001 raw bytes (40.6%, 0.846 bytes/instruction)**. F17 estimated 46% and the milestone plan budgeted 43%. All 2,217 runs (139,416 instructions) decode back exactly, `bad=0`. The simpler decoder form with 12-bit codes is 118,542 bytes (40.9%) [measured].
- **The decoder goals are not met.** A hand-written Rust decoder for that simpler form, compiled to WebAssembly, is **5,956 bytes** at `opt-level` z (and 7,725 at 2), not about 1.5 KB. It decodes 40,463 instructions in **37,843 bytes** (0.935 bytes/instruction) at **22.3 ns/instruction** at z and **19.1** at opt 2, so the rate is under 25 ns/instruction, but **40,463 decoded plus 150,021 executed takes 1.09 to 1.23 ms**, over the 0.8 ms load target. The decoder writes eight-byte records per instruction, not yet stack bytecode [measured].
- **The plain form to use is the stack machine with `match`.** It is second-smallest (894 bytes at z, 889 at s) and within about 0.1 to 0.6 ns/instruction of the fastest warm result. Fused pairs are fastest (0.86 to 1.49 ns/instruction) but 43% larger (1,273/1,268 bytes) and need a fusion pass. Registers are smallest (821/816 bytes) but slower. Table dispatch is 3 to 5 times slower and larger [measured].
- **Tiny functions are dominated by first-call compilation, not interpretation.** On a fresh module the first run of the 48-instruction function is about 20 ns/instruction (17 to 20 for small forms), but the 17-instruction function reads 3,900 to 5,200 ns/instruction because about 60 to 85 µs of fixed engine work is divided by 17. Warm execution is 1 to 2 ns per original instruction [measured].
- **Density ideas:** opcode contexts and a grammar over opcodes pay; grammar over immediates and expanding `tee` do not; local first-use ranks help; alignment bytes are a 0.2% saving; stack-type opcode contexts are only estimated (about 11.8 KB more at limit 5 before grammar interactions); copying duplicate runs is negligible [measured/estimated].

## Evidence

### 1. Exact dense format measurements

The corpus is the 82 valid programs of `tests/programs6` and `tests/student` counted by `experiments/cold-code`; a cold run is a maximal run of instructions whose block ran at most the limit per program. `model.py` parses every instruction and round-trips all 214,337 instructions of the module with 0 failures. `denseformat.py` encodes and decodes each candidate; `density.py` checks every run of every limit and reports `bad=0` for every row below [measured].

Raw and candidate totals in bytes (limit 5 percentages; table, index and payload all counted):

| Candidate (item) | limit 1 | limit 2 | limit 5 | limit 10 | limit 20 | limit 5 % |
|---|---:|---:|---:|---:|---:|---:|
| Raw bytes | 207,236 | 240,211 | 290,001 | 317,292 | 339,966 | 100% |
| a: separate basic streams | 111,356 | 126,631 | 149,740 | 162,223 | 172,644 | 51.6% |
| a: split small/large constants | 111,429 | 126,785 | 149,935 | 162,424 | 172,864 | 51.7% |
| b: opcodes, 16 frequency groups | 97,464 | 110,624 | 130,521 | 141,147 | 149,959 | 45.0% |
| b: opcode groups + field contexts | 97,208 | 110,202 | 129,831 | 140,284 | 148,985 | 44.8% |
| c: Re-Pair grammar over opcodes | 94,423 | 106,933 | 125,369 | 135,620 | 143,832 | 43.2% |
| c: grammar over opcodes + fields | 108,804 | 122,312 | 142,693 | 153,468 | 162,220 | 49.2% |
| c: grammar over all but constants | 99,123 | 111,933 | 131,140 | 141,056 | 149,641 | 45.2% |
| d: local first-use + move-to-front | 108,839 | 124,141 | 147,284 | 160,195 | 170,774 | 50.8% |
| f: drop alignment (canonical 0) | 109,619 | 124,584 | 147,214 | 159,484 | 169,711 | 50.8% |
| f: expand `tee` to `set`+`get` | 112,666 | 128,254 | 151,741 | 164,476 | 175,073 | 52.3% |
| b+d+f combined | 93,050 | 105,885 | 124,956 | 135,505 | 144,205 | 43.1% |
| **all useful features (best, acdf_full15)** | **87,985** | **100,167** | **117,880** | **128,109** | **136,301** | **40.6%** |
| **simpler 12-bit decoder form** | **88,173** | **100,556** | **118,542** | **128,973** | **137,283** | **40.9%** |

The best row combines opcode contexts, grammar over opcodes only, local first-use MTF with three opcode contexts, one shared offset stream with two codebooks, four branch codebooks, three block codebooks, call recency, alignment dropped, and the new-value codebook for constants; its limit-5 bytes split into 8,404 header, 4,712 index, 104,764 payload (140 bytes more header and 21 bytes more index than the 3-byte index variant, but 1,000 bytes less payload). It beats F17's gzip figure at each reported limit: 87,985 vs 91,976 at limit 1, 117,880 vs 126,696 at limit 5, 128,109 vs 138,063 at limit 10 (7.0% smaller at limit 5) [measured against the F17 table].

At limit 5 the separate contributions of the pieces of the simpler stream are: opcode entropy 67,584 bytes raw; opcodes conditioned on the previous opcode 45,751; local first-use MTF 21,224; `local.get`/`set`/`tee` contexts 23,328; i32 constants 14,412; calls 10,100; offsets 12,286; alignment 1,709; block types 329; branches 1,874. These are lower bounds before code/table overhead; the exact format's tables and payload are included in the totals above [measured, `estimates.py`].

Extra trials [measured or estimated]:

- **e, stack types.** Symbolically simulating the operand stack succeeds on all 1,488 functions (0 errors). Conditional opcode entropy given the top one/two operand types is 59,136/54,371 bytes vs 67,584 unconditional at limit 5; charging 72 bytes per context table for 6 or 19 contexts gives a net saving of 8,016 or 11,844 bytes. Top three types are worse than top two because of 34 contexts. This is an estimate on raw opcode entropy, not integrated with the grammar; the grammar may already capture part of it [measured estimate, `extras.py`/`stacktypes.py`].
- **f, blocks and alignment.** `end` and `else` opcodes cost about 2,950 bytes in the opcode-context form at limit 5; a separate structure stream was not tried. Dropping alignment is legal because alignment is only a validation hint; canonicalizing it to 0 saves about 2% of the basic form but only 0.04% of the full form. Expanding `local.tee` into `set`+`get` makes every tested config larger.
- **g, duplicate runs.** Exact raw duplicates: 107 extra runs, 292 instructions, 31 groups, about 13 bytes estimated saving at limit 5. Opcode-sequence duplicates: 380 extra runs, 1,749 instructions, 106 groups, under about 114 bytes at four bits per instruction saved minus run overhead. Same-length functions with at least 90% of opcodes shared cover 19 runs and 490 instructions. Not worth implementing.

### 2. Decoder

`decode_blob.py` takes the first 715 runs at limit 5 (40,463 instructions) and builds the simpler decoder form with 12-bit maximum code length. The blob is 37,843 bytes: 4,004 header, 1,341 bit-packed index, 32,498 payload, with 474 grammar rules over 95 opcodes; its Python decoder matches every field. The Rust reader is `interp/src/decoder.rs`, built with `build.sh` at `opt-level` z and 2 and run under Node with `--liftoff-only` [measured]:

| Decoder build | bytes (raw) | checksum | decode ms median (min) | ns/instruction | + 150k execute ms median (min) |
|---|---:|---:|---:|---:|---:|
| opt z, wasm-opt -Oz | 5,956 (6,222) | 908572782, matches | 0.901 (0.812) | 22.3 | 1.233 (1.089) |
| opt 2, wasm-opt -Oz | 7,725 (7,999) | 908572782, matches | 0.772 (0.713) | 19.1 | 1.088 (1.024) |

The execute part is the stack-z interpreter running 150,021 original instructions (0.332 ms median, 0.310 min). The checksum is the 32-bit rolling digest of opcode and fields over all 40,463 decoded instructions, so field decoding is verified, not only opcode counts. The decoder writes 8 bytes per instruction (opcode and digest) rather than executable plain form; a full decode-to-bytecode pass is likely somewhat slower. The earlier full-featured decoder (before the local-MTF rewrite) was similar in speed and larger; an inlined variant reached 1.49 ms minimum but 9,568 bytes. The 1.5 KB target was missed by a factor of four, and the combined load target by 36% to 54% [measured].

The decoder is a direct lookup implementation: at header parse it decodes each canonical codebook into a 4,096-entry table, expands grammar rules into an opcode stack, and reads each run's token codes, then each instruction's fields in a single bit reader. It assumes the 12-bit limit and the simpler configuration (three local codebooks, other streams single-context).

### 3. Plain forms and time

Three real cold functions, 130 (17 wasm instructions), 684 (28) and 1152 (48), were translated by `programs.py` into the three forms and verified to give the same checksums as a Python reference for every variant: -891386341, 2084500504 and 1343158088. Every interpreter is a `no_std` Rust crate compiled to wasm32-unknown-unknown and then `wasm-opt -Oz --flatten --rereloop -ocimfs=0`; sizes are the processed wasm, raw sizes in parentheses in the experiment output. Timings are medians of at least 7 (warm) or 5 process samples (first run and load), with minima in parentheses [measured, `bench.mjs`, output in `target/dense-form/q2.json`].

| Form, opt | bytes opt (raw) | warm f130 ns/instr | warm f684 | warm f1152 | first f1152 | 150k load ms |
|---|---:|---:|---:|---:|---:|---:|
| stack z | 894 (941) | 1.05 (1.05) | 1.58 (1.54) | 2.00 (1.87) | 20.8 | 0.262 (0.243) |
| pairs z | 1,273 (1,329) | 0.96 (0.96) | 1.40 (1.38) | 1.41 (1.24) | 20.0 | 0.245 (0.215) |
| regs z | 821 (894) | 1.22 (1.21) | 2.11 (2.09) | 1.53 (1.36) | 17.4 | 0.241 (0.201) |
| dispatch loop z | 1,449 (1,534) | 3.83 (3.04) | 6.33 (6.23) | 6.66 (5.93) | 205.7 | 0.880 (0.751) |
| dispatch tail z | 1,498 (1,649) | 4.09 (2.83) | 7.35 (6.12) | 7.89 (7.47) | 233.5 | 0.942 (0.897) |
| stack s | 889 (937) | 0.95 (0.92) | 1.55 (1.54) | 1.63 (1.32) | 20.8 | 0.199 (0.193) |
| pairs s | 1,268 (1,325) | 0.86 (0.82) | 1.38 (1.36) | 1.49 (1.22) | 20.0 | 0.225 (0.222) |
| regs s | 816 (890) | 0.86 (0.85) | 1.52 (1.46) | 1.81 (1.80) | 20.0 | 0.219 (0.216) |
| dispatch loop s | 1,444 (1,528) | 3.67 (3.48) | 5.90 (5.61) | 6.48 (5.45) | 224.8 | 0.912 (0.787) |
| dispatch tail s | 1,974 (2,202) | 2.48 (2.47) | 5.36 (4.67) | 5.56 (5.08) | 289.9 | 0.711 (0.583) |

First-run numbers for the smaller functions show the fixed cost clearly: f130 is 3,782 to 5,228 ns/instr and f684 is 317 to 990 ns/instr across builds, because the fresh module's first call pays the engine's lazy compilation of the interpreter function (about 64 to 89 µs) divided by only 17 or 28 instructions. The 48-instruction figures in the table are the fairer first-run comparison; in a real module that engine work happens once and is amortized over all cold code. The sums match the reference checksums in every run. The `load` column executes 150,021 original instructions across all three functions; about 0.2 to 0.33 ms is execution in the small forms.

**`br_table` scaling** [measured, `brtable.mjs`; generated wasm, 2,000,000 dispatches per sample, 9 samples in each of 5 processes]:

| Cases | 1 | 2 | 4 | 8 | 16 | 32 | 64 | 128 | 256 |
|---|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| median ns/dispatch | 1.09 | 1.07 | 1.35 | 1.45 | 1.59 | 1.75 | 1.73 | 2.24 | 2.77 |
| minimum | 0.63 | 0.73 | 0.83 | 1.01 | 1.22 | 1.36 | 1.47 | 1.95 | 2.40 |

The result matches the closed form for every case (for 256 cases it is 256,991,808). Even 256 cases are about 2.8 ns per dispatch, far below the 5 to 8 ns of the handler-table interpreter; the cost is not the reason dispatch is slow. The slow part is the per-handler call and state load/store.

**Calls** [measured, `bench-calls.mjs`; 500,000 iterations, 9 samples per process, 5 processes; compiled stubs all inline-never]:

| Case | z median (min) ns | s median (min) ns |
|---|---:|---:|
| compiled direct call + volatile store (`direct`) | 0.44 (0.35) | 0.45 (0.35) |
| compiled loop calls four helpers by match (`direct_regs`) | 1.02 (0.88) | 1.60 (1.04) |
| compiled loop calls helper through pointer (`callout`) | 2.72 (2.44) | 2.98 (2.84) |
| entered interpreter, empty program (`enter_empty`) | 2.87 (2.56) | 2.74 (2.69) |
| entered interpreter, f130's 17 instructions (`enter_f130`) | 12.03 (10.73) | 11.74 (10.73) |
| entered interpreter, 3 pushes + call to compiled helper + ret (`enter_call`) | 6.61 (5.93) | 6.69 (5.86) |

`enter_empty` is the compiled-to-interpreted entry cost. `enter_call` runs a synthetic bytecode program `const 40000; const 5; call i32; ret` through the interpreter's call opcode into a compiled helper, so subtracting the empty entry gives about 3.8 ns for the interpreted-to-compiled call plus its three surrounding bytecodes. There is no measured full call_indirect path from an interpreter frame into an arbitrary compiled function of a Java signature; the two stub tables stand in for the per-signature helpers.

## Where the frontier is

F17 found no one storing cold code densely inside a WebAssembly module; the closest known work is profile-guided code compression, which moves cold code out of the hot binary and unpacks it on entry (Debray and Evans, PLDI 2002, report 13.7 to 18.8% smaller programs) [read in F17, not reread this session]. Our result is 59.4% smaller than the raw cold bytes at limit 5 (40.6% remains), and 7% smaller than gzip on the same cold bytes, while keeping each run randomly accessible through a packed index. The remaining frontier is the decoder: a full random-access codec with arithmetic/Huffman tables has never been shown inside a 1.5 KB budget, and our 12-bit-table prototype is 6 KB. A byte-aligned or fixed-code form could be much smaller to decode, at some cost in density; that trade-off is not measured here. No claim is made about prior art on tiny wasm interpreters beyond F17's reading.

## Who chose differently

- F17's calculation used pair substitution on instruction symbols and a single table per stream; the exact encoder here separates opcodes from immediates and applies Re-Pair only to opcode sequences. Including immediates in the grammar added 19 to 25 KB of table overhead and helped only the payload of rare patterns, so it was rejected.
- F17 suggested about 45% of bytes; the measured best full form is 40.6% at limit 5, close to the entropy bounds, so a different compressor can gain only a few percent more before adding expensive per-symbol models. The stack-type estimate is the one untested model that could still save several KB.
- Table dispatch and tail calls are common designs for bytecode interpreters, but under Liftoff they lose badly to Rust `match` for a tiny interpreter: each handler call is a real wasm call, while `match` stays in one function and compiles to a jump table or compare tree. Pairs win on speed but need bytecode fusion and cost 40% more binary.

## What it means for Qahwa

- Use the dense format: at limit 5 it turns 290,001 raw cold bytes into **117,880 bytes** (40.6%), about **172 KB saved**, with exact round-trip verification for all 2,217 cold runs. Across limits 1 to 20 it stays between 40.1% and 42.5% of raw bytes. This is better than the 43% budgeted in the milestone plan, so the byte side of step 7 has room.
- The decoder, not the format, is the blocker. The measured prototype costs 6.0 KB and decodes at 19 to 22 ns per instruction. Decode alone meets the 25 ns target, but decoding 40k instructions plus running 150k takes 1.1 to 1.23 ms, over the 0.8 ms budget. To fit the load budget, either cold functions must be decoded lazily (only functions actually called; fewer than about 25,000 instructions at the measured rate) or the decoder must be about twice as fast, and the 1.5 KB size target needs a fundamentally simpler codec than this one.
- Build the production interpreter as the stack machine with `match` (894 bytes at z, 889 at s): it is simplest, has no fusion or register-allocation pass in the decoder, and runs warm code at 1 to 2 ns per original instruction. Fused pairs are a later option if warm execution matters and the decoder can fuse on the fly; registers save 73 bytes but need register allocation and run slower; handler tables should not be used.
- Keep the cold threshold near 5 for density; at lower limits the amount of code is smaller but the decoded share is similar. Alignment can be dropped as a canonical zero; `tee` expansion and grammar over immediates should not be built. Stack-typed opcode contexts are worth one prototype if another 5 to 10 KB of density is needed, but must be measured inside the grammar, not added to the current estimate.
- Tiny functions pay about 60 to 90 µs on their first call in this benchmark because the engine compiles the interpreter lazily; in the full module that is one cost per compilation, not per function, but it must be counted in the first-compilation budget.

## Still unknown

- **Whether a 1.5 KB decoder can reach even 45 to 50% density.** A fixed-width or byte-aligned code with no Huffman tables, no grammar and no LUT would be small enough, but its bytes were not measured; building that variant and its decoder is the next experiment. The current decoder's tables alone (12-bit LUT per codebook, grammar stack, field switches) explain most of the 6 KB.
- **The real cost of decoding into executable stack bytecode**, including variable-length local names, `call` targets and general `if`/`else`/`block` lowering. The 22 ns figure is a table-driven field decoder plus a digest, not a bytecode generator.
- **Stack-type contexts:** the 8 to 12 KB estimate assumes the grammar does not already capture the same redundancy; only an integrated encoder and decoder can tell.
- **Calls between compiled and interpreted code** with real signatures and multiple results. The stub helpers measure the mechanism's order (about 3 ns per interpreted-to-compiled call, 3 ns for empty compiled-to-interpreted) but not the generated wrappers or a full `call_indirect`.
- **The full interpreter:** only the i32 operations of three real cold functions are implemented. All numeric widths (i64, f32, f64), block result types, branches with values, tables, memory.grow, traps, exceptions and unaligned hosts are untested; a production interpreter will be larger than 894 bytes.
- **Hostile input and limits:** the Python decoder is checked for valid blobs only; the Rust decoder uses unchecked pointers and fixed scratch sizes. Bounds, recursion limits, maximum decoded bytes and maximum work per function still need tests.
- **Whether 40,000 instructions is the right load for `Main.java`:** the 0.8 ms target was tested with 40k decoded and 150k executed as asked. How many cold instructions `Main.java` actually decodes and executes, and how many cold functions are never called, should be counted with the splitter before fixing the cold limit.
