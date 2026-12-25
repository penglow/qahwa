# Library evidence

From the repository root, with Python 3, `mise` with JDK 25 and Node 22, and `.tools/bin/wasm-tools` installed by `tools/setup`:

```sh
sh experiments/library/repeat.sh
```

The repeat checks declared JDK member counts by two routes, runs the Java behavior and reachability fixtures, assembles and validates three versions of a tiny Wasm program, and measures a member-count table under `tools/bench` with `--liftoff-only`. The Wasm sizes are stripped, uncompressed byte counts. Timing starts from an already compiled Wasm module. All temporary files go under `.tools/`.

Three more experiments, each with its own one-line command:

```sh
sh experiments/library/tables/run.sh   # signature table read in place vs decoded at startup (wasm32, Liftoff)
sh experiments/library/math/run.sh     # host Math vs Java Math and StrictMath, bit for bit
mise x node@22 -- node --liftoff-only experiments/library/exit-catch.mjs  # catch_all vs a host exception
sh experiments/library/lists/run.sh    # what lists, inner classes and wrong generics do in the JDK
```

The first also needs Rust 1.100.1 with the `wasm32-unknown-unknown` target.
Versions used: Temurin 25.0.5.1+2, Node 22.24.0, wasm-tools 1.264.0.

The [delivery](../../docs/research/d1-library-delivery.md), [reachability](../../docs/research/d2-reachability.md), [built-ins](../../docs/research/d3-built-in-operations.md), and [snapshot](../../docs/research/e2-snapshots.md) notes describe the results and the limits of the fixtures. The Rust files are an earlier incomplete trial. The repeat uses the small fixtures in this directory.
