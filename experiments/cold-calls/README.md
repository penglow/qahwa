# Calls in cold code

Repeat:

    tools/bench mise x node@22 -- node experiments/cold-calls/run.mjs

Versions: Node 22.24.0 (V8 12.4) `--liftoff-only`, `.tools/bin/wasm-tools` (note searched with 1.264.0), Apple M6, macOS arm64.

`run.mjs` generates the modules in `/tmp/qahwa-cold-calls/`, checks that designs with the same size and target count give the same checksum, and prints the table in `docs/research/b6-calls-in-cold-code.md`. `SAMPLES=n` sets the number of fresh processes per case (default 9, stops starting new rounds after 25 s). `run.mjs gen` only generates.

One module by hand, for example without lazy compilation:

    tools/bench mise x node@22 -- node --liftoff-only --no-wasm-lazy-compilation experiments/cold-calls/run.mjs child /tmp/qahwa-cold-calls/2000-4-cmp.wasm
