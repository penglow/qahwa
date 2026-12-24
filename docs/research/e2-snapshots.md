# E2. Snapshots or constant tables; what can be skipped (E5); storing the library small (E7)

Searched: 2026-12-23. Versions: Rust 1.100.1 (`wasm32-unknown-unknown`, `-C opt-level=s`, LTO, stripped), Node 22.24.0 `--liftoff-only`, Apple M6, machine busy with other agents. Repeat: `sh experiments/library/tables/run.sh`.

## Question

Can the compiler start with the library already loaded and checked? Compare a Wizer-style snapshot with tables built at compile time. What else can be skipped or reused?

## Short answer

**Use constant tables in our own dense format, built when the compiler is built, and decode an entry only when it is looked up. Do not use a snapshot.** Decoding the whole sampled signature table at startup costs under 0.1 ms, so a snapshot has almost nothing to save, and it stores the decoded form, which is about twice the size.

## Evidence

**[measured] Four ways to reach the same table**: 2,865 members and 611 type strings from the 175-type sample (member names excluded: each row holds a name number). Time is per fresh instance of an already compiled module, instantiation plus lookups, over 21 rounds of 64 instances.

| Form | Module bytes (deflated) | 1 lookup, median / min | 200 lookups, median / min |
|---|---:|---:|---:|
| Fixed-width tables, read in place | 52,410 (20,631) | 25.0 / 14.7 µs | 32.6 / 21.3 µs |
| Variable-length numbers + offset index built at build time, one entry decoded per lookup | 33,369 (19,449) | 24.7 / 14.5 µs | 36.2 / 23.6 µs |
| Variable-length numbers, offsets found by one scan at startup | 26,751 (12,681) | 94.3 / 73.9 µs | 100.7 / 80.6 µs |
| Variable-length numbers, all unpacked into arrays at startup | 27,033 (12,896) | 99.9 / 91.9 µs | 110.8 / 95.9 µs |

The data alone: 25,795 bytes variable-length, 51,988 fixed-width, 6,952 for a 16-bit offset per member and type. Reading in place and decoding on demand are equally fast here. Scanning or unpacking everything adds about 60 to 80 µs under Liftoff.

**[measured]** In a smaller fixture (175 numbers), a table captured after runtime unpacking was byte-for-byte the table built ahead of time, 700 bytes against 177 packed, and instance creation times were within noise (`sh experiments/library/repeat.sh`). A snapshot of plain data produces what a build script can produce directly.

**[read]** Wizer runs a module's initialization function, then writes the resulting memory and globals into a new module. The function may not call imports; modules that import memories, tables or globals are rejected; reference types are not supported and it cannot snapshot GC references. [`wasmtime-wizer`, crate documentation, "Caveats"](https://docs.wasmtime.dev/api/src/wasmtime_wizer/lib.rs.html). A Rust compiler working in linear memory would qualify.

## Snapshot or constant tables

| | Snapshot | Build-time constant tables |
|---|---|---|
| Stored form | The live structures, pointers and hash tables included | Whatever format we design |
| Size | Grows to the decoded size | Stays dense |
| Native build | Does not apply | Same tables, same code |
| Build | Extra tool (`wasmtime`) and a second build step | A build script |
| Saving available | At most the startup work: about 0.1 ms for signatures | the same |

## E5. What can be skipped or reused

| Work | Decision | Basis |
|---|---|---|
| Parsing and checking library source | Never at compile time; do it in the build | [guessed] to be the largest saving; D1 lists what to measure |
| Unpacking signatures | Only those looked up | [measured] above |
| Library bodies, initializers, method tables | Only those reachable from the program (D2) | [measured] traversal fixture in D2; time saved not measured |
| Errors and checks in library bodies | None: they were checked in the build | [guessed] |
| Recompiling the same helper classes | No cache in the first version | [guessed]: a file's checked result depends on other files' signatures, so a cache needs dependency hashes; measure the front end on real helpers first |
| Starting the compiler itself | Keep the module small; do nothing at startup that grows with library size | [measured] for tables; process start and module compilation not measured |

## E7, the library half: a small store that is still fast

**[measured]** The handoff's lossy signature sketch for the sample is 41,417 bytes (names 15,622, type strings 5,913, rows 19,882), 18,333 deflated. That is 14% of 0.3 MB before any method body. It still omits `throws`, constant values and class modifiers (D1), so the real table is somewhat larger. The API includes much that Qahwa need not support at first.

**[measured]** Variable-length numbers halve the tables against fixed width (25,795 against 51,988). The build-time index costs 6,952 bytes, 2% of the budget, and removes the startup scan.

**Bodies, precompiled or compact code.** E3 measured copying precompiled bytes as 5 to 8 times faster than encoding opcode by opcode at 127 or more bodies, saving a few microseconds; its stored stencil was 129 bytes for a 127-to-129-byte body. That shows precompiled bytes are about output size. The size of the same Java methods as compact code against precompiled Wasm was **not measured**: no front end exists to produce both.

**[guessed]** Some 1,500 supported bodies at 30 to 80 bytes each would be 45 to 120 KB, which fits, but no design may rest on this until real bodies are measured.

## Where the frontier is

**[read]** Wizer is the usual tool for WebAssembly pre-initialization and is now part of Wasmtime (link above). It pays when startup runs much code, such as booting a language interpreter. **[guessed]** For a compiler whose library data can be designed to need no loading, skip it: beat it by having no startup work.

## Who chose differently

**[guessed]** Engines that embed a JavaScript or Python interpreter in WebAssembly snapshot it, because they cannot redesign the interpreter's heap as constant data. TeaVM ships class files and converts them on every compile (D1, H2).

## What it means for Qahwa

1. A build step reads the library source, checks it, and writes dense tables: names, types, member rows, bodies, dependency lists.
2. Add build-time offset indexes (16-bit within a section of under 64 KB, otherwise per class) so any entry is found without a scan.
3. Decode on first lookup. No startup loop over the library, and no snapshot tool.
4. Budget and report the signature bytes separately from body bytes from the first day.

## Still unknown

- Cost of interning names and of looking members up by class and name; the test looked them up by row number.
- Time to start Node, compile a 0.3 MB module under Liftoff and instantiate it. This probably matters more than everything above; measure it on a stub of that size.
- Real body sizes in both forms, and whether an inflate routine plus compressed bodies beats dense coding, if only the uncompressed total counts.
