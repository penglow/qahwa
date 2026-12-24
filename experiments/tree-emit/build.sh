#!/bin/sh
set -eu
cd "$(dirname "$0")"; mkdir -p out/classes
J="mise x java@temurin-25 --"
$J javac -Xlint:none -d out/classes tool/Prep.java
$J java -cp out/classes Prep ../library-size/lib out/lib.wasm
../../.tools/bin/wasm-tools validate --features all out/lib.wasm
W="--release --quiet --target wasm32-unknown-unknown --lib"
mise x rust -- cargo build --release --quiet --bin tree-emit
for f in none tree copy; do mise x rust -- cargo build $W --features $f; cp target/wasm32-unknown-unknown/release/tree_emit.wasm out/$f.wasm; done
target/release/tree-emit check out/lib.wasm.code
for f in none tree copy; do ../../.tools/bin/wasm-tools objdump out/$f.wasm | grep -E 'code|data '; done
ls -l out/none.wasm out/tree.wasm out/copy.wasm | awk '{print $5, $NF}'
