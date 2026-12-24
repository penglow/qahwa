#!/bin/sh
# Median and minimum of 11 fresh processes, with and without --liftoff-only.
set -eu
cd "$(dirname "$0")"
for flags in --liftoff-only ""; do
  i=0
  while [ $i -lt 11 ]; do
    mise x node@22.24.0 -- node $flags cold.mjs
    i=$((i + 1))
  done | mise x node@22.24.0 -- node -e '
    const rows = require("fs").readFileSync(0, "utf8").trim().split("\n").map(JSON.parse);
    for (const [i, name] of ["compile+instantiate", "first run"].entries()) {
      const v = rows.map(r => r[i]).sort((a, b) => a - b);
      console.log((process.argv[1] || "tiered").padEnd(15), name.padEnd(20), "median", v[v.length >> 1].toFixed(3), "min", v[0].toFixed(3));
    }' -- "$flags"
done
