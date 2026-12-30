# Using Qahwa in another project

Qahwa has two parts that a project can use: the **compiler**, which turns Java source into a WebAssembly module, and the **runner**, which starts such a module. Neither needs Java. The [examples](../examples) here run in `tools/check`.

| What | File | Needs |
|---|---|---|
| Compiler as a command | `compiler/target/release/qahwac` | nothing |
| Compiler as WebAssembly | `compiler/target/qahwa.wasm` and `host/compiler.mjs` | any host with WebAssembly |
| Runner | `host/program.mjs`, and `host/run.mjs` as a command for Node | a host with WebAssembly GC and exceptions, such as Node 22, and its call stacks as text |

`tools/build` makes both builds of the compiler.

## On the command line

```
qahwac compile [--main CLASS] Main.java Shape.java out.wasm
node host/run.mjs out.wasm argument...
```

`qahwac` ends with 0, or with 1 for errors in the program (one line for each on the standard error: `file:line:column: key`), 2 if something is not supported yet, 3 if a file cannot be read or written, and 4 if the program is right but `java` could not start it. Without `--main` the program starts like `java Main.java`: with the first class of the first file. With it, like `java -cp . CLASS`. See [command-line.sh](../examples/command-line.sh).

`run.mjs` gives the program its own standard input and output, and ends with the program's exit status.

## In JavaScript

[node.mjs](../examples/node.mjs) is a whole example. In short:

```js
import { load } from "./host/compiler.mjs";
import { run } from "./host/program.mjs";

const compile = load(bytesOfQahwaWasm);
const result = compile([{ name: "Main.java", text }], { main: "Main" });
if (result.module) status = run(result.module, (stream, bytes) => { ... }, ["argument"], { read });
```

`compile(files, options)` returns one of:

| Result | When |
|---|---|
| `{ module }` | it worked; the bytes of the module |
| `{ errors, unsupported }` | each error has `file`, `line`, `column` (from 1), `key` and `message`. `key` is `javac`'s, such as `compiler.err.prob.found.req`; `message` is a short English sentence. If `unsupported` is true, the program uses something that Qahwa does not have yet, and may be right |
| `{ cannotStart }` | there is no `main` that `java` could start; the text is what `java` says |

`options.main` is the class to start; without it the first class of the first file is. The same `compile` can be used again and again. If it throws, that is a bug in Qahwa; it still works afterwards.

**The first compilation takes about three times as long as later ones**, because the engine has to translate the compiler. A host that keeps the compiler can do this before somebody waits: `compile([{ name: "Main.java", text: "class Main { }" }])` right after `load`.

`run(module, write, args, more)` returns the exit status. It returns when the program ends.

| Argument | Meaning |
|---|---|
| `write(stream, bytes)` | gets the output, stream 1 or 2, as UTF-8. The bytes are only valid during the call, and a character can be cut in two between two calls |
| `args` | the arguments of `main` |
| `more.read(bytes)` | fills `bytes` with input and returns how many there are, 0 at the end. Without it there is no input |
| `more.available()` | how many bytes of input are ready without waiting, or -1 if unknown, as without it. Only `System.in.available()` and long reads ask for it |
| `more.skip(n)` | leaves out `n` bytes of input and returns how many, or -1 if it cannot, as without it. The program then reads them instead |
| `more.clock(kind)` | milliseconds since 1970 (kind 0), or nanoseconds from any start (kind 1) |
| `more.random()` | a number from 0 to below 1, with which random numbers without a seed start |

With fixed `clock` and `random` a program does the same in every run.

## In a browser

[browser](../examples/browser) is a page with an editor. The compiler and the program run in a worker. `read` cannot wait for the user there, so the page sends all input with the program. Its worker is checked with Node only.

## Programs that nobody trusts

A module can only do what the host's functions do: there are no files, no network and no processes. What is left to the host:

- **Time:** a program can run forever. Run it in a worker or process of its own and end that after some time.
- **Memory:** the engine limits it, for example `--max-old-space-size` in Node. A program that runs out of it ends its worker or process.
- **Output:** `write` can count bytes and throw to stop the program.
- **Stack:** a program that calls itself without end stops with Java's `StackOverflowError`. How deep it can go depends on the stack that the host gives: `resourceLimits.stackSizeMb` of a worker, `--stack-size` of Node.

The compiler has [limits](design.md#7-limits) of its own that count work, so a hostile source ends with an error. It needs no time limit for that, but one does no harm.

## Without JavaScript

A module imports up to seven functions from the module `host`, only those that the program needs. All numbers are 32 bits unless noted.

| Import | Meaning |
|---|---|
| `write(stream, at, count)` | output, from the module's memory |
| `read(at, count) -> n` | input into the memory; 0 at the end. **Two values of `count` are questions:** with 0 it returns how many bytes are ready, with -1 it leaves out `at` bytes and returns how many. A host that cannot do that must return -1 for both |
| `clock(kind) -> f64` | see above |
| `random() -> f64` | see above |
| `exit(status)` | must not return |
| `trace() -> externref` | notes the stack, for a new exception |
| `frames(trace, class, at, room) -> length` | writes the lines of a noted stack into the memory, at most `room` bytes, and returns their whole length. `host/program.mjs` shows how the module's section `java` leads from positions to lines |

It exports `memory` and `run(at, length) -> status`; the arguments lie in the memory from `at` on, each with a zero byte behind it. A module that notices a full stack itself also exports `probe` and `left`, see `host/program.mjs`.

The compiler imports nothing. `compiler/src/web.rs` describes its input and result.
