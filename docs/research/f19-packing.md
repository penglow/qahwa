# F19: Unpacking the library only where a program needs it, and packing it more densely

Searched: 2026-12-30. Versions: Node 22.24.0 with `--liftoff-only`, the compiler of `1cfe2bc` (599,658 bytes). Commands are in [`experiments/packing`](../../experiments/packing/README.md).

## Question

The compiler unpacks the whole stored library (280,190 bytes, 140,461 packed) when an instance starts. That takes 1.48 ms of the first compilation of `tools/speed/Main.java` [measured]. How can unpacking take at most 0.4 ms, also when the library is half as large again, and how can the packed library and its unpacker be at least 8% smaller?

## Short answer

- **Most of the library is not needed for `Main.java`.** Every compilation reads the names, the class headers, the types, the texts and the index: 52,733 bytes with the 12-byte head. `Main.java` then reads 51 classes, 20,218 bytes of members. The identifier table is 2,257 bytes and is read while lexing. The JDK names are 20,633 bytes and are read while names are resolved. The error keys are 8,663 bytes and are read only for a wrong program [measured].
- **Unpacking those parts, and not the other 440 classes, is the way to 0.4 ms.** At today's speed, 75 KB takes about 0.40 ms. The JDK names add about 0.11 ms unless they stay packed until a name is missing [measured, then guessed for the time].
- **One packed block per class is too large.** 491 blocks with their own tables take 189,180 bytes for the members; with shared tables still about 110,290, against 95,621 today. Groups of 8 classes take 112,950 [measured].
- **Two member blocks keep the size.** The 51 classes of `Main.java` packed as one block, the rest as another, with the prefix and the three parts behind the library each in a block of their own: 140,339 bytes, 122 less than today [measured]. Copies in a member block may reach the prefix.
- **Huffman coding with copies is already close to gzip, and `xz` is the frontier.** `xz` makes 124,228 bytes of the whole block (11.6% less) but is a slower decoder and far more code. Separate streams save 2,134 bytes. Four Huffman tables by the previous byte save 1,525. Names in order of frequency save 6,963 bytes unpacked and 273 packed. Front coding of sorted names saves 7,893 unpacked and 2,031 packed. Adaptive arithmetic coding is the method of `xz`; it is too slow here [measured].
- **The 8% goal is 11,237 bytes.** The ideas that keep the unpacker small add up to a few thousand bytes, not 11,237. If the built compiler does not reach 8%, that is the reason.

## Evidence

Unpacked 280,190 bytes: library 248,625, JDK names 20,633, identifiers 2,257, error keys 8,663. Packed today 140,461. `gzip -9` 146,858. `xz -9e` 124,228 [measured].

Parts of the library [measured]: names 23,384, class records 3,853, made types 7,092, upper bounds 698, direct types 1,411, texts 14,081, index 2,202, members 195,904.

`Main.java` reads 51 classes. Of 97 programs in `tests/student` and `tests/programs6`, 66 classes are read by at least half. 180 classes are never read. The union of `Main.java` and the half is 67 classes and 30,961 bytes of members [measured].

Unpacking and compiling, median of 21 processes [measured]: first compilation, alloc and unpack 1.48 ms, compile 10.0 ms. A later compilation in the same instance: unpack 0, compile 2.77 ms.

Packed sizes of other forms of the same block [measured]:

| Form | Packed |
|---|---:|
| Today | 140,461 |
| More copies looked at (256) | 140,343 |
| Huffman tables by previous byte, 4 contexts | 138,936 |
| Huffman tables by kind of byte | 138,936 |
| Names in order of frequency | 140,188 |
| Sorted names, front coded | 138,430 |
| Frequency, line differences, both | 138,550 |
| Separate streams, parts behind packed alone | 138,327 |
| Prefix, two member blocks, three parts behind | 140,339 |
| `xz` | 124,228 |

LZMA in Python unpacks the block in about 5 ms, far over 0.4 ms [measured]. A decoder for it would also be much more than 1,500 bytes of new code.

## Where the frontier is

`xz` / LZMA is the best size we measured on this block. gzip is worse than our packer. We skip LZMA: the first compilation cannot spend several milliseconds in it, and the code would not fit the budget. We match our own packer and spend the work on unpacking less.

## Who chose differently

gzip and zlib unpack a whole stream; they do not leave holes. `xz` does the same, with a slower model. Profile-guided unpacking of cold code (F17) unpacks a function when it is called. Here a class is the unit that is already read on demand; the packed form has to follow that.

## What it means for Qahwa

- Keep one buffer for the whole unpacked image, filled in blocks. Pointers into it stay valid. A block that is unpacked stays for later compilations of the same instance.
- Always unpack the prefix. Unpack the members of a class when that class is first read, in two blocks: the classes ordinary programs read, and the rest. Unpack the identifier table for the lexer, the JDK names when a name is resolved, and the error keys when a message is written.
- Keep Huffman coding and copies. Front-code the names if the packed saving pays for the reader.
- The build still checks that every block unpacks to what was packed.

## Still unknown

- Making `read_library` and `stored::names` lazy: with +200 classes (2,000 methods), warm compilation rose by +0.168 ms (`2.339` -> `2.507` ms), putting the full ~500-class cost around ~0.42 ms warm.
- Whether splitting `COLD` into a common Huffman group (`HashMap`, `ArrayList`, `StringBuilder`, etc.) and a rare group would make ordinary programs even faster than `main` without hurting code size.

## Implemented result (rebased on `main` `f58eb681`)

Every block uses the same safe, fast Huffman coder with 2-byte/3-byte match hashing (`cand=256`) and two remembered distances (`r2`). All blocks live in one initialized buffer (`vec![0u8; image_len]`) partitioned into disjoint ranges; `fill` borrows only already-filled prior bytes as `dict` and only the unfilled block range as `dst`, and slices are only published after a block is completely unpacked. `Data.all` exposes only `PREFIX` initially; `stored::read_own` monotonically extends `self.stored.all` as `HOT` and `COLD` are unpacked. `JDK`, `IDS`, and `KEYS` return their own slices on demand.

The earlier `labels.py` row (`138,936`) actually ran 4 previous-byte contexts because `exp/src/main.rs` passed `nctx=4` to `ctx_of`.

Comparison against `main` (`f58eb681`: `library.bin` `150,851` B, `qahwa.wasm` `609,832` B) [measured]:

| Variant | `library.bin` | `qahwa.wasm` | `Main.java` | `Collections.java` | `Decimals.java` | `Unicode.java` |
|---|---:|---:|---:|---:|---:|---:|
| `main` (whole block) | 150,851 | 609,832 | 12.545 ms | 17.424 ms | 12.831 ms | 10.667 ms |
| Hybrid RC on `COLD` (rejected: +5.6 ms cold) | 140,591 | 603,563 | 9.565 ms | 16.508 ms | — | — |
| All-Huffman `r2`, `ctx2` on `PREFIX`/`COLD` | 145,550 | 606,592 | 10.111 ms | 13.321 ms | 12.006 ms | 11.249 ms |
| **All-Huffman `r2`, single context (kept)** | **146,310** | **606,789** | **11.438 ms** | **17.426 ms** | **14.201 ms** | **10.943 ms** |

Each row compares against the `main` timing measured interleaved in the same run (15 fresh `--liftoff-only` processes, `turn --alone tools/bench`). For the kept `r2` single-context build: `alloc+unpack` is `0.521–0.559 ms` (min `0.474 ms`) vs `main` `1.824–1.958 ms` (min `1.691 ms`).

None of the tested variants met both the 8% size reduction and 0.4 ms unpacking goals. Range-coding `COLD` saved 5,719 more bytes in `library.bin` (still `-6.80%`, short of `-8%`) at a `+5.56 ms` slowdown for `HashMap` under Liftoff. The single-context `r2` all-Huffman build stays `-3,043` B below `main` (`-4,541` B in `library.bin`), keeps the decoder tiny and sound, and eliminates the multi-millisecond cold-class penalty.

A repeat on 2026-12-31 measured 0.46 ms for allocation and prefix unpacking. This excludes blocks unpacked during compilation. The standard speed test measured 12.15 ms for the first compilation and 2.21 ms for later ones.
