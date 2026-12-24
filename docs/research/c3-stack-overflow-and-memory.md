# C3. Stack overflow and out of memory

Researched and measured 2026-12-23. Node 22.24.0, V8 12.4.254.21-node.57, `--liftoff-only`, Apple M6; busy machine. [Experiment](../../experiments/failures/README.md).

## Question

How can `StackOverflowError` be catchable, or at least reported properly, and the same for running out of memory? Compare a depth counter with letting the host report it.

## Short answer

By default, emit no counter: let V8 raise `RangeError` and have the host report `StackOverflowError`. Only when the program has a `catch` that could receive it and carry on (`StackOverflowError`, `VirtualMachineError`, `Error` or `Throwable`, not ending in a rethrow), compile the whole program with a depth counter that throws a real Java exception. Out of memory cannot be caught inside Wasm; run the program in a worker and let the parent report it.

## Evidence

**Who can catch a stack overflow** [measured] (`tools/bench mise x node@22 -- node --liftoff-only experiments/failures/c3-catchable.mjs`)

- Wasm `catch_all`, `catch_all_ref` and `JSTag` handlers, legacy or `try_table`, do not catch a stack overflow or any engine trap. This holds with a plain JS frame in between.
- It is caught only if a JS frame catches the JS error and throws a tagged Wasm exception instead. A typed `throw` is caught by `catch_all` directly.
- Consequence: `finally` blocks and `catch (Throwable t)` do not see an engine-raised overflow.

**Cost of a counter** [measured] (`tools/bench mise x node@22 -- node --liftoff-only experiments/failures/c3-depth.mjs`; recursive sum 1000 deep, 15 rounds)

| Per call | Median ns | Min ns |
|---|---:|---:|
| Plain | 6.41 | 6.29 |
| Global counter and limit check | 6.79 | 6.57 |
| Depth plus shadow array of lines | 6.94 | 6.53 |

About 0.3 to 0.5 ns per call, 4 to 8% of an almost empty function. It will be less for bigger functions.

**How deep the engine goes** [measured] (`c3-depth.mjs`, `c3-worker-depth.mjs`, and `mise x java@temurin-25 -- java experiments/failures/Depth.java`)

| Where | Small frame | Frame with 6 params and 8 i64 locals |
|---|---:|---:|
| Node main thread, default stack | 18,303 | 5,491 |
| Worker, default (4 MB) | 82,392 | 24,717 |
| Worker, `stackSizeMb: 16` | 344,536 | 103,361 |
| Worker, `stackSizeMb: 64` | 1,393,112 | 417,933 |
| JDK 25, default flags (static method, no locals) | 46,600 to 123,484 (two processes) | not measured |

Each Wasm limit repeated exactly over three tries. The JDK's depth changed between tries and between processes (46,600 and 49,394, then 71,093 and 123,484), probably because of its JIT [guessed]. So the main-thread default is shallower than Java, and the default worker is not reliably as deep: it allows 24,717 big frames.

**Out of memory** [measured] (`mise x node@22 -- node experiments/failures/c3-memory.mjs` and `c3-memory-worker.mjs`)

- Main thread with `--max-old-space-size=256`: retaining WasmGC objects ends the process with `SIGABRT`, "JavaScript heap out of memory". No `catch` runs.
- Inside a worker with `resourceLimits` (64 MB old, 16 MB young): the parent gets `ERR_WORKER_OUT_OF_MEMORY` and survives, for small and 800 KB allocations alike.
- A single `array.new_default` of 50,000,000 longs (about 400 MB) succeeded under the 256 MB limit, so the limit is not a hard cap on one allocation.
- A request for 2,000,000,000 longs trapped with `RuntimeError: requested new array is too large`.

**Leet70 today** [read] It runs each Java test case in a worker with those `resourceLimits`, maps `ERR_WORKER_OUT_OF_MEMORY` to "memory", and maps any `RangeError` to "Stack overflow" (`code-runner/main.mjs`, `run-program.mjs`).

## Where the frontier is

[read] A JVM throws both as catchable errors ([JVMS 25 §2.5](https://docs.oracle.com/javase/specs/jvms/se25/html/jvms-2.html#jvms-2.5)). The WebAssembly specification leaves stack exhaustion to the host, and no standard Wasm instruction observes it. No surveyed Java-to-Wasm compiler was found, in this pass, to make engine stack overflow catchable without a JS relay or a counter. That search was not exhaustive.

## Who chose differently

[read] Leet70's current host treats it as a fatal, host-reported outcome. That is the right cost for almost every student program, which never catches it.

## What it means for Qahwa

1. **Default:** no counter. The host turns `RangeError` into `Exception in thread "main" java.lang.StackOverflowError`, with frames from `Error.stack` ([C4](c4-stack-traces.md)).
2. **Counter mode,** chosen from the whole program when a clause could catch it and complete without rethrowing it: a global incremented on entry and decremented on normal return; each handler restores the value saved at its method's entry. Throw at a fixed limit below what the stack holds with the biggest frames, or the `RangeError` wins anyway. With `stackSizeMb: 64`, 100,000 is a reasonable limit [guessed]; in a default worker it would have to be about 20,000, which is shallower than Java.
3. Without the counter, `finally` blocks and print-then-rethrow handlers do not run on overflow. Accept and document this [guessed to be harmless]. This matters because Leet70's generated `main` is `catch (Throwable error) { System.err.println(error); throw error; }` [read, `src/server/evaluation/program-tests.ts`]: a rule that counted any `catch (Throwable)` would turn the counter on for every Leet70 program.
4. **Do not use the JS relay.** It needs every protected body outlined into a function called through JavaScript.
5. **Memory:** keep the worker boundary and report `OutOfMemoryError` from the parent. Do not promise `catch (OutOfMemoryError e)`. For one huge array, check the length before `array.new` and throw a real Java `OutOfMemoryError`, which is catchable; choose the threshold from the deployed engine's limit (not measured exactly).
6. Ask Leet70 to set the worker's `stackSizeMb` to 64 so that deep recursion that works in Java works here. Do not run programs on the main thread.

## Still unknown

- The counter cost in real student programs (only a trivial recursion was timed).
- Frame sizes of real Qahwa output, so the safe counter limit.
- Depth on the deployed Linux image; all numbers are macOS arm64.
- Whether a large single array can crash a worker or its parent. Leet70's own comment says one allocation can pass every limit; only the main-thread success above was checked.
- The exact largest array length V8 accepts.
