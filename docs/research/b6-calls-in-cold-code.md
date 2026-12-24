# B6. Calls in cold code

Searched: 23 December 2026. Versions: Node 22.24.0 (V8 12.4) `--liftoff-only`, wasm-tools 1.264.0, Apple M6 (macOS arm64). The machine was busy.

## Question

[B2](b2-interface-calls-and-type-tests.md) measured one call site in a warm loop. With many sites that each run a few times, does its ranking hold, how many comparisons are worth their code size, and should the rule (1 direct, 2 to 4 comparisons, more table) change?

## Short answer

- **Cold, the ranking changes:** from 2 targets up the shared table is cheapest, because it is smaller. Comparisons win once a site has run about 35 times (2 targets) or 260 times (4 targets).
- **The difference when cold is tiny:** about 0.2 µs per site at most for 2 targets and 0.7 µs for 4.
- **Keep the rule.** Do not raise the limit above 4. It is defensible at 4 for hot code and costs little in cold code.
- Method tables with `call_ref` are not worth having: within about 10% of the shared table either way when warm, and far behind comparisons.

## Evidence

[measured] Generated modules: 50, 500 or 2,000 call sites, each in its own function; 8, 20 or 48 classes; 10 methods per class; *k* different implementations per method, each owning one range of class numbers. The receiver changes from pass to pass. One fresh process per sample, 9 samples; each process reports the total after 1, 10 and 1,000 passes over all sites. Checksums agree across designs for each size and *k*. Times are ms, median (minimum). Repeat: `tools/bench mise x node@22 -- node experiments/cold-calls/run.mjs`.

"Total" includes load, not process start or file read.

| 2,000 sites | bytes | load | first pass | total, 1 pass | 10 passes | 1,000 passes |
|---|---:|---:|---:|---:|---:|---:|
| direct | 115,065 | 0.35 (0.33) | 3.45 (3.39) | 3.80 (3.75) | 3.94 (3.90) | 14.33 (13.80) |
| comparisons, k=2 | 153,263 | 0.35 (0.33) | 4.07 (4.02) | 4.43 (4.37) | 4.58 (4.53) | 17.16 (16.93) |
| table, k=2 | 137,334 | 0.37 (0.34) | 3.78 (3.64) | 4.14 (4.00) | 4.37 (4.23) | 25.18 (24.64) |
| `call_ref`, k=2 | 136,370 | 0.42 (0.40) | 3.85 (3.77) | 4.26 (4.18) | 4.48 (4.40) | 25.95 (25.46) |
| comparisons, k=4 | 229,659 | 0.37 (0.34) | 5.11 (5.00) | 5.46 (5.37) | 5.67 (5.59) | 22.32 (21.15) |
| table, k=4 | 137,710 | 0.37 (0.34) | 3.76 (3.70) | 4.13 (4.05) | 4.38 (4.29) | 26.11 (25.95) |
| `call_ref`, k=4 | 136,766 | 0.43 (0.40) | 3.84 (3.79) | 4.27 (4.21) | 4.51 (4.45) | 28.41 (27.90) |
| comparisons, k=8 | 384,454 | 0.45 (0.44) | 7.06 (6.98) | 7.50 (7.44) | 7.80 (7.73) | 31.03 (30.56) |
| table, k=8 | 138,465 | 0.37 (0.35) | 3.82 (3.75) | 4.19 (4.12) | 4.45 (4.38) | 29.13 (28.09) |

| Total, ms | 50 sites, 1 pass | 50, 1,000 passes | 500 sites, 1 pass | 500, 1,000 passes |
|---|---:|---:|---:|---:|
| direct | 0.28 (0.26) | 0.46 (0.44) | 1.11 (1.04) | 3.23 (2.94) |
| comparisons / table, k=2 | 0.31 / 0.29 | 0.50 / 0.79 | 1.26 / 1.17 | 3.58 / 6.80 |
| comparisons / table, k=4 | 0.36 / 0.33 | 0.57 / 0.83 | 1.49 / 1.18 | 4.67 / 7.14 |
| comparisons / table, k=8 | 0.42 / 0.32 | 0.68 / 0.86 | 2.00 / 1.17 | 6.40 / 7.54 |

- [measured] **Code size.** Per site, each extra target adds about 19 bytes to a chain of comparisons. A table site is about 11 bytes larger than a direct call (table entries included), for any *k*.
- [measured] **The first pass is mostly compiling.** `--wasm-lazy-compilation` is on by default in this Node, so a function is compiled when first called: about 1.7 µs per site for direct calls here, and more for bigger bodies. A second or later pass is far cheaper.
- [measured] With `--no-wasm-lazy-compilation` (5 samples), load plus one pass for 2,000 sites was about 4.3 against 3.8 ms lazy (direct), 4.4 against 5.5 (comparisons, k=4) and 3.0 against 4.2 (table, k=4). The command is in the experiment's README. Here every function runs, which favours eager compilation. Unused code would not.
- [measured] Break-even, from the 2,000-site totals: comparisons gain about 4 ns per call over the table at k=2 and 2.5 ns at k=4 when warm. At k=8 they had not paid off after 1,000 passes at 2,000 sites, but had at 500.
- [measured] The warm table penalty here is larger than in B2 (about 4 to 6 ns against under 1 ns). [guessed] Many sites and several methods are harder on branch prediction or caches than one loop. The cause was not tested.

## Where the frontier is

No search was done for this note. It adds measurements to B2 and claims nothing new about the literature.

## Who chose differently

See B2: other compilers to WasmGC use `call_ref`, which only pays with an optimizing compiler.

## What it means for Qahwa

1. **Keep the design's rule:** one target direct, 2 to 4 comparisons, more the shared table. A program with 100 four-way sites that each run once loses about 0.07 ms; the same sites in a hot loop gain 2.5 ns per call.
2. **Count comparisons, not only methods.** This test gave each target one range of class numbers, so 4 targets took 3 comparisons. If targets are scattered over class numbers, a chain grows. [guessed] Use comparisons only when at most 3 are needed, else the table.
3. **Do not use comparisons above 4 targets.** At 8 the code is 2.8 times the size of the table form and slower until a site is very hot.
4. **No method tables.**
5. **Look at lazy compilation separately.** It decides where compile time is paid, and Qahwa or Leet70 can choose the flag. Measure on real outputs, where much code never runs.

## Still unknown

- k=3, and chains that test single class numbers instead of ranges.
- Targets that must cast their receiver on entry (table only; B2 measured 0.26 ns warm). Every method here took the common object type, which slightly favours the table and `call_ref`.
- Bigger callees and arguments, Node 26, other processors.
- How many sites and targets real student programs have, and how often a site runs.
- Why the warm table call costs more here than in B2.
