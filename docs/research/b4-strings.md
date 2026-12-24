# B4. Strings

Searched and measured: 2026-12-23. Versions: Node 22.24.0 (V8 12.4.254.21-node.57) with `--liftoff-only`, also Node 24.23.0 and 26.14.0 for support, wasm-tools 1.264.0, Temurin 25.0.5.1+2-LTS, Apple M6. Sources read: Kotlin `25dd1a8`, Scala.js `a07fdcf`, J2CL `210b470`, TeaVM `fc0abd2`.

## Question

What should a `String` be: our own array of 16-bit units, 8-bit plus 16-bit arrays, or the host's strings through JS String Builtins?

## Short answer

Our own object around an `i16` WasmGC array, with a cached hash. Make `+` delay its copy by keeping a link to the left string, and join the pieces when the text is first read. That gives appends as fast as JavaScript's strings, keeps `charAt` and `hashCode` fast under Liftoff, and needs no host.

## Evidence

Raw ns per operation, median (minimum) of 21 samples in 3 processes, on a busy machine. ASCII text. "Units" is the length of each input. Every operation was first checked against JavaScript. Repeat: `mise x node@22 -- node experiments/objects/strings-arrays.mjs` ([results](../../experiments/objects/results/strings-arrays-liftoff.txt)); add `APPENDS=10000` for the long append loop. It takes the `tools/bench` lock itself.

[measured]

| Operation | i16, copy at once | i16, delayed concat | i8 and i16 | JS builtins |
|---|---:|---:|---:|---:|
| `charAt`, one unit | 1.87 (1.82) | 3.23 (3.08) | 2.03 (2.00) | 4.73 (4.60) |
| `hashCode`, 256 units | 224 (220) | 231 (221) | 219 (218) | 950 (925) |
| `equals`, 16 units, equal | 15.7 (15.4) | 19.6 (18.6) | 16.2 (15.5) | 6.7 (6.5) |
| `equals`, 256 units, equal | 222 (214) | 233 (216) | 218 (214) | 12.3 (10.6) |
| `a + b`, 256 units each | 182 (171) | 6.9 (6.6) | 161 (158) | 8.9 (8.5) |
| `a + b`, then `hashCode` | 676 (646) | 679 (634) | 612 (595) | 2,298 (2,177) |
| Build by `char`, `toString`, 256 | 238 (233) | 239 (234) | 521 (499) | 191 (181) |
| Copy to bytes for output, 256 | 498 (476) | 828 (800) | 542 (513) | 1,307 (1,268) |
| `s = s + c`, 1,000 times | 174,729 (170,724) | 16,428 (14,686) | 157,945 (155,305) | 15,273 (14,381) |
| `s = s + c`, 10,000 times | 14.4 ms (13.4) | 0.165 ms (0.142) | 12.7 ms (12.3) | 0.154 ms (0.141) |

- JS strings win at `equals` and `+`. They lose about 2.5 times on `charAt` and 4 times on `hashCode`, because every unit is a call.
- The delayed version is slower at `charAt` and output only because this test calls a helper for every unit. An inline null check, and library loops that fetch the array once, should recover most of it [guessed].
- The "i8 and i16" column is a partial prototype: only the Latin-1 path of `hashCode`, `equals` and `+` was written. Its slower "build" row includes narrowing from a 16-bit buffer.
- [measured] A second harness with non-Latin-1 text, a surrogate pair and a lone surrogate agrees: `charAt` 2.01 against 4.85 ns, and `+` 30 against 11 ns, at 8 units. It also turned an i16 array into a host string in 29.1 (24.0) ns for 64 units. Repeat: `mise x node@22 -- node experiments/objects/run.mjs strings` ([results](../../experiments/objects/results/strings-liftoff.txt)).

**Literals** [measured], 16 ASCII units each

| Encoding | Create one, ns | Module with 100 lazy literals |
|---|---:|---:|
| `array.new_fixed` | 6.46 (6.08) | 7,230 bytes |
| `array.new_data`, 16-bit data | 13.87 (13.42) | 6,138 bytes |
| Bytes in memory, widened by a function | 23.16 (22.36) | 4,353 bytes (widening function is only a stub) |

**What Java requires**

- [read] Equal string constants are the same object. [JLS 25 §3.10.5](https://docs.oracle.com/javase/specs/jls/se25/html/jls-3.html#jls-3.10.5). `+` makes a new string unless the expression is constant, and an implementation may do several `+` in one step. [§15.18.1](https://docs.oracle.com/javase/specs/jls/se25/html/jls-15.html#jls-15.18.1).
- [measured] The JDK agrees: `final String a = "a"; a + "b" == "ab"` is true and false without `final`; `charAt(-1)` throws; lone surrogates survive; the hash covers 16-bit units. Repeat: `mise x java@temurin-25 -- java -Djava.io.tmpdir="$PWD/.tools/objects" experiments/objects/ObjectSemantics.java`.

**Host support**

- [measured] Node 22, 24 and 26 all accept `{ builtins: ["js-string"] }` with no flag. Without the option the import fails. Repeat with each version: `mise x node@22 -- node --liftoff-only experiments/objects/builtin-support.mjs`.
- [read, search excerpt only] Wasmtime does not ship these builtins; an embedder would have to write them. [Zulip archive](https://bytecodealliance.github.io/zulip-archive/stream/217126-wasmtime/topic/stringref.20implementation.20in.20WasmTime.html).

## Where the frontier is

- [read] Kotlin has both: JS strings in the browser build and, for WASI, a 16-bit array with a `leftIfInSum` link that is joined on first use (`libraries/stdlib/wasm/{js,wasi}/builtins/kotlin/String.kt`). Scala.js does the same in its build without JavaScript, so that repeated appends stay linear. [Notes, "Strings"](https://github.com/scala-js/scala-js/blob/a07fdcfe7eeccb115e117ac8203e0c6e1167c63b/linker/shared/src/main/scala/org/scalajs/linker/backend/wasmemitter/README.md).
- [read] TeaVM fills a `char[]` for each literal from compact encoded bytes in the module (`WasmGCSupport.nextCharArray`).
- We found no published comparison of these layouts under `--liftoff-only`. **Match** the delayed design; no need to go beyond it now.

## Who chose differently

- [read] J2CL and Kotlin's browser build use host strings. They target browsers with an optimizing compiler, where V8 can inline the builtins. We run each program once in Liftoff.
- [read, search excerpt only] The JDK uses bytes plus a flag to halve memory for Latin-1 text. [JEP 254](https://openjdk.org/jeps/254). Our programs are short-lived, speed was about equal, and every string routine would need two paths. Skip it.

## What it means for Qahwa

1. `String` = header, cached hash, 16-bit data, length, and a mutable `left` link that is usually null.
2. Reach the data only through one compiler-known operation that joins if `left` is set. Library loops call it once, then read the array. The join must be a loop, not recursion, or long chains overflow the stack.
3. Compile `a + b + c` as one operation with one result. Fold constant expressions at compile time.
4. Fix `equals` in the library: same object, then length, then cached hashes if both exist, then units.
5. Literals: bytes in the module, widened on first use, one global per distinct constant so that `==` works. Text outside Latin-1 needs a second form that keeps lone surrogates.
6. Print by writing bytes into memory. Keep JS strings at the host boundary only.

## Still unknown

- Cost of `charAt` with the null check inlined. Measure it when the emitter exists; if it stays near 3 ns, hoist the array out of loops.
- Whether very short results should be copied at once. At 16 units, `a + b` followed by a read is a little slower when delayed: 64.7 (61.2) against 56.6 (55.3) ns.
- Memory kept alive by long unjoined chains, and garbage collection cost with many live strings.
- `s = c + s` still copies each time. Not measured.
- The fastest way to send output to the host; that belongs to I2.
