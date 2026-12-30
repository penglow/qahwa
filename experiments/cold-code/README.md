# Which code of the compiler runs, how often, and how small the rest can be

For [F17](../../docs/research/f17-cold-code.md). Run everything from the top folder, after `tools/build`, with Node 22.24.0. The files made on the way go to `target/cold-code`, which git ignores.

    mkdir -p target/cold-code
    python3 experiments/cold-code/count.py compiler/target/qahwa.wasm target/cold-code/count.wasm    # adds a counter to every block
    N="mise x node@24 -- node"
    $N experiments/cold-code/count.mjs target/cold-code/one.cnt tools/speed/Main.java
    $N experiments/cold-code/count.mjs target/cold-code/corpus.cnt $(find tests/programs6 tests/student -name '*.java')
    python3 experiments/cold-code/blocks.py       # bytes and executed instructions, by how often a block runs
    python3 experiments/cold-code/dense.py 5      # how small the code gets that runs at most 5 times per program
    python3 experiments/cold-code/skip.py         # target/cold-code/skip.wasm: blocks that Main.java never runs are not compiled
    tools/bench python3 experiments/cold-code/first.py compiler/target/qahwa.wasm --liftoff-only
    tools/bench python3 experiments/cold-code/parts.py    # unpacking and compiling, with and without the engine's own work

`count.py` puts the counters into a second memory; `wasm.py` reads and writes the parts of a module that the others need.
`functions.py MODULE COUNTS` says how much of a module is in functions that are cold as a whole; the counts are those of `tools/count.mjs`.
