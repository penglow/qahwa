# E9. How big the library's code is

Searched: 23 December 2026 (experiment only, no literature search). Versions: Temurin 25 (via mise), wasm-tools 1.264.0, macOS arm64. Repeat: `experiments/library-size/run.sh` (a few seconds; nothing is timed).

## Question

[Design section 8](../design.md) gives the library's code 75 KB and calls it the least certain number. Is it realistic, and in which form should method bodies be stored: WebAssembly with holes, or a compact tree?

## Short answer

- **Not as code with holes.** Our sample takes 104 bytes per method in that form. The whole planned library list would take about 200 KB (estimate, range 110 to 310 KB).
- **Possibly as a compact tree.** The same methods take 31 bytes each, 3.3 times less. The whole list would take about 65 KB (estimate, range 40 to 110 KB).
- **Recommendation:** store trees by default. Keep 75 KB as a target for them, and plan for up to 110 KB.

## Evidence

### The sample

[measured] 82 methods and constructors, 638 source lines counted from the first to the last line of each method: most of `StringBuilder`, `ArrayList` with its iterator, `HashMap` with resize and key iterator, and `int`/`long` printing and parsing. They are our own code, written from the API documentation. A random comparison with the JDK made 3.1 million checks without a difference. It covers most of the methods, not all: `clear`, `containsKey` and `Numbers.compare`, for example, are not compared.

A throwaway translator reads `javac`'s checked tree through its public API and writes both forms from the same tree. The WebAssembly module passes `wasm-tools validate`. **It was never run**, so its size is measured but its behaviour is not tested. The tree has an encoder but no decoder.

### Sizes

[measured] Bytes. "Stored" is the code without its hole operands, plus a list of (distance, symbol number) for the holes, plus two lengths.

| Class | Methods | Lines | WebAssembly body | Holes | Stored with holes | Tree |
|---|---:|---:|---:|---:|---:|---:|
| `StringBuilder` | 25 | 163 | 2,024 | 208 | 2,284 | 655 |
| Numbers | 14 | 146 | 1,364 | 74 | 1,471 | 678 |
| `ArrayList` | 23 | 151 | 1,970 | 250 | 2,269 | 579 |
| `HashMap` | 20 | 178 | 2,211 | 254 | 2,510 | 637 |
| **Total** | **82** | **638** | **7,569** | **786** | **8,534** | **2,549** |
| Per method | | | 92 | 9.6 | **104** | **31** |
| Per line | | | 11.9 | 1.2 | **13.4** | **4.0** |

- **Holes:** 786 of the 7,569 bytes in the linked code are hole operands (10%). In stored form the hole list takes about 1,600 bytes, 18% of the total.
- **Few methods hold most bytes:** 19 of the 82 methods hold 57% of the stored code. The median method is 72 bytes stored and 23 as a tree. `reverse` is the largest: 638 against 113.
- **Checks:** 126 null checks and 42 bounds checks. Removing the null check on an object's own array field, which is never null here, saves only 3% (8,246 bytes).
- **Why the tree is smaller:** null checks, bounds checks, conversions, casts and local types are not stored. The emitter works them out again.

### Compression

[measured] Deflate, level 9, all bodies together:

| Form | Raw | Deflate | Saved |
|---|---:|---:|---:|
| Stored with holes | 8,534 | 3,436 | 60% |
| Tree | 2,549 | 1,516 | 41% |

LZMA took 1,557 bytes for the tree, no better than deflate. Larger inputs usually compress better, so these ratios may improve. Uncompressed trees are already smaller than compressed code. The size budget is uncompressed, and compression would add a decoder and work at startup.

### What the numbers leave out

- **Both forms:** source positions, method summaries, the method directory, names of symbols, string contents, class tables.
- **Code with holes:** the number that names each failing place, the element check when storing into a reference array, and local numbers as holes for inlining. [E8](e8-holes-in-stored-code.md) found that local numbers are more than half of all holes where they are kept. Virtual calls are counted as one plain call hole. So the real size is larger.
- **Simplification:** helpers such as `arraycopy`, new arrays, allocation, string joining and throwing are calls to code that is not counted.
- **Symbol numbers:** the sample has 84 symbols, so each takes one byte. A full library has thousands, and many will take two.

### The whole list

[measured] The JDK declares 1,641 public or protected methods and constructors with bodies on 56 types that cover the list (`tool/Count.java`): text 147, numbers and `Math` 450, core 119, lists 210, maps 228, helpers 389 (214 of them in `Arrays`), streams 98. This is not our count. We can skip many of them (locale, code points, parallel), but we must add private helpers, iterators, views, exceptions, and the bodies behind the abstract stream methods.

**[guessed] Estimate.** Method counts are judgement; bytes per method come from the sample, with 5 to 8 bytes added for longer symbol numbers and a directory.

| Group | Methods | Tree | Code with holes |
|---|---:|---:|---:|
| Maps and sets, with views | 280 | 10 KB | 31 KB |
| Streams and collectors | 280 | 10 KB | 31 KB |
| Wrapper classes, `Character` | 260 | 9 KB | 29 KB |
| `Arrays`, `Collections`, other helpers | 250 | 9 KB | 28 KB |
| Lists, queues, iterators | 230 | 8 KB | 26 KB |
| `String`, `StringBuilder` | 130 | 5 KB | 15 KB |
| Printing and parsing `double`, `format` | few, large | 6 KB | 14 KB |
| Core and exceptions | 170, small | 4 KB | 12 KB |
| `Math` | 70 | 5 KB | 10 KB |
| **Total** | **about 1,700** | **about 65 KB** | **about 200 KB** |
| Low: 1,000 methods, smaller ones | | 40 KB | 110 KB |
| High: 2,200 methods, larger ones | | 110 KB | 310 KB |

No single class dominates. Four groups of similar size, maps, streams, wrappers and helpers, make up almost 60%. The least certain rows are streams, `Math` and `double` printing: none was sampled, and their number tables do not shrink in a tree.

## Where the frontier is

Not searched for this note. [H2](h2-other-java-to-wasm.md) and [D1](d1-library-delivery.md) describe how TeaVM ships its library as class files. We did not compare our tree with class file sizes.

## What it means for Qahwa

1. **Store bodies as compact trees.** This turns the fallback in design section 5 into the default. 75 KB is then a reasonable target, not a safe limit. With code and holes it is out of reach even at the low end.
2. **Use the emitter for both.** Library trees go through the same pass 6 as the student's code. Inlining, direct calls and removed checks then need no special linker, which avoids most of what E8 had to solve.
3. **The price is time.** Every reachable library method must be emitted for each program. [E3](e3-precompiled-library.md) found copying 5 to 8 times faster than encoding in a synthetic test. The real cost of emitting from a tree is not measured, and it decides whether this recommendation holds.
4. **If emitting is too slow,** also store ready code for a few methods that almost every program uses. As a guide, 50 average methods cost about 5 KB.
5. **Save by sharing.** `Arrays` repeats the same method for up to nine element types. Store one tree and give the type as a parameter.
6. **Watch the number.** Print bytes per class in every build from milestone 2 on.

## Still unknown

- The time to emit about 100 reachable methods from trees under Liftoff, against copying them. This is the next experiment.
- Whether the tree is complete: only a decoder that produces the same WebAssembly proves it.
- Sizes for streams, `TreeMap`, sorting, `Math`, `format` and `double` printing.
- The size of summaries. With trees they could be computed from the body, at a cost in time.
