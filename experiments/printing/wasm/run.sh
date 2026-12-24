#!/bin/sh
# Size and Liftoff speed of the printing routine as WebAssembly.
cd "$(dirname "$0")" || exit 1
w=$(mktemp -d /tmp/qahwa-printing-wasm.XXXXXX)/num.wasm
mise x rust -- rustc --edition 2021 --crate-type cdylib --target wasm32-unknown-unknown -C opt-level=s -C lto -C strip=symbols -C link-arg=-zstack-size=4096 -o "$w" num.rs || exit 1
wc -c < "$w"
../../../tools/bench mise x node@22 -- timeout 20 node --liftoff-only run.mjs "$w"
