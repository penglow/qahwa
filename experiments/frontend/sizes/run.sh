#!/bin/sh
# Wasm size of the parser (one token/tree variant) under different build settings. Bytes.
set -eu
cd "$(dirname "$0")/.."
opt=../../.tools/binaryen/bin/wasm-opt
size() { wc -c < "$1" | tr -d ' '; }
printf '%-14s %8s %8s %8s %8s\n' build plain opt-O3 opt-Oz gzip
row() { # name, extra cargo args, then VAR=value settings
  name=$1 args=$2
  shift 2
  dir="$PWD/target/sizes/$name"
  wasm="$dir/wasm32-unknown-unknown/release/qfront.wasm"
  if ! env CARGO_TARGET_DIR="$dir" "$@" cargo build -q --offline --locked --release --lib \
    --target wasm32-unknown-unknown --no-default-features $args > "$dir.log" 2>&1; then
    printf '%-14s build failed: %s\n' "$name" "$(grep -m1 '^error' "$dir.log")"
    return
  fi
  "$opt" -O3 --all-features "$wasm" -o "$dir/o3.wasm"
  "$opt" -Oz --all-features "$wasm" -o "$dir/oz.wasm"
  printf '%-14s %8s %8s %8s %8s\n' "$name" "$(size "$wasm")" "$(size "$dir/o3.wasm")" \
    "$(size "$dir/oz.wasm")" "$(gzip -9c "$wasm" | wc -c | tr -d ' ')"
}
mkdir -p target/sizes
P=CARGO_PROFILE_RELEASE
row opt3 ""
row opts "" ${P}_OPT_LEVEL=s
row optz "" ${P}_OPT_LEVEL=z
row no-lto "" ${P}_LTO=off
row no-lto-cgu16 "" ${P}_LTO=off ${P}_CODEGEN_UNITS=16
row unwind "" ${P}_PANIC=unwind
row not-stripped "" ${P}_STRIP=none
row fmt "--features fmt"
row fmt-optz "--features fmt" ${P}_OPT_LEVEL=z
row std "--features std"
row std-fmt "--features std,fmt"
# Generic copies: more tree builders, or more scanners, instantiating the same parser and lexer.
row trees-3 "--features indexed,boxed"
row scanners-3 "--features simd" RUSTFLAGS="-C target-feature=+simd128"
