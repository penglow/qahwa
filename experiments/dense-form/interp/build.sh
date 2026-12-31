#!/bin/sh
# Build each interpreter variant at opt-level z and s, raw and wasm-opt -Oz.
set -e
root="$(cd "$(dirname "$0")/../../.." && pwd)"
cd "$root"
mkdir -p target/dense-form/wasm
for opt in z s; do
  for variant in stack pairs regs dispatch_loop dispatch_tail stack_v2 regs_v2 dec_v4 dec_qdf1 dec_qdf1_tiny dec_qdf1_micro dec_qdf2 dec_qdf2_fast; do
    extra=""
    [ "$variant" = dispatch_tail ] && extra="-C target-feature=+tail-call"
    dir="target/dense-form/interp-build-$variant-$opt"
    CARGO_TARGET_DIR="$root/$dir" CARGO_PROFILE_RELEASE_OPT_LEVEL="$opt" RUSTC_BOOTSTRAP=1 \
      RUSTFLAGS="--sysroot=$root/.tools/rust-wasm $extra" \
      tools/cargo build --quiet --release --target wasm32-unknown-unknown \
      --manifest-path experiments/dense-form/interp/Cargo.toml --no-default-features --features "$variant"
    raw="$dir/wasm32-unknown-unknown/release/dense_interp.wasm"
    cp "$raw" "target/dense-form/wasm/$variant-$opt-raw.wasm"
    flags="--enable-bulk-memory --enable-bulk-memory-opt --enable-gc --enable-multivalue --enable-mutable-globals --enable-nontrapping-float-to-int --enable-reference-types --enable-sign-ext"
    [ "$variant" = dispatch_tail ] && flags="$flags --enable-tail-call"
    .tools/binaryen/bin/wasm-opt $flags --zero-filled-memory --flatten --rereloop -Oz -Oz -ocimfs=0 \
      "target/dense-form/wasm/$variant-$opt-raw.wasm" -o "target/dense-form/wasm/$variant-$opt.wasm" 2>/dev/null || cp "$raw" "target/dense-form/wasm/$variant-$opt.wasm"
  done
  dir="target/dense-form/interp-build-calls-$opt"
  CARGO_TARGET_DIR="$root/$dir" CARGO_PROFILE_RELEASE_OPT_LEVEL="$opt" RUSTC_BOOTSTRAP=1 \
    RUSTFLAGS="--sysroot=$root/.tools/rust-wasm" \
    tools/cargo build --quiet --release --target wasm32-unknown-unknown \
    --manifest-path experiments/dense-form/interp/Cargo.toml --no-default-features --features calls
  cp "$dir/wasm32-unknown-unknown/release/dense_interp.wasm" "target/dense-form/wasm/calls-$opt-raw.wasm"
  flags="--enable-bulk-memory --enable-bulk-memory-opt --enable-gc --enable-multivalue --enable-mutable-globals --enable-nontrapping-float-to-int --enable-reference-types --enable-sign-ext"
  .tools/binaryen/bin/wasm-opt $flags --zero-filled-memory --flatten --rereloop -Oz -Oz -ocimfs=0 \
    "target/dense-form/wasm/calls-$opt-raw.wasm" -o "target/dense-form/wasm/calls-$opt.wasm" 2>/dev/null || cp "target/dense-form/wasm/calls-$opt-raw.wasm" "target/dense-form/wasm/calls-$opt.wasm"
done
# decoder: smallest at opt-level z and faster at opt-level 2 (both rustc and wasm-opt -Oz)
for pair in "z z" "2 2"; do
  set -- $pair; opt=$1; copt=$2
  dir="target/dense-form/interp-build-decoder-$opt"
  CARGO_TARGET_DIR="$root/$dir" CARGO_PROFILE_RELEASE_OPT_LEVEL="$copt" RUSTC_BOOTSTRAP=1 \
    RUSTFLAGS="--sysroot=$root/.tools/rust-wasm" \
    tools/cargo build --quiet --release --target wasm32-unknown-unknown \
    --manifest-path experiments/dense-form/interp/Cargo.toml --no-default-features --features decoder
  cp "$dir/wasm32-unknown-unknown/release/dense_interp.wasm" "target/dense-form/wasm/decoder-$opt-raw.wasm"
  flags="--enable-bulk-memory --enable-bulk-memory-opt --enable-gc --enable-multivalue --enable-mutable-globals --enable-nontrapping-float-to-int --enable-reference-types --enable-sign-ext"
  .tools/binaryen/bin/wasm-opt $flags --zero-filled-memory --flatten --rereloop -Oz -Oz -ocimfs=0 \
    "target/dense-form/wasm/decoder-$opt-raw.wasm" -o "target/dense-form/wasm/decoder-$opt.wasm" 2>/dev/null || cp "target/dense-form/wasm/decoder-$opt-raw.wasm" "target/dense-form/wasm/decoder-$opt.wasm"
done
ls -l target/dense-form/wasm/*.wasm | awk '{print $5, $9}'
