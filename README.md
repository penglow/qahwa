![Qahwa — Java to WebAssembly](docs/assets/qahwa.png)

Qahwa is a Java compiler written in Rust. It compiles source directly to WebAssembly, so you can run Java in a browser or Node.js without a JDK.

[Examples](examples/) · [Embedding guide](docs/embedding.md) · [Java library](docs/api.md) · [Build and test](docs/build.md)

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
