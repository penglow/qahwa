#!/bin/sh
# Static signature table: read in place versus decoded at startup, in wasm32 under Liftoff.
set -eu
cd "$(dirname "$0")/../../.."
mkdir -p .tools
data=$(mktemp -d "$PWD/.tools/tables.XXXXXXXX")
trap 'rm -rf "$data"' EXIT
mise x java@temurin-25 -- python3 -B experiments/library/api/count.py --pack "$data" >/dev/null
python3 -B experiments/library/tables/gen.py "$data"
mise x rust -- rustc --version
for mode in fixed lazy scan eager; do
  DATA="$data" mise x rust -- rustc --edition=2024 --target wasm32-unknown-unknown --crate-type cdylib \
    -C opt-level=s -C lto -C panic=abort -C strip=symbols -C link-arg=-zstack-size=16384 \
    --check-cfg 'cfg(mode, values("fixed", "lazy", "scan", "eager"))' \
    --cfg "mode=\"$mode\"" experiments/library/tables/table.rs -o "$data/$mode.wasm"
done
tools/bench mise x node@22 -- node --liftoff-only experiments/library/tables/bench.mjs "$data"
