# Qahwa

Qahwa is a compiler that turns Java source code straight into WebAssembly, with no Java bytecode in between. The command is `qahwac`. It is written from scratch in Rust.

It compiles the whole language of Java 25 except threads and module declarations: classes, interfaces, generics, inner classes, enums, records, sealed types, patterns, lambdas, exceptions, annotations and all the rest. Of Java's library it has strings, the usual collections (lists, hash, linked and sorted maps and sets, queues), streams, text formatting and input. Regular expressions as classes, big numbers, dates and files are not there yet. See `docs/status.md` for where things stand, and `docs/api.md` for the part of Java's library that is there.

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
