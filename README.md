# Qahwa

Qahwa is a compiler that turns Java source code straight into WebAssembly, with no Java bytecode in between. The command is `qahwac`. It is written from scratch in Rust.

Qahwa supports Java 25 language features including generics, records, sealed types, pattern matching and lambdas. Threads and module declarations are unsupported.

The library includes strings, collections, streams, formatting, input, big numbers and regular expressions. The current build does not include `java.time` or file I/O. See the [API list](docs/api.md) for supported members and [project status](docs/status.md) for known differences from Java.

- `docs/research/`: what we found out, with sources and measurements
- `docs/design.md`: how the compiler will work
- `docs/reviews/`: what reviewers found wrong with the design, kept as future tests
- `docs/embedding.md`: how another project uses the compiler, with `examples/`
- `docs/decisions.md`: what was decided, and why
- `docs/milestone-1.md`, `docs/milestone-2.md`, `docs/milestone-3.md`, `docs/milestone-4.md`, `docs/milestone-5.md`, `docs/milestone-6.md`: the plans of the milestones
- `compiler/`: the compiler; `lib/`: the Java library that goes into each program; `host/`: runs both in JavaScript
- `tests/`, `tools/`: tests, and the tools that check the compiler
- `experiments/`: small programs behind the measurements, each with a command to repeat it

## Setup

Java 25 and Node 22 come from `mise`. Rust is 1.100.1, called directly by `tools/cargo`, so that no newer version slips in. If it is missing: `rustup toolchain install 1.100.1`. The test tools, and Rust's own library for WebAssembly, are installed into `.tools/` with:

```
tools/setup
```

## Use

```
tools/build                                   # both builds of the compiler
tools/qahwac compile Main.java main.wasm
tools/qahwac run main.wasm
tools/check                                   # every test and check
```
