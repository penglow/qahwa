# Dense form and interpreter for cold code

Experiment for [F18](../../docs/research/f18-dense-form.md), steps 6 and 7 of [milestone 7](../../docs/milestone-7.md).

Run everything from the top folder. First build the compiler and make the counts used by
[`experiments/cold-code`](../cold-code/README.md):

    tools/build
    mkdir -p target/cold-code
    python3 experiments/cold-code/count.py compiler/target/qahwa.wasm target/cold-code/count.wasm
    N="mise x node@22.24.0 -- node"
    $N experiments/cold-code/count.mjs target/cold-code/one.cnt tools/speed/Main.java
    $N experiments/cold-code/count.mjs target/cold-code/corpus.cnt $(find tests/programs6 tests/student -name '*.java')

Question 1 (exact encoder and decoder for every candidate, all functions decoded back):

    python3 experiments/dense-form/density.py        # all five limits, about 2 minutes; or: density.py 5
    python3 experiments/dense-form/extras.py         # estimates for stack types and function copies

Question 2 (the interpreter, plain forms, call costs, br_table and the dense decoder):

    python3 experiments/dense-form/programs.py       # writes three real functions as stack/pair/register programs
    experiments/dense-form/interp/build.sh           # builds z and s, raw and wasm-opt -Oz, words in target/dense-form/wasm
    python3 experiments/dense-form/brtable.py
    python3 experiments/dense-form/decode_blob.py    # 40,000 instructions in the dense form plus expected checksum
    tools/bench mise x node@22.24.0 -- node --liftoff-only experiments/dense-form/interp/bench.mjs
    tools/bench mise x node@22.24.0 -- node --liftoff-only experiments/dense-form/interp/bench-calls.mjs
    tools/bench mise x node@22.24.0 -- node --liftoff-only experiments/dense-form/interp/bench-decoder.mjs
    tools/bench mise x node@22.24.0 -- node --liftoff-only experiments/dense-form/brtable.mjs

`model.py` reads the module and cuts out the cold runs. `codec.py` has the bit streams,
length-limited Huffman codes and canonical codes. `denseformat.py` builds and decodes the candidate
dense formats. `programs.py` turns functions 130, 684 and 1152 into the three plain forms.
`interp/src/lib.rs` holds the interpreters and the call benchmark; `interp/src/decoder.rs` decodes
the recommended dense format. All generated files are in `target/dense-form/`.

For [F18b](../../docs/research/f18b-dense-decoder.md), use the same counts, programs,
decoder input and interpreter build as above, then run

    python3 experiments/dense-form/qdf.py
    python3 experiments/dense-form/qdf2.py
    tools/bench mise x node@22.24.0 -- node --liftoff-only experiments/dense-form/interp/bench-followup.mjs

The trial uses raw pointers to measure reads and writes at fixed offsets in
WebAssembly memory without Rust slice checks. The harness supplies the memory
layout and trusted test data. The decoders assume the buffers fit and cannot
safely handle arbitrary input. The measurements use the original F18 workload.
