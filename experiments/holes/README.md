# Holes in stored code

From the repository root (needs `mise` and `.tools/bin/wasm-tools`; takes about a second):

```sh
tools/bench mise x node@22 -- node --liftoff-only experiments/holes/run.mjs time
```

Leave out `time` (and `tools/bench`) to run only the checks.

- `link.mjs`: the throwaway linker. `store` turns a body into fixed bytes and hole records; `link` decodes the records and builds a module, with a position map.
- `run.mjs`: the stored bodies (`indexOf`, `get`, two callers, six `equals`), the programs, checks, sizes and timing.

The run builds 36 modules: 0, 1, 2, 3, 4 or 6 targets; calls, inlining, and inlining with reused locals; small indices, and indices above 128 (200 unused types and functions in front). `wasm-tools validate` checks each one. Seven more modules show that relying on cleared locals breaks, and two must be rejected.

Class *k*'s `equals` means `other.v == this.v + k`. That is not Java's rule; it makes a call to the wrong target give a wrong answer.

Versions: Node 22.24.0 (V8 12.4.254.21), wasm-tools 1.264.0, Apple M6, macOS arm64. Results: [E8](../../docs/research/e8-holes-in-stored-code.md).
