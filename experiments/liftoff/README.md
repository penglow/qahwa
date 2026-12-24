# Liftoff experiments

Run these commands from the repository root with the listed Node releases installed in `mise` and `.tools/bin/wasm-tools` available. The measurements used wasm-tools 1.264.0 on an Apple M6 running macOS 27.2.1 (26B7131), arm64. Generated WAT and Wasm live in the ignored `experiments/liftoff/target/` directory.

| Node | V8 |
| --- | --- |
| 22.24.0 | 12.4.254.21-node.57 |
| 24.23.0 | 13.6.233.17-node.66 |
| 26.14.0 | 14.6.202.34-node.58 |

## Unreachable library bodies

```sh
tools/bench mise x node@22.24.0 -- node experiments/liftoff/unused.mjs
```

The script validates all four binaries, then starts a fresh Node process per compilation mode. It times 31 interleaved samples per binary after eight warmup samples, with the native module cache disabled. Each sample creates a new module from bytes already in memory, instantiates it, retrieves its one export and calls it twice. The script checks both results against the input and checks Liftoff on a separate call. The endpoint is the first returned result. Each column reports the median and minimum of its own samples.

The following untimed command uses V8's code printer to check which Wasm function indexes are emitted during each phase for the 1,000-body GC variant:

```sh
mise x node@22.24.0 -- node experiments/liftoff/unused.mjs --verify-code
```

See [F3](../../docs/research/f3-liftoff.md) for results and limits. `startup.mjs` and `micro.mjs` are earlier exploratory drafts.

## Custom descriptors

Repeat the support check without the proposal flag on all three installed engines:

```sh
for version in 22.24.0 24.23.0 26.14.0; do mise x node@"$version" -- node --liftoff-only --allow-natives-syntax experiments/liftoff/descriptors.mjs || break; done
```

Repeat with the flag on the two engine versions that recognize it:

```sh
for version in 24.23.0 26.14.0; do mise x node@"$version" -- node --liftoff-only --allow-natives-syntax --experimental-wasm-custom-descriptors experiments/liftoff/descriptors.mjs || break; done
```

Time the standard layout and the current descriptor layout under the same engine and flags:

```sh
tools/bench mise x node@26.14.0 -- node --liftoff-only --allow-natives-syntax --experimental-wasm-custom-descriptors experiments/liftoff/descriptors.mjs --time
```

The layouts share the same code template, two fixed method targets, and an array of 8,192 receivers. The timed phases fill the array with newly allocated objects and make 32 passes over it for 262,144 calls. Samples alternate layout order and use a new seed. The script checks the result of every dispatch sample against a JS checksum, checks both exports are in Liftoff, and reports the median and minimum of 21 samples per layout after five warmup samples. It validates the standard and current binaries with wasm-tools. The historical fixture intentionally uses the allocation encoding from Node 24, which is checked with that engine's validator and by executing both exports.

See [F7](../../docs/research/f7-new-wasm-features.md) for compatibility and the limits of the timing comparison.
