# E10. Emitting library methods from stored trees

Measured: 23 December 2026 (experiment only, no literature search). Versions: Node 22 `--liftoff-only`, Rust via mise with the release profile from [E6](e6-small-fast-rust.md), Temurin 25, macOS arm64. Repeat: `experiments/tree-emit/run.sh`.

## Question

[E9](e9-library-code-size.md) recommends storing library methods as compact trees, 3.4 times smaller than ready code with holes. How long does it take to turn them into WebAssembly at run time, compared with copying ready code?

## Short answer

- **Trees only.** Emitting 100 methods from trees takes 0.03 ms warm. Copying them takes 0.01 ms.
- **The first run costs more, for a different reason.** In a fresh process 100 methods take 0.27 ms from trees and 0.05 ms by copying. About 0.2 ms of that is Liftoff compiling the emitter itself. Qahwa pays this anyway if the student's code uses the same emitter.
- **The tree works.** A decoder rebuilt all 82 methods byte for byte. It needed small corrections to E9's format, listed below.

## Evidence

### The tree is complete

[measured] A Rust emitter reads each tree once, front to back, and writes the function body: locals, structured control flow, null and bounds checks, casts, conversions, calls through tables, LEB numbers. Only the target of `x op= y` is read twice.

All 82 bodies, 7,672 bytes with their length prefixes, equal the code section that E9's translator writes. That module passes `wasm-tools validate`, so the emitted bodies are valid in it. They were **never run**. The copying path gives the same bytes.

E9's format could not be decoded as it was. Our copy of the encoder changes this:

| Gap | Fix | Cost |
|---|---|---|
| Casts implied by generics were left out, but a local's stored type does not keep the element type of its array | an explicit cast node | 5 places, 2 bytes each |
| The type of `a ? b : c` is needed before its branches | a type symbol in the node | 10 places, 1 byte each |
| A `for` update came before the loop body, but is emitted after it | order swapped | none |
| Negative `int` literals such as `-1` took 10 bytes and had no usable end mark | written as unsigned 32 bits | 8 places, saves 5 bytes each |
| `(char)` and `(int)` need different code; other casts used Java names | one set of type names | none |

The trees now take 2,530 bytes, against 2,549 in E9: 20 bytes added, 40 saved, and one longer length prefix. The size result of E9 stands.

### Time

[measured] Microseconds for the whole set, 15 fresh processes per row. "Cold" is the first call in a process; "warm" is the median of later calls. Buffers are allocated beforehand. The machine was shared with other agents, so minimum and median are both given for cold runs; they were close.

| Build | Methods | Output bytes | Trees cold, min / median | Copy cold, min / median | Trees warm | Copy warm |
|---|---:|---:|---:|---:|---:|---:|
| Native | 50 | 4,189 | 9.5 / 10.1 | 3.3 / 3.4 | 5.5 | 2.6 |
| Native | 100 | 9,991 | 18.3 / 19.1 | 6.7 / 7.0 | 13.1 | 6.0 |
| Native | 300 | 27,532 | 44.0 / 45.4 | 18.4 / 19.2 | 36.4 | 17.2 |
| WebAssembly | 50 | 4,189 | 240.6 / 244.2 | 35.2 / 36.6 | 13.5 | 5.1 |
| WebAssembly | 100 | 9,991 | 267.9 / 274.7 | 47.2 / 48.7 | 31.6 | 11.4 |
| WebAssembly | 300 | 27,532 | 333.8 / 348.6 | 74.5 / 76.6 | 87.7 | 33.0 |
| WebAssembly, emitter compiled first | 50 | 4,189 | 27.3 / 27.7 | 10.4 / 10.8 | 13.4 | 5.1 |
| WebAssembly, emitter compiled first | 100 | 9,991 | 55.4 / 56.6 | 21.6 / 22.4 | 31.5 | 11.5 |
| WebAssembly, emitter compiled first | 300 | 27,532 | 120.4 / 123.3 | 49.0 / 50.3 | 87.0 | 32.8 |

The last three rows use `--no-wasm-lazy-compilation`. V8 then compiles every function when the module loads, not at its first call. The difference from the rows above is the compile time of the emitter: about 220 µs for trees and 26 µs for copying.

Per unit, WebAssembly, 300 methods warm: trees **0.29 µs per method and 3.2 ns per output byte**; copying 0.11 µs and 1.2 ns. At 100 methods with the emitter compiled first: 0.57 µs and 5.7 ns, against 0.22 µs and 2.2 ns.

There are 82 different methods, so the sets of 100 and 300 repeat some.

### Size of the emitter

[measured] WebAssembly code section, `opt-level = "s"`, no `wasm-opt`, less a build with neither form (15,364 bytes, mostly the allocator and standard library):

| Form | Code | Tables and other data |
|---|---:|---:|
| Tree emitter | 14.1 KB | 3.4 KB |
| Copying | 2.2 KB | 0.7 KB |

The student's code needs an emitter anyway. Only the tree decoder is extra, and we did not measure it alone.

## What the emitter leaves out

- **Language:** `break`, `continue`, `switch`, `try`, lambdas, `float` and `double`, `long` shifts, assignment used as a value. The sample does not use them.
- **Work per method:** finding reachable methods, choosing direct or virtual calls, class initialization checks, source positions, inlining, removing checks. These would add time to trees; some would add it to copying too.
- **Tables:** type, function and field numbers are fixed at build time. The real compiler numbers them per program, so it must fill these tables first, for both forms.
- **Module:** only code entries are written, no other sections.

## What it means for Qahwa

1. **Store trees only.** E9's condition is met: 100 methods cost about 20 to 35 µs more than copying once the emitter is compiled.
2. **Do not add ready code for common methods.** For 50 methods it would save 8 to 17 µs and take about 5 KB, plus a second path to test.
3. **Use one emitter for the library and the student's code.** This matters more than the storage form. A separate library emitter would add about 14 KB and 0.2 ms to every run.
4. **Keep that emitter small.** On a cold start its size costs more time than the methods it writes.
5. **Design the tree for one pass:** store a type where it is needed before the children, store children in emission order, and make generic casts explicit.
6. **Test it like this:** rebuild every library method at build time and compare the bytes with a reference.

Reconsider if the student's code ends up with a different input form that cannot share the emitter, or if a typical program reaches thousands of library methods.

## Still unknown

- Time with inlining, reachability and per-program tables.
- Whether the emitted code behaves correctly when run.
- The tree's completeness for constructs outside the sample, listed above.
- The cost of the tree decoder on top of a shared emitter.
