#!/bin/sh
# Repeats the whole experiment. Everything generated goes to /tmp/qahwa-libsize.
set -e
cd "$(dirname "$0")"
O=/tmp/qahwa-libsize; mkdir -p $O
J="mise x java@temurin-25 --"
$J javac -Xlint:none -d $O lib/*.java tool/*.java
$J java -cp $O lib.Check
$J java -cp $O Count
for v in "" trust; do
  $J java -cp $O Measure lib $O/lib$v.wasm $v
  ../../.tools/bin/wasm-tools validate --features all $O/lib$v.wasm && echo "valid: lib$v.wasm"
done
