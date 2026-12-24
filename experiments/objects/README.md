# WasmGC object experiments

Run from the repository root with `mise`, Node 22, and `.tools/bin/wasm-tools` available. The verified runs used Node 22.24.0, V8 12.4.254.21-node.57, wasm-tools 1.264.0 and an Apple M6 (macOS arm64). Each command assembles WAT, runs `wasm-tools validate`, and verifies results in Node 22 with `--liftoff-only`.

| Suite | Reproduction command |
| --- | --- |
| Allocation and object headers | `mise x node@22 -- node experiments/objects/run.mjs objects` |
| Virtual and interface dispatch | `mise x node@22 -- node experiments/objects/run.mjs dispatch` |
| Class casts, interface tests and interface casts | `mise x node@22 -- node experiments/objects/run.mjs casts` |
| Dispatch in another Node version | `NODE_MAJOR=26 mise x node@22 -- node experiments/objects/run.mjs dispatch` |
| Bytes per object by header | `mise x node@22 -- node --liftoff-only --expose-gc experiments/objects/memory.mjs` |
| Startup cost of method tables | `tools/bench mise x node@22 -- node --liftoff-only experiments/objects/startup.mjs` |
| Class id ranges and shared table density for JDK classes, by reflection | `mise x java@temurin-25 -- java experiments/objects/HierarchyShape.java` |
| Packed i16 copy | `mise x node@22 -- node experiments/objects/run.mjs copy` |
| UTF-16 backing storage versus JS String Builtins | `mise x node@22 -- node experiments/objects/run.mjs strings` |
| Java semantics reference (Temurin 25.0.5.1) | `mkdir -p .tools/objects && mise x java@25 -- java -Djava.io.tmpdir="$PWD/.tools/objects" experiments/objects/ObjectSemantics.java` |

Append `--verify-only` to a Wasm suite command for a single validation and correctness pass. A timed run uses `tools/bench` to serialize three fresh Node processes. Each process verifies all selected cases before timing those cases, adapts each case to roughly a millisecond or more per sample, warms it up, and records nine samples. V8's `%IsLiftoffFunction` checks the timed export's tier. The summaries in [results](results/) report median and minimum of the 27 raw ns/iteration samples, including the Wasm loop, receiver or input loads, calls, and stores present in the case. Timing starts after instantiation and verification. WAT, Wasm, manifests, and per-process sample data stay in a fresh directory under `.tools/objects/`.

## What the oracles check

- **Allocation** checks distinct object identities and reads back the initialized integer payload after storing the object into a global.
- **Dispatch** uses one selector, 64 receivers in a fixed order, and 1, 4 or 16 distinct classes. Every implementation returns a different value for the same argument. A JS oracle checks each receiver slot with two arguments and checks whole-call loop checksums at four lengths. The callee-field variants verify a receiver downcast and read. Packed slots, row displacement and perfect hashing here use a common synthetic object layout. Table density is measured separately by `HierarchyShape.java`, which stops if two rows overlap, and startup by `startup.mjs`, which checks one call per module.
- **Type tests and field read** (in the `objects` suite) compare loop sums at six lengths with sums computed from the known class of each receiver. The `reference` case is the loop and receiver load alone.
- **Casts** checks exact class, subtype, unrelated class and null. The unrelated class carries a different interface in the same slot. The failure path throws a private Wasm tag and the check export catches that specific tag with `try_table`. Cast timings cover successful non-null inputs. Interface test timings mix hits, misses and null.
- **Copy** checks all 1,032 destination units using an independently computed JS array, with distinct high-bit source values and untouched sentinels. The timed copy uses separate arrays and nonzero source and destination offsets. Both implementations are also checked for overlapping copies in both directions and zero-length copies. The element loop is a valid-input data movement baseline and has no upfront range validation.
- **Strings** checks each code unit against JS for Latin-1, non-Latin-1 BMP text, a surrogate pair, and a lone surrogate. It checks equal and unequal strings, complete concatenation output, and exact conversion to a host string. Timed concatenation retains a wrapped result and leaves full consumption outside the timed window. Timed indexing uses valid indices.

The recovered `*-quick.txt` and `*-quick.json` files are trial outputs. The verified summaries end in `-liftoff.txt`. Dispatch was also run in Node 26.14.0. Remaining draft field-write, checked-cast (in `gen/objects.mjs`), boxing, array, and class-initialization generators have no verification oracle attached to them.
