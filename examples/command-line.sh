#!/bin/sh
# Compiles a Java program with the native compiler and runs it with Node.
cd "$(dirname "$0")/.."
out=$(mktemp -d)
trap 'rm -rf "$out"' EXIT
compiler/target/release/qahwac compile examples/Greeting.java "$out/greeting.wasm" || exit
printf 'Ada\nLin\n' | node host/run.mjs "$out/greeting.wasm" Welcome
