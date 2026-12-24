# C4. Stack traces and line numbers

Researched and measured 2026-12-23. Node 22.24.0, V8 12.4.254.21-node.57, `--liftoff-only`, Apple M6; busy machine. [Experiment](../../experiments/failures/README.md).

## Question

How will stack traces and line numbers work, what do they cost, and what do Leet70 users need to see?

## Short answer

Use a side table. V8 already reports the function index and exact byte offset of every Wasm frame in `Error.stack`. Qahwa emits a table from offset to Java method and line, and the host formats a trace only when one is printed. Running code pays nothing; creating a `Throwable` pays 1 to 8 µs. Do not keep a shadow stack.

## Evidence

**V8 gives usable offsets** [measured] (`tools/bench mise x node@22 -- node --liftoff-only experiments/failures/c4-stacks.mjs`)

- A frame reads `at wasm://wasm/b92a13fa:wasm-function[1]:0x49`. The offset counts from the start of the module.
- With `wasm-tools print --print-offsets`, `0x49` is the `struct.get` that trapped on null, `0x5a` the `i32.div_s` that divided by zero, and the caller frames `0x75` and `0x70` are the two `call` instructions. So each offset names one instruction, under Liftoff, with a stripped module.
- A JS `Error` created by a host import carries the same Wasm frames.

**Cost of capturing** [measured] (same script; 7 rounds; microseconds, median / min)

| `stackTraceLimit`, Java depth | Capture | Capture and format | Frames |
|---|---:|---:|---:|
| 10, 5 | 1.9 / 1.6 | 5.1 / 4.5 | 10 |
| 10, 1000 | 7.4 / 6.8 | 9.4 / 8.6 | 10 |
| unlimited, 50 | 4.1 / 3.8 | 15.4 / 14.3 | 57 |
| unlimited, 1000 | 56 / 54 | 225 / 223 | 1007 |

For comparison, throwing and catching without a trace takes about 0.09 µs, and an earlier run measured about 3 µs with a host `Error` ([C1](c1-exception-handling.md)). Depth 50 with limit 10 came out cheaper than depth 5 (1.1 µs), which is noise or warm-up; treat small differences as unknown.

**Cost of a shadow stack** [measured] (`experiments/failures/c3-depth.mjs`) A depth counter and one line store per frame took 6.53 ns a call against 6.29 (min), about 4%. That is the floor. A real shadow stack also stores the line before every call and every operation that can throw, adds code to each, and must restore the depth in each handler. It pays this on every run, including the ones that never fail.

**What Java does** [read] The trace is filled in when the throwable is constructed, not when it is thrown, and a rethrow keeps it ([`Throwable.fillInStackTrace`](https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/lang/Throwable.html#fillInStackTrace())). [measured] The JDK fixture in `experiments/initialization/` saw the same frames after a throw and a rethrow. A stack overflow reported 1,024 frames (`experiments/failures/Depth.java`).

**What Leet70 users see today** [read, `leet70/src/server/evaluation/program-tests.ts`, `code-runner/run-program.mjs`]

- The generated `main` catches `Throwable`, prints `System.err.println(error)` and rethrows. So the user sees the class and message, and no line numbers.
- Additions are placed on existing lines of the answer file, so its line numbers are the ones the user sees.
- The shown result is stdout, stderr and the host's reason joined and cut to 1,000 characters.

## Where the frontier is

[read] V8 documents `Error.stack` and `stackTraceLimit` (default 10) as its own, non-standard API ([V8 stack trace API](https://v8.dev/docs/stack-trace-api)). The Wasm JS API specification's frame format, `wasm-function[index]:0xoffset`, is in its [Web API specification, Conventions](https://webassembly.github.io/spec/web-api/#conventions). A side table keyed on it is what DWARF and source maps do for Wasm debuggers.

## Who chose differently

[read] Leet70's TeaVM host offers its `takeStackTrace` import an empty frame list (`code-runner/java-host.mjs`), so compiled programs get no frames there.

## What it means for Qahwa

1. **Side table** in a custom section: for each call and trapping instruction, offset → (method, line). Also function index → class and method name. Sort by offset and delta-encode. The host reads it only when it formats a trace.
2. **Capture at construction:** `fillInStackTrace` calls a host import that returns `new Error()` as an `externref` field. Format lazily. Honor a user override of `fillInStackTrace`.
3. Set `Error.stackTraceLimit` before the program starts. A limit of 32 to 64 is enough for a student [guessed]; unlimited is too slow with deep recursion.
4. Give every throwing site its own call offset (the per-site cold stubs of [C2](c2-explicit-checks.md) do this). If stubs share a helper, drop the helper's frame. If Qahwa inlines, an offset must map to the whole chain of inlined methods.
5. **What users need:** `Exception in thread "main" java.lang.ArrayIndexOutOfBoundsException: Index 5 out of bounds for length 5`, then `at Solution.method(Solution.java:12)` lines, innermost first, then `Caused by` when present. Hide the harness classes. Keep it short: with the 1,000-character cut, print at most about 8 frames of an uncaught trace, and collapse repeats.
6. Because Leet70's harness prints only `toString()` and rethrows, Qahwa's host should print the frames when the exception leaves `main`.
7. Exceptions used as control flow cost about 1 to 8 µs each for the trace, so 100,000 of them add 0.1 to 0.8 s. Skip capture only where analysis proves the object is caught and its trace never read. Do not build that first.

## Still unknown

- Table size and load time for a real program.
- Capture cost inside Leet70's worker and on Linux.
- How often student programs throw in a loop.
- Whether traps used for Java failures keep exact lines after all of Qahwa's code generation; only two trap kinds in a 121-byte module were checked.
