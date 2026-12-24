#!/bin/sh
# Repeats the comparisons using existing artifacts.
set -eu
here="$(cd "$(dirname "$0")" && pwd)"
repo="$(cd "$here/../.." && pwd)"
PRIOR="${PRIOR:-/tmp/qahwa-prior}"
RAVAC_COMMIT=359f4c5df2c315a74154a5dec79d031f7235c6de
VIRGIL_COMMIT=270a8c0db2865f7644809dabc1ea660097a640f5
ravac="$PRIOR/ravac-target/release/ravac"
v="$PRIOR/virgil"
demo="$PRIOR/xccdemo"

require_file() {
  if [ ! -f "$1" ]; then
    printf 'Missing local artifact: %s\n' "$1" >&2
    exit 1
  fi
}

require_commit() {
  if [ "$(git -C "$1" rev-parse HEAD)" != "$2" ]; then
    printf 'Expected %s at %s\n' "$1" "$2" >&2
    exit 1
  fi
}

require_file "$ravac"
require_file "$v/bin/Aeneas.jar"
require_file "$demo/usr/bin/cc"
require_file "$demo/usr/lib/wlibc.a"
require_file "$demo/usr/lib/wcrt0.a"
require_commit "$PRIOR/ravac" "$RAVAC_COMMIT"
require_commit "$v" "$VIRGIL_COMMIT"

node22="$(mise where node@22)/bin/node"
JAVA_HOME="${JAVA_HOME:-$(mise where java@temurin-25)}"
PATH="$JAVA_HOME/bin:$PATH"
export JAVA_HOME PATH
out="$(mktemp -d "$repo/.tools/prior-art.XXXXXX")"
trap 'rm -rf "$out"' EXIT
export TMPDIR="$out"

"$node22" --version
"$JAVA_HOME/bin/java" -XX:-UsePerfData -version
shasum -a 256 "$ravac" "$demo/usr/bin/cc" "$demo/usr/lib/wlibc.a" "$demo/usr/lib/wcrt0.a"

echo "== xcc's C compiler as WebAssembly, --liftoff-only"
for trial in 1 2 3 4 5; do
  "$node22" --no-warnings --liftoff-only "$here/wcc.mjs" "$demo"
done
echo "== the same, default V8 settings"
"$node22" --no-warnings "$here/wcc.mjs" "$demo"

check_java() {
  classes="$1"
  [ "$("$JAVA_HOME/bin/java" -XX:-UsePerfData -cp "$classes" Hello)" = Hello ]
  [ "$("$JAVA_HOME/bin/java" -XX:-UsePerfData -cp "$classes" Words)" = '[a, b, c]
9
[false, true]' ]
}

echo "== ravac (native, Java to class files): $(wc -c < "$ravac") bytes"
mkdir "$out/ravac" "$out/javac"
for program in Hello Words; do
  printf '%s: ' "$program"
  "$node22" "$here/repeat.mjs" 20 "$ravac" -d "$out/ravac" "$here/programs/$program.java"
done
check_java "$out/ravac"

echo "== javac, a new process each time"
for program in Hello Words; do
  printf '%s: ' "$program"
  "$node22" "$here/repeat.mjs" 7 "$JAVA_HOME/bin/javac" -J-XX:-UsePerfData -d "$out/javac" "$here/programs/$program.java"
done
check_java "$out/javac"

echo "== Virgil, size of hello world as WasmGC and as linear memory"
for target in wasm-gc-wasi1 wasm-wasi1; do
  JAVA_TOOL_OPTIONS=-XX:-UsePerfData V3C="$v/bin/v3c" bash "$v/bin/dev/v3c-$target" -output="$out" "$v/apps/HelloWorld/HelloWorld.v3"
  echo "$target: $(wc -c < "$out/HelloWorld.wasm") bytes"
  rm "$out/HelloWorld.wasm"
done
