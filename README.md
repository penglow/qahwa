![Qahwa — Java to WebAssembly](docs/assets/qahwa.png)

Qahwa is a Java compiler written in Rust. It compiles source directly to WebAssembly, so you can run Java in a browser or Node.js without a JDK. The WebAssembly compiler includes its Java library and weighs [about 620 KiB](docs/performance.md#compiler-size).

[Examples](examples/) · [Embedding guide](docs/embedding.md) · [Java library](docs/api.md) · [Build and test](docs/build.md)

## Performance

With both compilers warm, Qahwa compiled these five Java programs **15.5–61.5× faster** than TeaVM with its `javac` front end.

[![Median compile time in milliseconds. Qahwa took 1.70–8.12 ms and TeaVM took 50.89–239.05 ms.](docs/assets/compile-time.svg)](docs/performance.md)

In a separate [grading benchmark](docs/performance.md#application-benchmark) across 25 Java exercises, median time per answer with a warm runner fell from **132 ms to 21 ms (6.3× speedup)**, including test execution. [Reproduce the compiler comparison](docs/performance.md#reproduce-the-comparison).

## Quick start

With rustup and Node.js 22 or newer, run these commands from the repository root.

```sh
rustup toolchain install 1.100.1
cargo +1.100.1 build --release --manifest-path compiler/Cargo.toml
compiler/target/release/qahwac compile examples/Greeting.java greeting.wasm
printf 'Ada\n' | node host/run.mjs greeting.wasm
# Hello, Ada!
```

To compile Java inside a web page, [build the WebAssembly compiler](docs/build.md#webassembly-compiler) and try the [browser editor](examples/browser/).

## Java support

Qahwa supports a subset of Java 25, including generics, records, pattern matching, lambdas and streams. Threads, module declarations, file I/O and `java.time` are [unsupported](docs/status.md).

## License

[MIT](LICENSE) · [Third-party notices](THIRD_PARTY_NOTICES.md)

Qahwa does not rely on OpenJDK or other (L)GPL code. It has its own compiler and its own implementation of the Java class library, with some math routines adapted from [fdlibm](https://www.netlib.org/fdlibm/).

If you contribute to the class library, please make sure your code is not based on OpenJDK or other (L)GPL code.
