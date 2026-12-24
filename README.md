# Qahwa

Qahwa is a compiler that turns Java source code straight into WebAssembly, with no Java bytecode in between. The command is `qahwac`. It is written from scratch in Rust.

There is no compiler here yet: the research and the design are done, and the first milestone comes next. See `docs/status.md` for where things stand.

- `docs/research/`: what we found out, with sources and measurements
- `docs/design.md`: how the compiler will work
- `docs/reviews/`: what reviewers found wrong with the design, kept as future tests
- `docs/decisions.md`: what was decided, and why
- `docs/milestone-1.md`: the plan for the first milestone
- `experiments/`: small programs behind the measurements, each with a command to repeat it

## Setup

Java 25, Rust 1.100 with the `wasm32-unknown-unknown` target, and Node 22 come from `mise`. The test tools are installed into `.tools/` with:

```
tools/setup
```
