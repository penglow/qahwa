# Building the Rust compiler small and fast (E6, the Rust half of E7)

Searched: 2026-12-23. Versions: Rust 1.100.1 (stable), wasm-opt 134, Node 22.24.0 `--liftoff-only`, Apple M6.

## Question

E6: which settings make the Rust build fastest and smallest, natively and as WebAssembly? E7 (Rust half): what takes space in small Rust WebAssembly programs, and how do we avoid it?

## Short answer

Use fat LTO, one codegen unit, `panic = "abort"` and stripping, with `opt-level = "s"` as the starting point. The biggest size risk we measured is not a compiler flag: making the parser generic over three tree builders made the module 4.3x larger. `opt-level = "z"` saves 17% of the size but runs slower.

## Evidence

Sizes of the prototype lexer and parser only (one scanner, one tree), in bytes. Repeat after `repeat.sh`: `sh experiments/frontend/sizes/run.sh` (output in `sizes/results.txt`). Base: `opt-level = 3`, `lto = "fat"`, 1 codegen unit, `panic = "abort"`, stripped, `no_std`, bump allocator. All rows are [measured].

| Build | Plain | `wasm-opt -O3` | `wasm-opt -Oz` | gzip of plain |
|---|---|---|---|---|
| opt 3 | 56,711 | 48,479 | 47,987 | 17,603 |
| opt s | 52,048 | 43,335 | 43,206 | 17,234 |
| opt z | 47,154 | 38,362 | 38,324 | 16,189 |
| LTO off | 56,711 | 48,479 | 47,987 | 17,603 |
| LTO off, 16 codegen units | 57,320 | 48,928 | 48,128 | 17,778 |
| `panic = "unwind"` | 56,711 | 48,479 | 47,987 | 17,603 |
| not stripped | 847,904 | 684,463 | 683,967 | 186,528 |
| with one `format!` call | 59,023 | 52,824 | 52,332 | 18,601 |
| `format!`, opt z | 49,475 | 42,652 | 42,610 | 17,170 |
| `std` (bump allocator kept) | 58,424 | 52,368 | 51,876 | 18,194 |
| `std`, `format!` | 61,534 | 54,871 | 54,117 | 19,511 |
| parser generic over 3 tree builders | 243,742 | 221,269 | 215,631 | 59,131 |
| lexer generic over 3 scanners (with `simd128`) | 71,948 | 63,656 | 62,928 | 21,524 |

- [measured] LTO made no difference here because the crate has no dependencies. That will change with the first dependency.
- [measured] `panic = "unwind"` gave the same bytes, so it is not a useful setting on `wasm32-unknown-unknown` with the stock standard library.
- [measured] One message with three formatted values cost 2.3 KB plain and 4.3 KB after `wasm-opt`. Further calls should cost less, since the machinery is shared [guessed].
- [measured] Each extra tree builder costs about 93 KB, because the whole parser is compiled again.
- [measured] A build with all variants was 247,797 bytes with `std` and dlmalloc against 253,534 with the bump allocator, so the bump allocator is not a size win.

Speed, lex plus parse of the 60,708-byte `Methods` input, minimum ms:

| Build | Liftoff, main benchmark | Liftoff, size builds (two orders) | Native |
|---|---|---|---|
| opt 3 | 0.35 | 0.38, 0.36 | 0.16 |
| opt s | not run | 0.32, 0.32 | not run |
| opt z | 0.40 | 0.41, 0.41 | 0.26 |

- [measured] Repeat: `tools/bench sh experiments/frontend/repeat.sh`, then `tools/bench mise x node@22.24.0 -- node --liftoff-only experiments/frontend/sizes/speed.mjs`. The machine was busy; medians varied up to 2x between the two size-build runs, so only minima are shown.
- [measured] `z` was the slowest under Liftoff in every run, by 6% to 17% in these columns, and 58% slower natively. `s` against `3` is too close to call.
- [measured] `wasm-opt` made modules 15% to 19% smaller and did not make Liftoff code faster. Some runs were slower after it.

## Where the frontier is

- [read] The Rust and WebAssembly book says to measure `s` against `z`, use LTO, run `wasm-opt`, strip names, and use `twiggy` to find what takes space ([code size](https://rustwasm.github.io/book/reference/code-size.html)). Match.
- [read, search summary only] Removing the remaining panic strings and formatting needs nightly `-Zbuild-std` with `panic_immediate_abort` ([min-sized-rust](https://github.com/Alsan/min-sized-rust)). Skip unless we need the last few kilobytes.

## Who chose differently

The book's size advice favours `z`. We care about run time on a cold, unoptimized engine as much as size, and `z` was slower there.

## What it means for Qahwa

1. Release profile: `opt-level = "s"`, `lto = "fat"`, `codegen-units = 1`, `panic = "abort"`, `strip = "symbols"`. Re-measure `s` against `3` when the checker exists.
2. Run `wasm-opt -Oz` on the shipped module for size, and check timing under `--liftoff-only` each time.
3. Keep one copy of hot generic code. Choose scanner and tree type once; do not make the parser or checker generic over variants.
4. Diagnostics: build messages with a small hand-written writer for strings and integers. Do not use `{:?}` or `format!` widely. The saving is small (a few KB) but free if done from the start.
5. Linking `std` cost 1.7 KB here, so `no_std` is not worth much pain for size.
6. Track module size in CI. The parser alone is about 38 to 57 KB of the 0.3 MB target (raw), so checker, generator and library must fit in roughly 250 KB.

## Still unknown

- Panic strings, large tables and the largest functions were not broken down. Run `twiggy` or `wasm-tools objdump` on the real compiler.
- `-Zbuild-std`, `panic_immediate_abort`, profile-guided optimization and `-C target-feature` options beyond `simd128` were not tried.
- Whether the 0.3 MB target means raw or compressed bytes.
- Fastest native settings were only compared between `3` and `z`.
