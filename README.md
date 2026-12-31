![Qahwa — Java to WebAssembly](docs/assets/qahwa.png)

Qahwa compiles Java source directly to WebAssembly. The compiler is written in Rust and runs as a native command or inside a WebAssembly engine. You can compile and run Java in a browser tab, a Node.js process, or a code editor without installing a JDK.

[Embedding guide](docs/embedding.md) · [Java library](docs/api.md) · [Compatibility](docs/status.md) · [Examples](examples/)

## Run your first program

From the repository root, build the native compiler with Rust and run the [greeting example](examples/Greeting.java) with Node.js 22 or newer. The commands below use a POSIX shell and rustup.

```sh
rustup toolchain install 1.100.1
cargo +1.100.1 build --release --manifest-path compiler/Cargo.toml
examples/command-line.sh
```

```text
Welcome, Ada!
Welcome, Lin!
```

The script compiles the source, then passes two lines of input to the program. To run the steps yourself, change the names or the greeting below.

```sh
compiler/target/release/qahwac compile examples/Greeting.java greeting.wasm
printf 'Ada\nLin\n' | node host/run.mjs greeting.wasm Hello
```

For multiple files, pass the entry class explicitly with `qahwac compile --main Main Main.java Shape.java app.wasm`.

## Compile inside JavaScript

Build the WebAssembly version of the compiler once. The setup script installs build tools under `.tools/` on macOS or Linux (Apple Silicon, ARM64 Linux, or x86-64). It needs Cargo, curl, tar and shasum.

```sh
tools/setup
tools/build
node examples/node.mjs
```

The [Node.js example](examples/node.mjs) runs entirely in memory. To embed Qahwa, copy these three files together.

| File | Purpose |
| --- | --- |
| `compiler/target/qahwa.wasm` | Compiler with the Java library built in |
| [host/compiler.mjs](host/compiler.mjs) | Load the compiler once and compile multiple programs |
| [host/program.mjs](host/program.mjs) | Run a compiled module with your own input and output callbacks |

The [browser example](examples/browser/) runs the compiler and program in a Web Worker. After building, serve the repository root locally with `python3 -m http.server 8000 --bind 127.0.0.1` and open [the editor](http://127.0.0.1:8000/examples/browser/). Edit the Java source or input and press **Run**. **Stop** replaces the worker.

For untrusted programs, [limit execution time, memory and output](docs/embedding.md#programs-that-nobody-trusts). The runtime requires WebAssembly garbage collection and exception handling.

## Java support

Qahwa targets a subset of Java 25. It supports generics, lambdas, records, sealed types and pattern matching. The bundled library includes collections, streams, regular expressions, big numbers, formatting and standard input.

Threads, module declarations, file I/O and `java.time` are unsupported. Check the [API reference](docs/api.md) for individual methods and [known differences](docs/status.md) for cases where Qahwa and the JDK disagree.

## Development

The [test suite](tests/README.md) compares program output, exceptions and compiler diagnostics with JDK 25. After `tools/setup`, install the test runtimes with [mise](https://mise.jdx.dev/). The suite also uses Python 3 and rustfmt.

```sh
rustup component add rustfmt --toolchain 1.100.1
mise install java@temurin-25 node@22 node@24 node@26
tools/check
```

Use `tools/check fixed` for the repeatable checks or `tools/check random` for randomized comparisons.

## License

Qahwa is available under the [MIT License](LICENSE). The math routines in [Sun.java](lib/qahwa/Sun.java) and [Angle.java](lib/qahwa/Angle.java) include code adapted from fdlibm. Its [original notice](THIRD_PARTY_NOTICES.md) applies to those routines.
