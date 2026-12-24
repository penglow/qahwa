# I2: what Leet70 calls and expects

Searched: 2026-12-23. Versions: Leet70 `main` at 8fc93cf4, Node 22.24.0, javac 25.0.5.1. "Runner" means `code-runner/main.mjs`, `run-program.mjs` and `java-host.mjs`; "server" means `src/server/evaluation/code-runner.ts` and `program-tests.ts`. Everything is described in our own words; no Leet70 code or content is copied.

## Question

What exactly must a replacement compiler accept, produce and obey?

## Short answer

Source files by name go in; one WebAssembly module or a list of `{file, line, message}` comes out. The module is instantiated once per test case in one worker, with 8 s for all cases together, 20,000 bytes of output per case, and about 256 MiB of heap. Only stdout and "did it end normally" decide a pass. The current host file is specific to TeaVM, so using Qahwa needs a change in Leet70.

## Evidence

All [read] claims are from the files above unless marked otherwise.

### Input [read: server `program-tests.ts`]

- `{ language: "java", sources: {name: text}, caseCount }`. Three files:
  - `<Main>.java`: the student's answer, named after its first public top-level type, else its first type, else `Answer`. A `package` line is removed. Some questions accept bare methods, which get wrapped in `class Solution`, and 7 add members into the student's class.
  - `Leet70Tests.java`: a class `Leet70Cases` (which extends the answer's class for bare-method questions) holding helpers and one `static void caseN() throws Exception` per case; then `public class Leet70Tests` whose `main` switches on the string `args[0]`, catches `Throwable`, does `System.err.println(it)` and rethrows.
  - `Provided.java`: classes the question supplies, left out if the answer declares the same name. It can contain only imports.
- Each file starts with wildcard imports of `java.util`, `java.util.function` and `java.util.stream`, on the same line as the first line, so line numbers match what the student sees.
- [measured: counts over `question-bank/code-tests.json`] 25 Java questions, 117 cases (1 to 8 each). 11 use helpers, 7 members, 5 provided classes, 7 bare methods. The longest expected output is 30 characters. Reference answers have 21 lines at the median, 44 at most.
- The server takes the code from fenced blocks if the answer has any.
- The docs promise Java 21 syntax and no threads, files or `Scanner` [read: `docs/code-runner.md`].

### The call and the reply [read: runner `main.mjs`, server `code-runner.ts`]

- The server forks the runner and sends the program plus `timeoutMs: 8000` over IPC (`serialization: "advanced"`). One program at a time.
- The runner keeps one compiler instance across programs; if a compile throws, it is discarded.
- Reply: `{errors}`, or `{cases: [{stdout, stderr, problem}], stopped: null | "timeout" | "memory" | "crash"}`, or `{failure}` when the runner itself broke.
- A warm-up compiles an empty `Leet70Tests` when a student opens a Java question.

### Compile errors

- `{file, line, message}` with the source file's name and 1-based line, no column. A failure after `javac` has no file and a generic message about unsupported features.
- The student sees `Line N: message` for errors in their own file; only if there are none, the others, prefixed to say the tests could not use the code. Duplicates are dropped, then at most 3 errors and 1,000 characters are kept [read: `describeErrors`].

### Running a module [read: `run-program.mjs`, `java-host.mjs`]

- One worker compiles the module once, then for each case makes a **new instance** and calls its exported `main` with a host array `[ "<index>" ]`.
- Imports are a fixed list in TeaVM's shape: a memory, console byte output to fd 1 and 2, the JavaScript `Math` functions, a seeded `random`, a clock that always reads 0, weak references, a few JS string functions, and object stubs. Anything else fails to link and is reported as an unavailable feature. No files or input.
- `System.exit` becomes a host call that throws and counts as a normal end.
- `problem`: null on success; "Printed too much output"; "Stack overflow" for a `RangeError`; "Uncaught exception" for a WebAssembly exception; otherwise the engine's message.
- Pass: `problem` is null and stdout equals the expected text after removing trailing spaces on each line and trailing blank space at the end. Stderr is ignored for passing; it is shown (with stdout, cut to 1,000 characters) on failure.

### Limits

| Limit | Value | Source |
|---|---|---|
| All cases of one program | 8 s, one timer | [read] `main.mjs` |
| Whole request | 60 s; runner killed after 10 idle minutes | [read] server |
| Output, stdout plus stderr | 20,000 bytes per case | [read] `run-program.mjs` |
| Worker heap settings | old 64 MB, young 16 MB | [read] `main.mjs` |
| WasmGC data one program can actually hold | 252 MiB with the process's `--max-old-space-size=256`; 123 MiB with 128; 59 MiB with no flag | [measured] `gc-limit.mjs` |
| Linear memory | `--wasm-max-mem-pages=1024` (64 MiB) | [read] server |
| Host CPU | a quarter of a processor (`instance_type: basic`) | [read] docs, `wrangler.jsonc` |

So the process flag, not the worker's 64 MB setting, bounds WasmGC memory. The docs' "memory (64 MB)" does not hold for it.

### How the process is started [read: server `startRunner`]

`fork` of `code-runner/main.mjs` with an empty environment and: `--permission`, `--allow-fs-read=<code-runner>/`, `--allow-worker`, `--liftoff-only`, `--wasm-max-mem-pages=1024`, `--max-old-space-size=256`, two warning filters. No child processes, addons or file writes are allowed. It runs at low priority and is the first target of the Linux memory killer. All experiments here use these flags.

Node: the Dockerfile says `node:22-alpine`, which does not pin a minor version [read]. The deployed version is **unknown**; we measure 22.24.0.

### Library use [measured: `libs.mjs`, classes referenced by javac's output for the 25 reference programs]

28 `java.*` classes in all.

- In all 25, mostly because the test file brings them: `Object`, `String` (`equals`, `hashCode` from the string switch), `System`, `PrintStream.println`, `Throwable`, `Exception`.
- `Integer` 12, `List` 11, `ArrayList` 9, string concatenation 6, `Objects` 5, `Arrays` 4, `Iterator` 3, `LinkedList` 3, lambdas 2, `Math` 2, `HashMap` 2, `NoSuchElementException` 2.
- `String.format` is called by 1 program.
- One each: `Character`, `Comparable`, `Iterable`, `StringBuilder`, `HashSet`, `Map`, `Stream`, `Collectors`.
- [measured: text search of the reference answers] generics 8, `extends` 2, `throw` 2, lambda, stream and `instanceof` 1 each; no `var`, records, enums, switches, anonymous classes or `try`.

These are reference answers, not student work, so they under-state what students write.

## Where the frontier is / Who chose differently

Not a research question; this records the contract.

## What it means for Qahwa

- **Build the compiler as a WebAssembly module first.** The sandbox cannot start programs or load addons, so a native compiler would have to run outside it, on untrusted input. It therefore runs under Liftoff: budget for that. Keep the native build for tests and other users.
- **Give a tiny host interface** of our own (byte or buffer output, input, clocks, the case number, exit; no math, because [D3](d3-built-in-operations.md) measured that the host's results differ from Java's) and ask Leet70 for one extra host file. Do not imitate TeaVM's imports. This needs Abdullah's approval, as does any Leet70 change.
- Export `main` and keep a module reusable for many instances: all state in globals that a new instance resets, and fast instantiation.
- Report errors as `{file, line, message}` with `javac`-like messages, and name the unsupported feature so Leet70 can fall back.
- An uncaught exception must reach the host as a WebAssembly exception or a documented signal; `toString` must be right, because students see it.
- Support `System.err.println(Object)`, `throws`, `switch` on `String`, and helpers that extend the answer class from day one.
- Assume 64 MB as the promised memory budget and do not depend on the 256 MiB that leaks through.
- Stay within WebAssembly features of every Node 22 release, or check the deployed version first.

## Still unknown

- The exact production Node version and heap defaults: read `process.version` in the deployed container.
- Whether Leet70 would accept the host change, and whether Cloudflare's memory limit for `basic` affects these numbers.
- What real student programs use: there is no corpus of submissions.
