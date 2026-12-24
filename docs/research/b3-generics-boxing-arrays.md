# B3. Generics, boxing and arrays

Searched and measured: 2026-12-23. Versions: Node 22.24.0 (V8 12.4.254.21-node.57) with `--liftoff-only`, wasm-tools 1.264.0, Temurin 25.0.5.1+2-LTS, Apple M6. Sources read: TeaVM `fc0abd2`, Scala.js `a07fdcf`. J2CL facts come from [H1](h1-j2cl.md).

## Question

How should erased generics, bridge methods, boxing and covariant arrays be represented?

## Short answer

- **Generics:** erase them. Store a `T` as its erased bound and cast where the caller needs the real type.
- **Bridges:** emit one only when a parameter type narrows. A narrower return type needs none, because WasmGC function types allow it.
- **Boxing:** real objects, with one shared cache for -128 to 127. No `i31ref`.
- **Arrays:** every Java array is an object (header, element type, WasmGC array). All reference arrays share one storage type. Check each reference store unless the compiler can prove it safe.

## Evidence

Timings are raw ns per loop iteration, median (minimum) of 21 samples in 3 processes. The machine was busy. An empty loop costs 0.51 (0.51). Repeat: `mise x node@22 -- node experiments/objects/strings-arrays.mjs` ([results](../../experiments/objects/results/strings-arrays-liftoff.txt)). It checks every result before timing and takes the `tools/bench` lock itself.

**Generics and bridges**

- [read] The erasure of a type variable is the erasure of its leftmost bound. [JLS 25 §4.6](https://docs.oracle.com/javase/specs/jls/se25/html/jls-4.html#jls-4.6).
- [read] If an argument is not an instance of the erased parameter type of the method that runs, the call throws `ClassCastException`. [JLS 25 §15.12.4.5](https://docs.oracle.com/javase/specs/jls/se25/html/jls-15.html#jls-15.12.4.5).
- [measured] On the JDK, `raw.put(42)` on a `Sink<String>` throws `ClassCastException` before the body runs. `(T[]) new Object[2]` succeeds and fails only when a caller reads it as `String[]`. A generic varargs array built inside another generic method is an `Object[]`. Repeat: `mise x java@temurin-25 -- java -Djava.io.tmpdir="$PWD/.tools/objects" experiments/objects/ObjectSemantics.java`.
- [measured] **Bridges are visible in stack traces.** An exception inside `compareTo(Item)`, called through `Comparable`, prints two `compareTo` frames: the real line, then the line where the class is declared. A wrong argument prints only the second. Repeat: `mise x java@temurin-25 -- java -Djava.io.tmpdir="$PWD/.tools/objects" experiments/objects/BridgeTrace.java`.
- [measured] In WasmGC, a function with a narrower **return** type validates in the parent's slot and runs through `call_ref`. A narrower **parameter** is rejected. Repeat: `mise x node@22 -- node --liftoff-only experiments/objects/bridges.mjs`.

**Boxing**

- [read] Boxing a constant `boolean`, `byte`, `char` up to 127, or integer from -128 to 127 must give the same object each time. [JLS 25 §5.1.7](https://docs.oracle.com/javase/specs/jls/se25/html/jls-5.html#jls-5.1.7).
- [measured] On the JDK the same holds for values that are not constants, in `Integer`, `Long`, `Short` and `Character`. 128 and -129 give two different objects (`ObjectSemantics.java`).

| Operation | ns, median (min) |
|---|---:|
| Box: always allocate | 3.65 (3.47) |
| Box: `valueOf` call, in the cache | 1.91 (1.73) |
| Box: `valueOf` call, not in the cache | 4.54 (4.35) |
| Box: `i31ref` | 0.50 (0.48) |
| Read from `T[]`, `ref.cast`, unbox | 1.09 (1.06) |
| Same with `i31ref` and a fallback object | 0.90 (0.89) |

**Arrays**

- [read] A store into a reference array is checked at run time and throws `ArrayStoreException`. [JLS 25 §10.5](https://docs.oracle.com/javase/specs/jls/se25/html/jls-10.html#jls-10.5).
- [measured] On the JDK the index is checked before the element type. Storing `null` always passes. Interface element types are checked (`Comparable[]` holding an `Integer[]`). `one[0] += "x"` on an `Integer[]` fails too. `System.arraycopy` keeps the elements copied before the bad one.
- [measured] Messages: a store gives `java.lang.ArrayStoreException: java.lang.String`, the class of the value. `arraycopy` has longer messages of its own; run the file to see them.

| Operation | ns, median (min) |
|---|---:|
| `int[]` read, bare WasmGC array | 0.64 (0.61) |
| `int[]` read through a wrapper object | 0.70 (0.69) |
| Reference read, no cast | 0.84 (0.82) |
| Reference read with `ref.cast` and a field read | 1.07 (1.04) |
| Reference store, no element check | 0.71 (0.68) |
| Reference store, class id range check inline | 1.54 (1.48) |
| Reference store, same check in a shared function | 2.11 (1.97) |

**`array.copy` copies the right length** [measured]

| Units (16-bit) | 0 | 8 | 64 | 256 | 1,024 | 4,096 | 16,384 |
|---|---:|---:|---:|---:|---:|---:|---:|
| Median ns | 1.36 | 7.54 | 9.27 | 14.90 | 35.51 | 140.11 | 482.38 |
| Minimum ns | 1.26 | 6.98 | 8.41 | 14.26 | 34.91 | 135.30 | 470.66 |

- Every destination unit was checked, including those outside the range. The call costs about 6 ns, then the time grows with length. Offsets of 3 and 2 made no difference.
- The early trial (8 ns for 1,024 units) is wrong; do not use it. The same generator now copies all 1,024 units in 35.5 ns: `tools/bench mise x node@22 -- node --liftoff-only experiments/objects/old-copy-check.mjs`. The generator file is newer than that trial's results, so an earlier version probably produced them [guessed].
- An element loop takes 1,373 (940) ns for 1,024 units ([results](../../experiments/objects/results/copy-liftoff.txt)). At 8 units the two are about equal.

## Where the frontier is

- [read] Scala.js wraps each array in a struct and uses one struct type for all reference arrays, with `anyref` storage. Its notes call this the only workable encoding given covariance. [Notes, "Arrays"](https://github.com/scala-js/scala-js/blob/a07fdcfe7eeccb115e117ac8203e0c6e1167c63b/linker/shared/src/main/scala/org/scalajs/linker/backend/wasmemitter/README.md).
- [read] TeaVM also keeps the data in a field of an array object (`WasmGCClassGenerator.java`, `ARRAY_DATA_FIELD_OFFSET`). J2CL does the same but records no element type, so it has no `ArrayStoreException` and gets `instanceof String[]` wrong.
- Searching TeaVM's compiler core for `ArrayStoreException` found nothing. Its class library was not in the checkout, so this does not prove the check is missing.
- **Match** the wrapper. **Beat** J2CL, and possibly TeaVM, on correct stores.

## Who chose differently

- Direct WasmGC arrays save about 0.06 ns per read here. But an array is an `Object` with a class, an identity hash and `clone()`, and a WasmGC array cannot be a subtype of our object struct. Every use of `Object` would need an extra test.
- `i31ref` boxes are faster. But `==` would be true for equal values above 127, where the JDK gives `false`. Students are taught this case.

## What it means for Qahwa

1. Array object: normal header, immutable element type, immutable reference to the data. One struct per primitive kind and one for all references. Keep `boolean[]` and `byte[]`, and `char[]` and `short[]`, as different Java classes.
2. Because the data reference never changes, a loop may load it once into a local.
3. Store order: evaluate array, index and value; then null check, bounds check, element check, store.
4. Skip the element check when the value is `null`, when the array was created in this method with a known type, or when the static element type is a final class (`String[]`, `Integer[]`). Otherwise test the element type inline and leave the failure to a cold path. Interface and array element types need the general type test from B2.
5. `System.arraycopy`: use `array.copy` when the source's element type fits the destination. Otherwise go element by element, so a failure leaves the partial result Java requires.
6. Emit bridges for narrower parameters. Give them the class's line number so that stack traces match.
7. One `valueOf` per box type, called by compiled code and library alike. Reserve direct allocation for `new Integer(...)`.

## Still unknown

- Cost of the element check for interface element types. Measure it with the B2 type test that is chosen.
- How many store checks can be removed in real student programs. Count them once the compiler runs.
- Whether filling the 256 entries at startup or on first use is better. At about 4 ns per box, filling should take around 1 µs [guessed].
- Behavior under real garbage collection pressure. These loops keep almost nothing alive.
