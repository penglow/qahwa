#!/bin/sh
# How deep can the recursive parser go before the engine's stack ends? Builds a copy with MAX_DEPTH raised.
set -eu
cd "$(dirname "$0")"
rm -rf target/depth && mkdir -p target/depth
cp -R Cargo.toml Cargo.lock src target/depth/
sed -i '' 's/^pub const MAX_DEPTH: u32 = 256;/pub const MAX_DEPTH: u32 = 10_000_000;/' target/depth/src/parse.rs
(cd target/depth && cargo build -q --offline --locked --release --lib --bin qfront-bench --no-default-features &&
  cargo build -q --offline --locked --release --lib --target wasm32-unknown-unknown --no-default-features) 2>/dev/null
for flags in "--liftoff-only" "--liftoff-only --stack-size=7800" ""; do
  mise x node@22.24.0 -- node $flags depth.mjs
done
