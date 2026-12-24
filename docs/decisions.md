# Decisions

One entry per decision, newest last. An entry is never rewritten; a later entry replaces it and says so.

## 1. Test tools are installed inside the repository (2026-12-23)

- **Choice:** `tools/setup` puts `wasm-tools` and Binaryen into `.tools/`, which git ignores.
- **Alternatives:** install them for the whole machine.
- **Reason:** nothing outside the repository should change. These tools only test the output; the compiler does not use them.

## 2. Timed measurements take turns (2026-12-23)

- **Choice:** every timing command runs through `tools/bench`, which holds a lock.
- **Alternatives:** measure whenever convenient and repeat the noisy ones.
- **Reason:** agents work in parallel on one machine and would otherwise time each other. Builds by other agents can still add noise, so notes report the minimum as well as the median.
