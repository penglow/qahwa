# B2 and F5. Method calls, interface calls and type tests

Searched: 23 December 2026. Versions: Node 22.24.0 (V8 12.4.254.21) and Node 26.14.0 (V8 14.6.202.34), both `--liftoff-only`; wasm-tools 1.264.0; Temurin 25; Apple M6 (macOS arm64). Source revisions are in [B1](b1-object-layout.md).

## Question

What is the fastest correct way to call an overridden or interface method, and to do `instanceof` and casts on classes and interfaces, when Liftoff is the only compiler that runs?

## Short answer

- **One possible target:** call it directly.
- **2 to 4 possible targets:** compare the class id and call directly.
- **More:** one shared function table for the whole program, indexed by *class id + a constant for the method*. Interface methods and class methods use the same table and cost the same.
- **`instanceof` and casts to a class:** `ref.test` and `br_on_cast_fail`.
- **`instanceof` and casts to an interface:** compare the class id with up to three ranges, otherwise look up one byte in a table.

No method tables, interface tables, hashing or caches.

## Evidence: calls

[measured] Raw ns per call including the loop and loading the receiver, median (minimum), 27 samples over 3 processes. *k* is the number of different classes among 64 receivers in a scrambled fixed order. Every case is checked against expected results first. The machine was busy, so prefer the minimums. Repeat: `mise x node@22 -- node experiments/objects/run.mjs dispatch`, and the same with `NODE_MAJOR=26`.

| Node 22 | k=1 | k=2 | k=4 | k=16 |
|---|---:|---:|---:|---:|
| Direct call | 2.13 (1.68) | | | |
| Class id comparisons, direct calls | 2.29 (2.01) | 2.53 (1.94) | 2.83 (2.46) | 4.42 (4.27) |
| Class id `br_table`, direct calls | 2.46 (1.79) | 2.55 (2.14) | 3.02 (2.55) | 3.55 (3.10) |
| **Shared table, class id + constant** | **3.04 (2.48)** | **3.27 (2.51)** | **3.11 (2.51)** | **3.24 (2.54)** |
| Perfect hashing | 3.70 (2.86) | 3.93 (2.95) | 3.53 (3.02) | 3.98 (3.05) |
| Class method table, `call_ref` | 3.90 (3.08) | 5.10 (3.87) | 5.38 (4.76) | 4.84 (4.29) |
| Interface slot + cast, `call_ref` (J2CL, Scala.js) | 4.56 (3.53) | 5.68 (4.20) | 6.04 (4.58) | 5.55 (4.55) |
| Method table cast (one-slot model of TeaVM) | 4.74 (3.63) | 5.74 (4.31) | 5.94 (4.54) | 5.39 (4.41) |
| Linear search of interfaces | 11.96 (8.18) | 11.87 (8.98) | 12.25 (9.54) | 13.16 (9.84) |

- [measured] An interface call through the shared table takes about 2.5 ns at minimum, against 3.5 to 4.6 ns for interface slots and 8 to 10 ns for a search.
- [read] The reason `call_ref` is slow here: Liftoff in V8 12.4 treats every GC module as collecting inlining feedback, so each `call_ref` first calls a built-in function (`CallRefIC`) that records the target. This happens even when no optimizing compiler will ever use it. `call_indirect` has no such step; it compares one signature number (`src/wasm/baseline/liftoff-compiler.cc`, `inlining_enabled`, `CallRefImpl`, `CallIndirectImpl`).
- [read] That signature check is one comparison only if the function type is `final`. A non-final type takes a longer path when the numbers differ. Declare all method types final.

| Node 26 | k=1 | k=2 | k=4 | k=16 |
|---|---:|---:|---:|---:|
| Direct call | 1.95 (1.74) | | | |
| Class id comparisons, direct calls | 2.24 (1.93) | 2.32 (1.98) | 2.57 (2.39) | 4.39 (4.18) |
| Class id `br_table`, direct calls | 2.12 (1.85) | 2.46 (2.11) | 2.56 (2.24) | 3.59 (2.90) |
| **Shared table, class id + constant** | **3.51 (3.17)** | **6.61 (4.50)** | **5.13 (4.60)** | **5.61 (4.97)** |
| Class method table, `call_ref` | 3.23 (2.97) | 4.93 (4.30) | 5.22 (4.61) | 5.67 (5.05) |
| Interface slot + cast, `call_ref` | 3.59 (3.35) | 5.08 (4.68) | 5.64 (4.91) | 5.98 (5.32) |

- [measured] **The table's advantage is specific to Node 22.** In Node 26 it is level with method tables. Class id comparisons with direct calls stay clearly ahead in both versions. So the choice does not become a mistake after an upgrade, but it stops being a win.
- [measured] If the called method must first cast its receiver to its own class, the shared table call goes from 2.51 to 2.77 ns at minimum (k=4, Node 22).

**Is one table small enough?** [measured] Shape of the real JDK's classes, read by reflection. Repeat: `mise x java@temurin-25 -- java experiments/objects/HierarchyShape.java`.

| | `java.util`, `.function` | plus `lang`, `stream`, `io`, `math` |
|---|---:|---:|
| Concrete classes | 426 | 1,158 |
| Methods with two or more targets | 334 | 815 |
| Table length after packing | 8,692 (86% full) | 18,941 (97% full) |
| Entries if every class had a full method table | 11,823 | 34,128 |
| Interfaces needing 1 / 2 or 3 / more ranges of class ids | 22 / 18 / 17 | 59 / 30 / 42 |

- Packing took 16 and 23 ms in a cold JVM using the simplest method. This is an upper bound on the data, since a program keeps only reachable classes and called methods. Rust time was not measured.

## Evidence: type tests

[measured] Node 22, mixed hits and misses. The loop and receiver load alone take 0.80 (0.68) ns. Repeat: `run.mjs objects`.

| Class | ns | Interface | ns |
|---|---:|---|---:|
| **`ref.test`, class with subclasses** | 1.30 (1.09) | **One range** | 0.91 (0.82) |
| **`ref.test`, final class** | 1.03 (0.98) | **3 ranges** | 1.24 (1.04) |
| Class id range | 0.87 (0.81) | 8 ranges | 1.72 (1.55) |
| Null check, then class id range | 1.05 (0.95) | **Byte table in linear memory** | 1.04 (0.98) |
| List of ancestors by depth | 1.07 (1.00) | Byte table in a GC array | 1.29 (1.20) |
| | | Bits in a constant (64 classes at most) | 0.95 (0.80) |
| | | Interface slot + `ref.test` (J2CL) | 1.31 (1.19) |
| | | Hashed lookup (JDK's method) | 1.51 (1.23) |
| | | Linear search (Kotlin) | 4.46 (4.20) |

- [measured] A checked cast to a class followed by a field read: `br_on_cast` 2.48 (2.24) ns, `ref.test` then `ref.cast` 2.58 (2.44) ns, including a call and a null test. Interface casts: 2.02 (1.92) by range, 2.24 (2.17) by slot. Exact, subclass, wrong class and null inputs were all checked, with the failure thrown and caught. Repeat: `run.mjs casts`.
- [measured] All the good methods lie within about 0.4 ns of each other. Code size and simplicity should decide among them. Only linear search is a mistake.

## Where the frontier is

- [read] Shared tables packed by "row displacement" go back to [Driesen and Hölzle, OOPSLA 1995](https://bibtex.github.io/OOPSLA-1995-DriesenH.html), whose abstract also recommends renumbering the classes. Dart's WebAssembly compiler uses this design (`dispatch_table.dart`), and its team reports packing going from 49% to 99% full after renumbering ([H2](h2-other-java-to-wasm.md)). **Match.**
- [read] [Perfect hashing](https://hal-lirmm.ccsd.cnrs.fr/lirmm-00228321) (Ducournau, 2008) gives constant-time tests and interface calls while classes are still being loaded. We know all classes in advance, so we would pay for a freedom we do not use. **Skip.**
- [read] The JDK's 2024 change replaced a linear search with a 64-way hash, a bitmap and a population count ([pull request 18309](https://github.com/openjdk/jdk/pull/18309)). It solves the same open-world problem. **Skip.**
- We found no published comparison of these designs under Liftoff alone. The table above may be the first, for one machine and one call shape.

## Who chose differently

- [read] J2CL and Scala.js give interfaces shared slots, so that unrelated interfaces reuse a slot (`ItableAllocator.java`; `Preprocessor.scala`, `computeItableBuckets`). TeaVM casts the class's method table. All use `call_ref`, which V8's optimizing compiler can inline. Our programs never reach that compiler.
- [read] Kotlin searches a list of interfaces, with fixed slots for common ones and for function types (`DeclarationGenerator.kt`).
- [read] Dart tests interfaces by class id ranges, trying them in order up to three and by binary search above that (`code_generator.dart`, `classIdSearch`).

## What it means for Qahwa

1. **Number the classes** after reachability: concrete classes only, depth first, siblings with equal interface sets adjacent. Lambdas of one interface become neighbours, so their rows pack tightly.
2. **For each call, count the targets** that reachable, instantiated classes give it. Zero: only the null check remains. One: direct call. Two to four: comparisons on the class id, with the last target as the `else`. Above that: `call_indirect` with *class id + offset*.
3. **Pack the table** by placing the widest rows first at the first offset where they fit. Rows exist only for methods called with five or more targets, so for most programs the table should be tiny [guessed].
4. **Receiver types.** All targets of one selector share one `final` function type, whose receiver is the class that declares it, or `Object` for an interface. A target casts its receiver once on entry, and only if it is called this way. A method called only directly takes its own class and needs no cast. Bridge methods are separate selectors.
5. **Null.** Reading the class id is where a null receiver shows up. Test before it, as in [C2](c2-explicit-checks.md), unless the receiver is known not to be null.
6. **Classes:** `ref.test` for `instanceof` (null gives false without extra code). For casts, `br_on_cast_fail` to a cold exit that throws `ClassCastException`, with null allowed through; [C2](c2-explicit-checks.md) measured 0.22 ns for that form. This also gives the typed reference needed for field access.
7. **Interfaces:** up to three ranges inline; otherwise one byte per class in a table, in linear memory if the module has one, else in a GC array. `instanceof` needs a null test first; a cast lets null pass. The value itself is unchanged, since interface variables are `Object`.
8. **Relocation.** Class ids, table offsets and ranges are known only when the program is linked. Precompiled library code must leave fixed-width holes for them. A call whose number of targets depends on the program changes shape, so [E3](e3-precompiled-library.md) must choose between the table form with a hole and generating that body per program.
9. **Hide the choice behind one function** in the code generator ("call selector S on this receiver"). If Leet70 moves to Node 26, measure again.

## Still unknown

- Behaviour in cold code. Each case ran a warm loop with one call site. Real programs have many sites and run each a few times.
- Where comparisons stop paying. At k=4 they are level with the table at minimum in Node 22 (2.46 against 2.51 ns) and well ahead in Node 26. The limit of four is therefore a safe start, not a tuned value; their code size also grows with every target.
- How many targets calls have in real student programs. Count them once reachability works.
- Casts to array types, which need the element type. That is B3.
