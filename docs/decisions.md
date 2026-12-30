# Decisions

One entry per decision, newest last. An entry is never rewritten; a later entry replaces it and says so.

## 1. Test tools are installed inside the repository (2026-12-23)

- **Choice:** `tools/setup` puts `wasm-tools` and Binaryen into `.tools/`, which git ignores.
- **Alternatives:** install them for the whole machine.
- **Reason:** nothing outside the repository should change. These tools only test the output; the compiler does not use them.

## 2. Timed measurements take turns (2026-12-23)

- **Choice:** every timing command runs through `tools/bench`, which holds a lock.
- **Alternatives:** measure whenever convenient and repeat the noisy ones.
- **Reason:** agents work in parallel on one machine and would otherwise time each other. Builds by other agents can still add noise, so notes report the minimum as well as the median.

## 3. Seven passes, no separate form for method bodies (2026-12-23)

- **Choice:** lex, parse, declare, check, link, emit, assemble. WebAssembly is written directly from the checked tree.
- **Alternatives:** SSA or an e-graph for every method; checking and writing in one walk.
- **Reason:** Java's control flow is already structured, and call targets are known only once the whole program is checked. [E4](research/e4-few-passes.md), [F4](research/f4-internal-form.md)

## 4. Objects carry a class number, and calls go through one shared table (2026-12-23)

- **Choice:** the header is a class number and an identity hash. One target: direct call. Two to four: comparisons. More: one table for the program.
- **Alternatives:** method tables and interface slots in objects, as J2CL and TeaVM do; hashing; custom descriptors.
- **Reason:** 2.5 ns against 3.5 to 4.6 ns for an interface call under Liftoff in Node 22, and half the size of the largest alternative header. Node 26 removes the speed difference, so the choice stays behind one function. [B1](research/b1-object-layout.md), [B2](research/b2-interface-calls-and-type-tests.md)

## 5. Our own strings, with delayed joining (2026-12-23)

- **Choice:** an object around 16-bit units; `+` links its parts and joins them at the first read.
- **Alternatives:** the host's strings; one byte per character where possible.
- **Reason:** `hashCode` is 4 times faster and `charAt` 1.5 times faster than with host strings, repeated `+` is as fast, and no JavaScript is needed. [B4](research/b4-strings.md)

## 6. Every Java failure is a thrown Java exception (2026-12-23)

- **Choice:** explicit checks with cold exits, one tag, handlers that catch only that tag.
- **Alternatives:** engine traps; catching everything.
- **Reason:** traps cannot be caught, and catching everything would also catch `System.exit`. [C1](research/c1-exception-handling.md), [C2](research/c2-explicit-checks.md), [D3](research/d3-built-in-operations.md)

## 7. A depth counter whenever the program could notice a stack overflow (2026-12-23)

- **Choice:** count calls if the student's code has a `finally`, a try-with-resources, or a `catch` that could receive the error. The caller can exclude generated files, such as Leet70's wrapper.
- **Alternatives:** never count and skip those `finally` blocks, as [C3](research/c3-stack-overflow-and-memory.md) suggested; always count.
- **Reason:** output that silently goes missing breaks the first rule of the project. The cost is 0.3 to 0.5 ns per call, only in such programs.

## 8. The library is stored as WebAssembly code with holes (2026-12-23)

- **Choice:** compile the library when Qahwa is built; copy it and fill in numbers for each program. Dense constant tables hold its signatures.
- **Alternatives:** source, checked trees, a startup snapshot, a separate module.
- **Reason:** converting the library is nearly all of today's compile time. Its real size, and holes for calls and inlining, are still being tested; checked trees are the fallback. [E2](research/e2-snapshots.md), [E3](research/e3-precompiled-library.md)

## 9. Follow `javac`, but do not copy its wrong rejections (2026-12-23)

- **Choice:** accept what it accepts and mean what it means. Accept valid programs that it rejects by mistake. Keep a list of the differences.
- **Alternatives:** follow the specification to the letter; copy every bug.
- **Reason:** students' programs are judged against `javac`, and accepting a valid program harms nobody. [A5](research/a5-javac-vs-spec.md)

## 10. The library is stored as compact checked trees; replaces 8 (2026-12-23)

- **Choice:** store checked trees, and write WebAssembly for the reachable methods with the same pass as the student's code.
- **Alternatives:** ready WebAssembly with holes (decision 8); a mix of both.
- **Reason:** 82 real methods take 104 bytes each as ready code and 31 bytes as trees. For the whole library that means about 200 KB against 65 KB, and the budget for everything is 300 KB. Writing out 100 methods costs 0.27 ms in a fresh process, most of it for compiling an emitter that is needed anyway, so ready code for common methods is not worth a second path. [E9](research/e9-library-code-size.md), [E10](research/e10-emitting-from-trees.md)

## 11. A general compiler that needs no special host settings (2026-12-23)

- **Choice:** Qahwa is not built for one site or one Node version. It is tested on Node 22, 24 and 26, and programs run on the host's default stack.
- **Alternatives:** tune for Leet70's setup; ask hosts for a 64 MB stack, as [C3](research/c3-stack-overflow-and-memory.md) suggested.
- **Reason:** Abdullah's decision. The default 4 MB worker stack already reaches 82,392 levels of a small method, within the 46,600 to 123,484 measured for Java.

## 12. The same algorithms as OpenJDK are fine, its code is not (2026-12-23)

- **Choice:** where OpenJDK's algorithm is the best one, or its visible behaviour is what programs rely on, use that algorithm. Write the code ourselves, from papers, documentation and experiments. Its library source stays unopened.
- **Alternatives:** avoid any method that OpenJDK also uses; read its source.
- **Reason:** Abdullah does not want to copy OpenJDK but accepts its solutions where they are best. Its source is under the GPL, and Qahwa has no license yet. The provenance notes in [F8](research/f8-printing-numbers.md) and [F9](research/f9-more-library-behaviour.md) are acceptable.

## 13. The WebAssembly build is optimized for size (2026-12-23)

- **Choice:** `opt-level = "z"` for the compiler's WebAssembly build, then `wasm-opt -Oz`. The native build keeps `"s"`.
- **Alternatives:** `"s"` or `3`; `"s"` with less inlining.
- **Reason:** Node compiles each function when it first runs, so less code also means a faster first compilation, and that is the one a user waits for. A 5 KB program, fresh process, `--liftoff-only`, medians of 15:

  | Setting | Size | First compilation | Later ones |
  |---|---:|---:|---:|
  | `3` | 265 KB | about 3.6 ms (1 KB program) | not measured |
  | `s` | 216 KB (timed without the source positions in panics: 209 KB) | 2.8 ms | 0.17 ms |
  | `s`, less inlining | 191 KB | 2.7 ms | 0.19 ms |
  | `z` | 176 KB | 2.6 ms | 0.30 ms |

  For a 33 KB program `z` is 0.2 ms slower than `s` the first time. Measure again when the checker handles generics, because it will do more work for each program. The sizes are from before the standard sort and maps were replaced, which saved another 9 KB.
- **Measured again (2026-12-25),** with generics, inner classes and the lists. `tools/speed/Main.java`, Node 22, `--liftoff-only`, medians of 21:

  | Setting, then `wasm-opt -Oz` | Size | First compilation | Later ones |
  |---|---:|---:|---:|
  | `2`, less inlining | 568 KB | 8.5 ms | 0.76 ms |
  | `s` | 592 KB | 8.7 ms | 0.79 ms |
  | `s`, less inlining | 528 KB | 8.2 ms | 0.93 ms |
  | `z`, a little more inlining | 460 KB | 7.5 ms | 1.34 ms |
  | `z` | 446 KB | 7.5 ms | 1.58 ms |

  `z` stays: it is the smallest by far and the fastest the first time. Better options for `wasm-opt` (in `tools/web`) take off 6.5 KB more without a change in time. Building Rust's own library from source, with panics that stop at once, made the compiler larger (471 KB), not smaller.

## 14. Null pointer messages name the variables (2026-12-23)

- **Choice:** the text that `javac -g` leads to: `because "node.next" is null`. Variables that the compiler adds itself stay `<local9>`, with Java's numbers.
- **Alternatives:** the text of plain `javac` (`because "<local3>.next" is null`); a shorter message of our own.
- **Reason:** Java prints both, depending on one option, and the names are what helps a student. Tests are recorded with `-g`.

## 15. Error sentences live in the host loader; library text is trimmed when built (2026-12-24)

- **Choice:** the WebAssembly compiler emits error keys; `host/compiler.mjs` maps them to the plain sentences. A build script strips the embedded library's indentation and comments; the comments are in `lib/README.md`.
- **Alternatives:** keep the sentences and library layout in the module, and raise the size limit.
- **Reason:** these save about 7 KB from the module and shorten what every compilation must read, keeping it under the 170 KB limit while adding the review fixes.

## 16. `+` on strings appends in place where it can; replaces the delayed joining of 5 (2026-12-24)

- **Choice:** a string is an array of 16-bit units and a length, and the array may be longer than the string. `a + b` writes `b` behind `a` in the same array if that place is still unused, which is so if it holds 0; otherwise it copies into a new array with half as much room to spare. A `b` that starts with the character 0 is always copied.
- **Alternatives:** a link to the left part and joining at the first read, as planned in 5; plain copying.
- **Reason:** every read of a string stays one simple access, with no check for pending parts, and there is no recursion or loop over parts. Adding one character 1,000 times takes about 27 µs, measured over 20,000 rounds in Node 22; the links took 16 µs and plain copying 175 µs in the experiment of [B4](research/b4-strings.md). A string made by `+` can keep up to half of its size as spare room.

## 17. `Math` gives the results of `StrictMath`, by a translation of fdlibm (2026-12-24)

- **Choice:** the functions without an exact answer (`sin`, `pow`, `exp` and the like) are translated to Java from fdlibm 5.3, from netlib.org. Its notice allows use, change and distribution if the notice stays; it is in `lib/qahwa/Sun.java`.
- **Alternatives:** the host's `Math`, which differs between engines and from Java; own approximations.
- **Reason:** the Java documentation requires these results for `StrictMath` and allows them for `Math`, and they are the same on every machine. The notice has to stay with the source, whatever license Qahwa gets.

## 18. The finished compiler may have 650 KB (2026-12-29)

- **Changed:** Abdullah raised it from 500 to 650 KB on 2026-12-29, after milestone 4 ended with 567 KB and an estimate of 700 to 730 for the finished compiler. The library is therefore planned with about 760 more members instead of 1,500; see [milestone-5.md](milestone-5.md).
- **Before:** Abdullah raised it from 400 to 500 KB on 2026-12-25, after step 10 of milestone 3 showed that the finished compiler will have about 465 KB even with every saving found so far. The savings that are left are made at the end. The rest of this entry is the decision of 2026-12-24.
- **Choice:** 400 KB for the WebAssembly build, uncompressed, with the library and every planned feature. It replaces the 300 KB of the design.
- **Alternatives:** 300 KB with fewer features or with library parts in separate files; 550 KB, which fits the plain estimate of about 515 KB.
- **Reason:** Abdullah's decision after step 9 of milestone 2. The parts have budgets below their estimates, in [milestone-2.md](milestone-2.md).

## 19. One unstable compiler flag for the WebAssembly build (2026-12-24)

- **Choice:** `tools/build` compiles the WebAssembly build with `-Zlocation-detail=none`. Stable Rust accepts that only with `RUSTC_BOOTSTRAP=1`. The code itself uses no unstable feature, and the native build uses no such flag.
- **Alternatives:** keep the positions, which take 20 KB and which our panic handler does not read; write all index operations so that they cannot panic.
- **Reason:** 7% of the compiler for one line. If a later Rust drops the flag, the build still works without it and is only larger.

## 20. The long runs of random programs come at the end of the project (2026-12-27)

- **Choice:** the runs of an hour planned for the end of each milestone are done once, at the end. This includes step 11 of milestone 2 and step 14 of milestone 3. Every step still uses runs of a minute or less, and `tools/check` runs the random programs each time.
- **Alternatives:** an hour after each milestone. It was put off twice already, and later changes make it worthless.
- **Reason:** Abdullah's decision.

## 21. Qahwa stands on its own; Leet70 is one of its users (2026-12-29)

- **Choice:** the milestones are planned for Java programs in general. Milestone 5 is about the everyday library instead of "Leet70's questions", and also brings input (`System.in`, `Scanner`), which Leet70 does not use. Leet70's programs have to work, and a check outside `tools/check` shows it.
- **Alternatives:** the original order, where Leet70's questions decide what comes next.
- **Reason:** Abdullah's decision: the compiler is meant to be used by many things. 22 of Leet70's 25 reference answers work already, and what the others need is everyday Java.

## 22. A program that cannot start is not a wrong program (2026-12-29)

- **Choice:** the compiler can be told which class to start, by the name that `java` takes (`p.C`, `A$In`). If that class does not exist, has no `main` that fits or cannot be created, the result is `cannotStart` with the text that `java` prints, and the caller treats it as a run with status 1. Without a name the first class with a `main` starts. This replaces two texts of the JDK's source launcher (`java Main.java`), which are different from those of `java Main`.
- **Alternatives:** an error with a key like those of `javac`, which `javac` never gives; a module that only prints the text.
- **Reason:** `javac` accepts such a program and only `java` refuses it, so neither "wrong" nor "not supported" is true.

## 23. 500 KB and 7 ms, with the whole of the four libraries (2026-12-30)

- **Changed:** Abdullah set new goals after milestone 6: the finished compiler goes down to 500 KB (512,000 bytes), from the 650 KB of decision 18, and the first compilation of the 5 KB program to 7 ms, from 9. `BigInteger`, `BigDecimal`, `java.util.regex` and `java.time` come in whole, time zones and other calendars too, instead of only their everyday parts.
- **Reason:** Abdullah's decision; an experienced engineer told them that it is very possible.
- **Known at the time:** the compiler has 615,078 bytes and takes 11.4 ms. The four libraries were estimated at 47 to 69 KB without the data of the time zones ([trials](research/f15-library-trials.md)), so about 150 to 170 KB have to be saved elsewhere. Whether that works is not measured yet.
- **Until then** the 650 KB stay as the limit that may not be passed on the way.

## 24. Rarely used code of the compiler is stored densely and interpreted (2026-12-30)

- **Choice:** in the WebAssembly build, code that runs only a few times in an ordinary compilation is stored in a dense form of our own and run by a small interpreter inside the compiler. A tool does that after `wasm-opt`, guided by counts from ordinary programs. The sources and the native build stay as they are. If the interpreter turns out too slow or too large, this is taken back.
- **Alternatives:** only small savings in the sources, which gave 56 KB in milestone 6 and are largely used up; packing the whole module and letting the host unpack it, which would only hide the size and make the start slower; asking hosts for an engine flag, against decision 11.
- **Reason:** nothing else that was measured comes near the 150 KB and 4 ms that decision 23 needs. [F17](research/f17-cold-code.md)

## 25. The data of the time zones comes with the compiler (2026-12-30)

- **Choice:** the rules, ids and names of all zones are stored in the compiler, as JDK 25 has them. They get into a program only if it can ask for a zone.
- **Alternatives:** the host's `Intl`, which costs no bytes; a file of its own that the user provides.
- **Reason:** `Intl` tells only the offset at a moment. It has no standard offsets and no rules, 29 of 604 zones differ from the JDK, and finding the changes of one zone takes about 30 ms. [F16](research/f16-time-zone-data.md)
