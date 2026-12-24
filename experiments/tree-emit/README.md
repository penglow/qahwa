# Emitting from trees

Question and results: [`docs/research/e10-emitting-from-trees.md`](../../docs/research/e10-emitting-from-trees.md).

Repeat, from the repository root:

```sh
experiments/tree-emit/run.sh
```

It builds, checks that both stored forms give the reference bytes for all 82 methods, then times them through `tools/bench`. Generated files go to `out/` and `target/`, both ignored by git. Versions: Node 22, Rust and Temurin 25 through mise, `wasm-tools` in `.tools/`.

| File | What it is |
|---|---|
| `tool/Prep.java` | copy of `../library-size/tool/Measure.java` with a corrected tree encoder; also writes the tables for Rust |
| `src/emit.rs` | the tree emitter and the copying path; no `unsafe` |
| `src/lib.rs` | WebAssembly exports; features `tree`, `copy` and `none` build one form, or neither, to compare sizes |
| `src/main.rs` | native check and timing |
| `measure.mjs` | starts a fresh process for each sample and prints the table |

The method sources come from `../library-size/lib`.
