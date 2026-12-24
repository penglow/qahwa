# Precompiled Wasm method bodies

Run from the repository root with Rust, its `wasm32-unknown-unknown` target,
and Node 22 available through mise.

```sh
sh experiments/stencils/run.sh
```

The script precomputes a relocatable library body, builds the Rust emitter for
both targets, then validates and times both emission paths under
`tools/bench`. Node 22 with `--liftoff-only` runs the Wasm emitter and checks
all emitted modules against a JavaScript reference. The output table reports
median and minimum nanoseconds per complete module over 13 measured batches.
Build artifacts go in the ignored `target/` directory.

See the [research note](../../docs/research/e3-precompiled-library.md) for
the fixture, measured results and limits.
