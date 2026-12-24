#!/bin/sh
set -eu
cd "$(dirname "$0")/../.."
mkdir -p .tools
scratch=$(mktemp -d "$PWD/.tools/library.XXXXXXXX")
trap 'rm -rf "$scratch"' EXIT
export TMPDIR="$scratch"
export JAVA_TOOL_OPTIONS="${JAVA_TOOL_OPTIONS:+$JAVA_TOOL_OPTIONS }-Djava.io.tmpdir=$scratch"

mise x java -- java -version
.tools/bin/wasm-tools --version
mise x java -- python3 -B experiments/library/api/count.py --counts "$scratch/counts.json"
python3 -B experiments/library/reachability.py
mise x java -- java experiments/library/Reachability.java
mise x java -- java experiments/library/Builtins.java
tools/bench mise x node@22 -- node --liftoff-only experiments/library/measure.mjs "$scratch/counts.json"
