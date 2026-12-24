#!/bin/sh
# Build, check that the trees give the reference bytes, then time (about 10 s inside the lock).
set -eu
cd "$(dirname "$0")"; ./build.sh
../../tools/bench mise x node@22 -- node measure.mjs | tee out/results.md
