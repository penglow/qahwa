# B1. Object layout

Searched: 23 December 2026. Versions: Node 22.24.0 (V8 12.4.254.21) with `--liftoff-only`, wasm-tools 1.264.0, Apple M6 (macOS arm64). Sources read: J2CL `210b470f`, TeaVM `fc0abd2c`, Dart `f9b547fb`, Scala.js `a07fdcfe`, Kotlin `25dd1a83`.

## Question

How should a class become a WasmGC type: fields, method table, interface tables, class information and identity hash?

## Short answer

One struct per class, extending its superclass's struct. The header is two `i32` fields: an immutable **class id** and a mutable **identity hash**. There are no table references in the object. Everything else about a class (methods, interfaces, name, superclass) is found from the class id in shared tables.

This is the smallest header that supports everything, 8 bytes, and the class id is what makes the fast calls and type tests in [B2](b2-interface-calls-and-type-tests.md) possible.

## Evidence

**Memory.** [measured] Heap bytes retained per object, one million objects, after a full collection. Repeat: `mise x node@22 -- node --liftoff-only --expose-gc experiments/objects/memory.mjs`.

| Header | No fields | One `int` | One reference |
|---|---:|---:|---:|
| None | 16 | not run | not run |
| Class id | 24 | 24 | 32 |
| **Class id + hash** | **24** | **32** | **32** |
| Method table reference | 24 | not run | not run |
| Method table reference + hash | 32 | 32 | 40 |
| Three references + hash (Kotlin's shape) | 48 | not run | not run |

- [measured] V8 itself uses 16 bytes per object, a reference takes 8 bytes in this Node build, and sizes round up to 8.
- [measured] So the hash is free when the class has an even number of 4-byte fields, and costs 8 bytes otherwise. Dropping it would save 8 bytes on, for example, a class with one `int`.

**Allocation time.** [measured] Raw ns per iteration including the loop and one store to a global, median (minimum), 27 samples over 3 processes. The machine was busy, so compare the minimums. Repeat: `mise x node@22 -- node experiments/objects/run.mjs objects`.

| Header | 0 `int` fields | 2 `int` fields | 6 `int` fields |
|---|---:|---:|---:|
| None | 3.00 (2.71) | 4.13 (3.37) | 5.71 (4.86) |
| **Class id + hash** | **3.57 (2.94)** | **4.69 (3.73)** | **6.59 (5.07)** |
| Method table reference | 3.94 (3.11) | 3.98 (3.78) | 5.58 (5.22) |
| Method table reference + hash | 3.59 (3.27) | 4.54 (3.92) | 6.18 (5.46) |
| Three references + hash | 4.50 (4.16) | 5.22 (4.82) | 7.24 (6.35) |

- [measured] By minimum, class id + hash costs 0.2 to 0.4 ns over no header. Three references + hash cost 1.3 to 1.5 ns. The medians are too noisy to rank the middle rows.

**Startup of the tables.** [measured] Extra instantiation time over the same module without tables, one process, 15 fresh modules, median. Repeat: `tools/bench mise x node@22 -- node --liftoff-only experiments/objects/startup.mjs`.

| Classes × slots | One shared function table | One method table struct per class |
|---|---:|---:|
| 50 × 10 | 0.015 ms, 653 bytes | 0.010 ms, 2,101 bytes |
| 200 × 20 | 0.083 ms, 5,904 bytes | 0.057 ms, 16,326 bytes |
| 500 × 40 | 0.421 ms, 29,908 bytes | 0.271 ms, 76,528 bytes |

- [measured] The shared table fills a little more slowly (about 20 ns per entry) but is 2.5 to 3 times smaller in the module. Compile time was also slightly lower or equal within noise. At the size of a student program both are far below a millisecond.

## Where the frontier is

- [read] Dart's object header is exactly this: class id, then identity hash, then fields (`pkg/dart2wasm/lib/class_info.dart`, `FieldIndex`). **Match.**
- [read] The custom descriptors proposal would move the class information into V8's own per-object word, giving a header of zero bytes. Scala.js already has a mode that omits the method table field (`ClassEmitter.scala`, `useCustomDescriptors`). It is not usable in Node 22 without flags; see [F7](f7-new-wasm-features.md). **Skip for now.**

## Who chose differently

| Compiler | Header | Reason or effect |
|---|---|---|
| J2CL [read, [H1](h1-j2cl.md)] | Method table, interface table, hash | Binaryen later merges the two tables. We have no such pass |
| Kotlin [read, `BodyGenerator.kt`, `ANY_RTTI_FIELD_ID`] | Method table, interface table, type information, hash | Separately compiled parts. The largest header of those studied |
| TeaVM [read, `WasmGCClassGenerator.addSystemFields`] | Method table, and one `eq` reference for the monitor | No hash field was seen among the system fields; where it keeps the hash was not traced |
| Scala.js [read, `ClassEmitter.scala`] | Method table, hash | The hash is omitted when JavaScript is present, since a JavaScript `WeakMap` can hold it |

## What it means for Qahwa

1. **Header:** `(field $cid i32) (field $hash (mut i32))` on `Object`, inherited by every struct. Fields follow, superclass first. This order is forced by WasmGC subtyping.
2. **Keep the hash field always.** It makes the layout of library classes fixed, so precompiled library code ([E3](e3-precompiled-library.md)) does not depend on whether the program asks for a hash. The value 0 means "not assigned yet"; assign from a counter or a simple generator on first use. Java does not specify the values.
3. **Mark classes without subclasses `final`** in the Wasm type. V8 then tests them with one pointer comparison. The whole program is known, so this applies to every leaf class, not only those the user marked `final`. Precompiled bodies are unaffected because only the type section changes.
4. **Class ids** are given to concrete classes only, in depth-first order of the class tree, siblings with the same interfaces next to each other. Every class subtree is then one range. B2 depends on this.
5. **Class data** (name for `getClass().getName()` and `ClassCastException` messages, superclass) lives in tables indexed by class id. Emit it only if the program can reach it.
6. **Strings, boxes and arrays** start with the same header, because each can be stored in an `Object` variable. Every array type the program can create gets its own class id. The details belong to B3 and B4.
7. **Interfaces have no Wasm type.** A variable of interface type is `(ref null $Object)`.
8. **Static fields** are plain mutable globals.

```wat
(type $Object (sub (struct (field $cid i32) (field $hash (mut i32)))))
(type $Shape  (sub $Object (struct (field $cid i32) (field $hash (mut i32)) (field $name (mut (ref null $String))))))
(type $Circle (sub final $Shape (struct (field $cid i32) (field $hash (mut i32)) (field $name (mut (ref null $String)))
                                        (field $r (mut f64)))))
```

## Still unknown

- Whether `synchronized` needs per-object state. With one thread, entering a lock never waits, but `wait`, `notify` and `IllegalMonitorStateException` can observe a lock count. No header space is reserved. Decide from the list of supported features.
- Garbage collection time for the different headers. Only retained size and allocation were measured. References in the header give the collector more to trace [guessed]. Measure with a program that keeps many small nodes alive.
- Peak heap on real student programs, where 8 bytes per object may or may not matter.
