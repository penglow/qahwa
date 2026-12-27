#!/bin/sh
# Run from anywhere: experiments/algorithms/run.sh
cd "$(dirname "$0")" || exit 1
java() { mise x java@temurin-25 -- java "$@"; }
java -version 2>&1 | head -1
for p in Examples HashProbe SortProbe CopyProbe TreeProbe HeapProbe Order Order Order; do java $p.java; done
for p in MergeProbe RandomProbe MapOrderProbe TreeRemoveProbe CrowdedProbe; do java $p.java; done
java NumberProbe.java | mise x node@22.24.0 -- node check.mjs
