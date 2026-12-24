# Printing and parsing double and float

Repeat: `experiments/printing/run.sh` (6 to 25 s; `run.sh 50000000` for more values).

WebAssembly size and Liftoff speed: `experiments/printing/wasm/run.sh`

Versions: Temurin 25, Node 22, Rust from mise, Apple M6, 23 Dec 2026.

- `Num.java`: the prototype. No tables. Printing uses the Schubfach method; powers of ten are computed. Written from the model's prior knowledge of the method and from the API documentation. Neither the paper nor any implementation was opened.
- `Check.java`: compares it with the JDK. Four parts run side by side: `double` and `float` (random bit patterns), `special` (powers of two, 1 to 99 times each power of ten, their neighbors, subnormals, integers, short decimals) and `parse`.
- `Bench.java`: speed next to the JDK, after warm-up, run through `tools/bench`.

Not covered: hexadecimal input, error message text of `NumberFormatException`. The WebAssembly port covers printing `double` only, and is checked against JavaScript's digits, not the JDK.
