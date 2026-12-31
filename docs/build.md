# Building Qahwa

Run these commands from the repository root with a POSIX shell, rustup and Node.js 22 or newer.

## Native compiler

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

## WebAssembly compiler

Install Rust 1.100.1 as above. On macOS and Linux (ARM64 or x86-64), `tools/setup` installs the WebAssembly build tools under `.tools/`. It requires Cargo, curl, tar and shasum.

```sh
tools/setup
tools/build
node examples/node.mjs
```

The [Node.js example](../examples/node.mjs) runs entirely in memory. To embed Qahwa, copy these three files together.

| File | Purpose |
| --- | --- |
| `compiler/target/qahwa.wasm` | Compiler with the Java library built in |
| [host/compiler.mjs](../host/compiler.mjs) | Load the compiler once and compile multiple programs |
| [host/program.mjs](../host/program.mjs) | Run a compiled module with your own input and output callbacks |

The [browser example](../examples/browser/) runs the compiler and program in a Web Worker. After building, serve the repository root locally with `python3 -m http.server 8000 --bind 127.0.0.1` and open [the editor](http://127.0.0.1:8000/examples/browser/). Edit the Java source or input and press **Run**. **Stop** replaces the worker.

For untrusted programs, [limit execution time, memory and output](embedding.md#programs-that-nobody-trusts). The runtime requires WebAssembly garbage collection and exception handling.

## Development

The [test suite](../tests/README.md) compares program output, exceptions and compiler diagnostics with JDK 25. After `tools/setup`, install the test runtimes with [mise](https://mise.jdx.dev/). The suite also uses Python 3 and rustfmt.

```sh
rustup component add rustfmt --toolchain 1.100.1
mise install java@temurin-25 node@22 node@24 node@26
tools/check
```

Use `tools/check fixed` for the repeatable checks or `tools/check random` for randomized comparisons.
