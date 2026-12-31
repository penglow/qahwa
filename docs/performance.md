# Java to WebAssembly performance

## Compilation

Both compilers ran as WebAssembly inside Node.js 22.24.0 on an Apple M6 running macOS. Each received the same Java source in memory and returned a WebAssembly module. TeaVM used its playground's `javac` front end and synchronous WebAssembly backend. Qahwa compiled the source directly.

| Program | Qahwa | TeaVM | Speedup | Time saved |
| --- | ---: | ---: | ---: | ---: |
| [Binary search](../tests/student/BinarySearch.java) | 1.70 ms | 50.89 ms | 30.0× | 96.7% |
| [Grid search](../tests/student/BfsGrid.java) | 2.14 ms | 54.51 ms | 25.5× | 96.1% |
| [Matrix multiplication](../tests/student/MatrixMultiply.java) | 3.88 ms | 239.05 ms | 61.5× | 98.4% |
| [Streams](../tests/student/StreamBasics.java) | 7.38 ms | 114.38 ms | 15.5× | 93.5% |
| [Word count](../tests/student/WordCount.java) | 8.12 ms | 149.50 ms | 18.4× | 94.6% |

The [benchmark](../tools/speed/compare.mjs) loads each compiler once, cycles through all five programs and alternates compiler order each round. It discards five warm-up rounds and reports the median of the next 15 for each program. Speedup divides TeaVM time by Qahwa time. Time saved is the percentage reduction relative to TeaVM. Both use unrounded times. Every output passed `WebAssembly.validate` outside the timer. These numbers exclude startup, disk reads and program execution. They describe small programs on one machine. Generated code speed and large projects need separate measurements.

### Reproduce the comparison

[Build Qahwa](build.md#webassembly-compiler), then run these commands from the repository root with Node.js 22.24.0. The TeaVM files come from [playground build 4](https://teavm.org/playground/4/).

```sh
mkdir -p target/teavm
for file in compiler.wasm compiler.wasm-runtime.js compile-classlib-teavm.bin runtime-classlib-teavm.bin; do
  curl -fsSL "https://teavm.org/playground/4/$file" -o "target/teavm/$file"
done
mv target/teavm/compiler.wasm-runtime.js target/teavm/compiler.wasm-runtime.mjs
node tools/speed/compare.mjs target/teavm
```

The compiler binaries used here had these SHA-256 hashes.

```text
b38442811d458a9f117070067f9749bb9f1d5bf240c47b4435a40d248d7799a8  qahwa.wasm
f266a67498ca3ac190be2c447e509ca132494feac5061c4c7e8ddc8fc12c6cbd  compiler.wasm
```

## Compiler size

The files loaded for the [compilation benchmark](#compilation) total **662,223 bytes for Qahwa** and **7,528,148 bytes for TeaVM**. Qahwa’s compiler bundle is **91.2% smaller** by uncompressed size.

| Component | Qahwa (bytes) | TeaVM (bytes) |
| --- | ---: | ---: |
| WebAssembly compiler | 635,223 | 4,858,640 |
| JavaScript loader | 27,000 | 17,549 |
| Compile-time class library | Built in | 211,542 |
| Runtime class library | Built in | 2,440,417 |
| **Total** | **662,223** | **7,528,148** |

Qahwa’s WebAssembly module includes its Java library. The totals exclude the runner and generated programs. After [setting up the comparison](#reproduce-the-comparison), check the file sizes with `wc -c compiler/target/qahwa.wasm host/compiler.mjs target/teavm/{compiler.wasm,compiler.wasm-runtime.mjs,compile-classlib-teavm.bin,runtime-classlib-teavm.bin}` in Bash or Zsh.

## Application benchmark

A separate local benchmark timed a code grader on 25 Java exercises with 117 test cases. This includes source preparation, compilation, worker startup, execution and output comparison. It excludes HTTP and database access. The grader ran both backends under Node.js 22.24.0 with `--liftoff-only` and the same process limits. Its TeaVM library includes a compatibility fix for iterators.

| Median time per answer | Qahwa | TeaVM |
| --- | ---: | ---: |
| First answer in a fresh runner | 69.5 ms | 1,576.4 ms |
| Subsequent answers | 21.0 ms | 132.1 ms |

Each backend started six fresh runners, alternating backend order between rounds. Each runner graded the same three-case exercise first, then all 25 exercises. All 156 answers per backend passed. The application fixtures are private, so the standalone benchmark above is the reproducible comparison.
