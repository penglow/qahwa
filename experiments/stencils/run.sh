#!/bin/sh
set -eu
cd "$(dirname "$0")"
mkdir -p target/tmp
export TMPDIR="$PWD/target/tmp"
rustc --edition=2024 -O -D warnings prepare.rs -o target/prepare
target/prepare > target/stencil.bin
rustc --edition=2024 -O -D warnings -C panic=abort -C strip=symbols emit.rs -o target/emit
rustc --edition=2024 -O -D warnings -C panic=abort -C strip=symbols \
    --target wasm32-unknown-unknown --crate-type cdylib emit.rs -o target/emitter.wasm
../../tools/bench mise x node@22 -- node --liftoff-only check.mjs
