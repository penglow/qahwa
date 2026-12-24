# Front end experiment

A throwaway Java lexer and parser in Rust, built natively and for `wasm32-unknown-unknown`, to compare designs. It is not the compiler. It has no type checker and no code generator.

Repeat (from the repository root; builds, checks and writes `experiments/frontend/target/results.json`):

```
tools/bench sh experiments/frontend/repeat.sh
```

Other measurements, after the command above:

| Command (from the repository root) | What it shows |
|---|---|
| `sh experiments/frontend/sizes/run.sh` | Wasm size under each build setting (`sizes/results.txt`) |
| `tools/bench mise x node@22.24.0 -- node --liftoff-only experiments/frontend/sizes/speed.mjs` | Speed of the size builds |
| `tools/bench sh experiments/frontend/cold.sh` | First run in a fresh process |
| `sh experiments/frontend/depth.sh` | Deepest nesting before the stack ends |
| `QF_TIERED=1 mise x node@22.24.0 -- node experiments/frontend/bench.mjs` (under `tools/bench`) | Same as the main run without `--liftoff-only` |

`target/results-tiered.json` and `target/cold.txt` hold the last runs of those. `summary.mjs <report>` prints a report as a short table.

Versions: Rust 1.100.1 with the `wasm32-unknown-unknown` target, Node 22.24.0 (V8 12.4.254.21-node.57), Binaryen `wasm-opt` 134 and `wasm-tools` from `.tools/`. No crate dependencies.

Findings: `docs/research/e1-fast-front-end.md` and `e6-small-fast-rust.md`.
