#!/bin/sh
set -eu
cd "$(dirname "$0")"

mkdir -p target/tmp
export TMPDIR="$PWD/target/tmp"

# Settings go in a subshell: under /bin/sh, VAR=x before a function call stays set afterwards.
native() {
  build=$1
  shift
  CARGO_TARGET_DIR="$PWD/target/$build" cargo build --offline --locked --release --bin qfront-bench "$@"
}

wasm() {
  build=$1
  shift
  CARGO_TARGET_DIR="$PWD/target/$build" cargo build --offline --locked --release --lib --target wasm32-unknown-unknown "$@"
  ../../.tools/bin/wasm-tools validate "target/$build/wasm32-unknown-unknown/release/qfront.wasm"
}

native native-full
(export RUSTFLAGS="-C target-feature=+simd128"; wasm wasm-full)
if [ "${1:-}" = "--verify" ]; then
  mise x node@22.24.0 -- node --liftoff-only bench.mjs --verify
  exit
fi

native native-post --no-default-features
(export CARGO_PROFILE_RELEASE_OPT_LEVEL=z; native native-post-z --no-default-features)
(export RUSTFLAGS="-C target-feature=+simd128"; wasm wasm-dlmalloc --features dlmalloc)
wasm wasm-post --no-default-features
(export CARGO_PROFILE_RELEASE_OPT_LEVEL=z; wasm wasm-post-z --no-default-features)
../../.tools/binaryen/bin/wasm-opt -Oz --all-features \
  target/wasm-post-z/wasm32-unknown-unknown/release/qfront.wasm -o target/wasm-post-opt.wasm
../../.tools/bin/wasm-tools validate target/wasm-post-opt.wasm

mise x node@22.24.0 -- node --liftoff-only bench.mjs > target/results.pending.json
mv target/results.pending.json target/results.json
printf '%s\n' "Report: experiments/frontend/target/results.json"
