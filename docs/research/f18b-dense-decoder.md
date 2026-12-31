# F18b: Size and speed of the decoder prototypes

Searched: 2026-12-30/31. Follow-up to [F18](f18-dense-form.md) (left untouched). Versions: Node 22.24.0 run with `--liftoff-only`, Binaryen 134, Rust 1.100.1 with `.tools/rust-wasm`, Python 3.14.10, Apple M6. All code is in [`experiments/dense-form`](../../experiments/dense-form/README.md); `compiler/` was not touched.

## Question

F18 met the density target (40.6% best, 40.9% for the simpler 12-bit form) and the per-instruction decode rate (19 to 22 ns/instr), but missed two targets:
- Decoder wasm size was **5,956 bytes** (`z`) / **7,725 bytes** (`2`), versus about **1.5 KB**.
- Combined load time (40,463 decoded + 150,021 executed) was **1.09 to 1.23 ms**, versus **0.8 ms**.

Can we close both misses on the unchanged workload (same 715 runs / 40,463 instructions, same 2,217 limit-5 runs / 290,001 raw bytes, same three functions / 150,021 executed instructions) with exact round-trip verification?

## Short answer

- **On the unchanged `recommended_mtf12` format (`decode-40k.bin`, 118,542 B = 40.9%):** optimizing the decoder alone (`dec_v4`) drops wasm size from **5,956 B to 3,902 B** (`z`, -34.5%) and **4,546 B** (`s`), and cuts decode time from **0.840 ms (20.8 ns/instr)** to **0.519 ms (12.8 ns/instr, min 0.408 ms)** at `s`. Combined with `stack-s` (0.158 ms) that is **0.677 ms**, beating **0.8 ms** with zero format change. Header/LUT initialization takes only **0.021 ms**, so 12-bit direct LUTs beat both smaller hybrid LUTs and pure canonical tables.
- **With a simpler zero-Huffman format (`QDF2`, 125,663 B = 43.3% at limit 5, still smaller than gzip's 126,696 B):** replacing all 13 Huffman codebooks with an LSB-first single-pass interleaved stream using Re-Pair grammar + branchless Rice/Exp-Golomb (`i64.ctz`) and storing each terminal's 1-byte field kind in the header shrinks the decoder to **1,857 B** (`dec_qdf2-z`, **-68.8%**) at **0.363 ms (9.0 ns/instr)**, or **2,482 B** (`dec_qdf2_fast-z`, **-58.3%**) at **0.231 ms (5.7 ns/instr, min 0.197 ms)**. Combined with `stack-s` (0.158 ms) that is **0.521 ms** (`dec_qdf2-z`) or **0.389 ms** (`dec_qdf2_fast-z`), with 5,076 or 5,701 more bytes respectively than `recommended_mtf12 + dec_v4-z`.
- **On interpreters:** single-dispatch `regs_v2` with a packed `u32` header load is the fastest tested form at **0.133 ms (0.88 ns/instr, 1,049 B at `s`)**, beating both `stack-s` (0.158 ms, 889 B) and `pairs-s` (0.148 ms, 1,268 B). Single-dispatch `stack_v2` (0.171 ms, 1,046 B) was slower and larger than `stack-s` and should not be used.
- **Byte-for-byte verification:** all 11 decoders match baseline `decoder-z` on every one of the 80,926 `u32` words of `(op, digest)` (`diffs=0`, checksum `908572782`). All 9 interpreters match all three reference checksums. `QDF2` round-trips all runs across limits 1, 2, 5, 10 and 20.
- **Benchmark bug noted in F18:** `bench-decoder.mjs` overwrote `PROG` with `f1152` inside its setup loop, so its `exec150k` ran `f1152` three times (~0.32 ms instead of ~0.16 ms). Even against that inflated ~0.32 ms, both `dec_qdf2-z` (0.683 ms) and `dec_qdf2_fast-z` (0.551 ms) stay well under 0.8 ms.

## Evidence

### 1. Decoders (40,463 instructions, 5 processes × 21 runs, `--liftoff-only --alone`)

Measured by [`bench-followup.mjs`](../../experiments/dense-form/interp/bench-followup.mjs). Every row has `ok=true` and `diffs=0` against baseline `decoder-z`.

| Decoder | Format | Limit 5 blob | Wasm B (raw) | Decode ms med (min) | ns/instr | + `stack-s` 150k | + `regs_v2-s` 150k | Total L5 (blob + dec) |
|---|---|---:|---:|---:|---:|---:|---:|---:|
| `decoder-z` (F18) | `recommended_mtf12` | 118,542 B (40.9%) | 5,956 (6,222) | 0.840 (0.768) | 20.8 | 0.998 ms | 0.973 ms | 124,498 B |
| `decoder-2` (F18) | `recommended_mtf12` | 118,542 B (40.9%) | 7,725 (7,999) | 0.797 (0.705) | 19.7 | 0.955 ms | 0.930 ms | 126,267 B |
| `dec_v4-z` | `recommended_mtf12` | 118,542 B (40.9%) | 3,902 (4,169) | 0.685 (0.489) | 16.9 | 0.843 ms | 0.818 ms | 122,444 B |
| `dec_v4-s` | `recommended_mtf12` | 118,542 B (40.9%) | 4,546 (4,781) | 0.519 (0.408) | 12.8 | 0.677 ms | 0.652 ms | 123,088 B |
| `dec_qdf1-z` | `QDF1-first` | 125,526 B (43.3%) | 3,899 (4,258) | 0.254 (0.201) | 6.3 | 0.412 ms | 0.387 ms | 129,425 B |
| `dec_qdf1_tiny-z` | `QDF1-first` | 125,526 B (43.3%) | 2,317 (2,589) | 0.294 (0.244) | 7.3 | 0.452 ms | 0.427 ms | 127,843 B |
| `dec_qdf1_micro-z` | `QDF1-first` | 125,526 B (43.3%) | 2,077 (2,375) | 0.421 (0.344) | 10.4 | 0.579 ms | 0.554 ms | 127,603 B |
| `dec_qdf2-z` | `QDF2` | 125,663 B (43.3%) | 1,857 (2,071) | 0.363 (0.281) | 9.0 | 0.521 ms | 0.496 ms | 127,520 B |
| `dec_qdf2-s` | `QDF2` | 125,663 B (43.3%) | 2,524 (2,777) | 0.333 (0.285) | 8.2 | 0.491 ms | 0.466 ms | 128,187 B |
| `dec_qdf2_fast-z` | `QDF2` | 125,663 B (43.3%) | 2,482 (2,731) | 0.231 (0.197) | 5.7 | 0.389 ms | 0.364 ms | 128,145 B |
| `dec_qdf2_fast-s` | `QDF2` | 125,663 B (43.3%) | 3,129 (3,430) | 0.224 (0.184) | 5.5 | 0.382 ms | 0.357 ms | 128,792 B |

Key findings from intermediate ablations (same workload):
- **Init vs decode (`dec_v2_lut12-z`):** header + all 13 LUT builds + 474 grammar rules take only **0.025 ms** (`z`) / **0.021 ms** (`2`); decoding the 40,463 instructions takes **0.797 ms**. Shrinking to 9-bit/8-bit hybrid LUTs or pure canonical Huffman was strictly slower (1.038 to 1.483 ms) and larger (3,713 to 4,828 B).
- **MTF cost (`dec_qdf1-z`):** keeping local MTF in `QDF1` took **0.450 ms** (11.1 ns/instr) vs **0.255 ms** (6.3 ns/instr) with plain first-use numbering (`first`), for only **1,817 B** saved at limit 5 (123,709 vs 125,526 B). Dropping MTF is a major speed win.
- **Byte-oriented alternatives ruled out at limit 5 (290,001 raw bytes):** plain 1-byte op + inline LEB is 277,963 B (95.8%); per-run `zlib-9` with an 8 KB shared dict is 191,496 B (66.0%); per-run `LZ4` with a shared dict is 253,904 B (87.6%). Separating opcode grammar from field streams is essential.
- **What made `dec_v4` faster on unchanged `decode-40k.bin`:** precomputing `(op | (spec << 16))` per terminal during init, merging identical field kinds, register-local 64-bit bit buffer with loop-top refill, O(1) downward-growing MTF prepend (`new(0)` is 21.1% of local refs), and direct emit of terminal rule children.
- **What made `dec_qdf2` 1,857 B and 5.5 to 9.0 ns/instr:** zero Huffman codebooks/LUTs/byte swaps, single-pass interleaved stream, branchless Rice/Exp-Golomb via `i64.ctz`, global constant folded (1 unique value in corpus), alignment omitted, and 1-byte `field_spec` per terminal in the header (zero data section, zero opcode range table, zero bitmap buffer).

### 2. `QDF2` exact sizes across limits 1 to 20

Generated and round-trip verified by [`qdf2.py`](../../experiments/dense-form/qdf2.py) (`target/dense-form/qdf2-limits.json`).

| Limit | Raw B | `recommended_mtf12` | `QDF2` total | `QDF2` hdr / idx / payload | `QDF2` % | F17 gzip |
|---:|---:|---:|---:|---:|---:|---:|
| 1 | 207,236 | 88,173 | 93,464 | 7,690 / 5,041 / 80,733 | 45.1% | 91,976 |
| 2 | 240,211 | 100,556 | 106,358 | 8,323 / 4,852 / 93,183 | 44.3% | - |
| 5 | 290,001 | 118,542 | 125,663 | 9,158 / 4,712 / 111,793 | 43.3% | 126,696 |
| 10 | 317,292 | 128,973 | 136,955 | 9,712 / 4,499 / 122,744 | 43.2% | 138,063 |
| 20 | 339,966 | 137,283 | 145,525 | 10,109 / 4,331 / 131,085 | 42.8% | - |

`QDF1-mtf` at limit 5 is **123,709 B (42.7%)**; `QDF1-first` is **125,526 B (43.3%)**.

### 3. Interpreters (150,021 original instructions, 5 processes × 21 runs, `--liftoff-only --alone`)

Each function (`f130`, `f684`, `f1152`) runs in its own instance with its own bytecode and verified checksum.

| Interpreter | Wasm B (raw) | `load150k` ms med (min) | ns/instr | `f130` | `f684` | `f1152` |
|---|---:|---:|---:|---:|---:|---:|
| `stack-z` (F18) | 894 (941) | 0.170 (0.163) | 1.13 | 0.84 | 1.37 | 1.14 |
| `stack-s` (F18) | 889 (937) | 0.158 (0.153) | 1.05 | 0.79 | 1.30 | 1.08 |
| `stack_v2-z` | 1,051 (1,115) | 0.175 (0.169) | 1.17 | 0.88 | 1.38 | 1.20 |
| `stack_v2-s` | 1,046 (1,111) | 0.171 (0.164) | 1.14 | 0.83 | 1.36 | 1.18 |
| `regs-z` (F18) | 821 (894) | 0.162 (0.158) | 1.08 | 0.75 | 1.30 | 1.11 |
| `regs-s` (F18) | 816 (890) | 0.156 (0.153) | 1.04 | 0.71 | 1.30 | 1.07 |
| `regs_v2-z` | 1,054 (1,101) | 0.137 (0.135) | 0.91 | 0.67 | 1.17 | 0.89 |
| `regs_v2-s` | 1,049 (1,097) | 0.133 (0.131) | 0.88 | 0.65 | 1.15 | 0.86 |
| `pairs-s` (F18) | 1,268 (1,325) | 0.148 (0.144) | 0.98 | 0.78 | 1.17 | 1.00 |

## What it means for Qahwa

- **The first benchmark run met the timing budget.** Either `dec_v4-s` on the unchanged format (**0.677 ms** combined with `stack-s`, **4,546 B** decoder, **123,088 B** total at limit 5) or **`QDF2`** with `dec_qdf2-z` (**0.521 ms** combined, **1,857 B** decoder, **127,520 B** total) or `dec_qdf2_fast-z` (**0.389 ms** combined, **2,482 B** decoder, **128,145 B** total) clears 0.8 ms by a wide margin.
- **For the smallest decoder and simplest production implementation, pick `QDF2` + `dec_qdf2-z` (or `dec_qdf2_fast-z` if decoding dominates startup).** It has zero Huffman codebooks, zero LUT RAM (0 B vs 106 KB), zero byte swaps, zero opcode range table, and decodes 40k instructions in 0.23 to 0.36 ms at a cost of 5,076 to 5,701 additional bytes at limit 5 vs `recommended_mtf12 + dec_v4-z`.
- **For the absolute fewest total bytes (blob + decoder), keep `recommended_mtf12` + `dec_v4-s` (123,088 B, 0.677 ms)** or `dec_v4-z` (122,444 B, 0.843 ms, borderline on 0.8 ms).
- **For the interpreter,** `stack-s` (889 B, 0.158 ms) remains the simplest choice; `regs_v2-s` (1,049 B, 0.133 ms) is faster if the decoder emits register bytecode directly.

## Repeat measurement on 2026-12-31

After rebuilding from source with the original F18 inputs, all 11 decoders
and 9 interpreters passed in all five processes. Adding the separate medians
for decoding and stack execution gave 0.758 ms for `dec_qdf2-z`, 0.633 ms
for `dec_qdf2_fast-z` and 0.914 ms for `dec_v4-s`. Only the two QDF2
variants in this comparison met 0.8 ms in both runs. These sums exclude
first-call compilation and the cost of generating executable bytecode.
The original F18 benchmark now keeps each program in a separate instance.

## Still unknown

- **`dec_qdf2-z` is 1,857 B, 321 B above the 1.5 KB nominal target.** Further shrinking likely requires either dropping rare Wasm opcodes from the prototype subset or writing the tiny `br_code` loop in hand-tuned wat/wasm.
- **Decoding directly into executable stack or register bytecode** (and full i64/f32/f64/block/trap/exception semantics) is not yet measured; all decoders here emit 8-byte `(op, digest)` records to match F18 apples-to-apples.
- **First-call lazy compilation** of the decoder itself and hostile/malformed blob bounds checking remain untested.
- **Actual cold instruction counts for `Main.java`** are still unmeasured; if `Main.java` decodes fewer than 40k instructions lazily, `dec_qdf2` will be even further under budget.
