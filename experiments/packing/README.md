# How the stored library can be unpacked later, and packed more densely

For [F19](../../docs/research/f19-packing.md). The format studies read the single-block library from before step 8. Run them with the compiler sources and build output from `f58eb681`. The timing script `parts.py` works with either version. Run from the top folder after `tools/build`. The packer of the experiments is built with `tools/cargo`. Files made on the way go to `/tmp/qahwa-pack`.

    python3 experiments/packing/lib.py                 # sizes of the parts of the unpacked library
    python3 experiments/packing/measure.py             # names, types, lines, and a first count of classes
    python3 experiments/packing/parse.py               # walks every stored method
    tools/cargo build --manifest-path experiments/packing/exp/Cargo.toml --quiet --release
    ./experiments/packing/exp/target/release/packexp /tmp/qahwa-pack/raw.bin 64 1
    python3 experiments/packing/rewrite.py             # denser unpacked forms
    python3 experiments/packing/pack_forms.py          # packed sizes of those forms and of a few layouts
    python3 experiments/packing/streams.py             # separate streams for operations, names, types
    python3 experiments/packing/labels.py              # Huffman tables by kind of byte
    tools/bench python3 experiments/packing/parts.py   # unpacking and compiling, as in F17

`used.py` needs a native compiler that prints `read ID` when a class of the library is first read. That print is not in the compiler; the counts in F19 were taken with it and then it was removed.
