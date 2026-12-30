# F17: Where the first compilation and the bytes go, and what cold code costs

Searched: 2026-12-30. Versions: Node 22.24.0 with `--liftoff-only`, Binaryen 134, Rust 1.100.1, the compiler of `f101fb1` (615,078 bytes). All commands are in [`experiments/cold-code`](../../experiments/cold-code/README.md).

## Question

What has to change so that the compiler with four more libraries has 512,000 bytes and its first compilation takes 7 ms?

## Short answer

- **Most of the first compilation is the engine compiling our own code:** 6.8 of 11 ms. Unpacking the library takes 1.3 ms, our own work 2.9.
- **Two thirds of the code hardly ever run.** 290 of 444 KB are in blocks that run at most 5 times in an ordinary compilation. They make up 0.3% of the instructions that are executed.
- **Stored densely, that code takes about 45% of its bytes,** and each function can still be read on its own. A small interpreter runs it, so the engine never compiles it.
- By estimate that saves about 140 KB and 3.5 ms. No other idea we tried comes near. **Both goals then come within reach, but without room to spare.** Until the parts are built, this is an estimate.

## Evidence

**The first compilation** of `tools/speed/Main.java`, medians of 21 processes [measured]:

| | ms |
|---|---:|
| First compilation | 11.0 to 11.4 |
| of it: unpacking the library | 1.3 |
| of it: the same work again in a new instance, whose code the engine already has | 2.9 |
| what is left: the engine compiles 936 functions with 330 KB, each one when it is first called | 6.8 |
| First compilation if the engine compiles everything while loading (`--no-wasm-lazy-compilation`) | 4.5, but loading takes 3.6 instead of 0.7 |
| First compilation if blocks that this program never runs are not compiled (`skip.py`) | 9.2 |

The engine needs about 21 ns for each byte of our code. A flag makes it compile on several threads while loading, but a flag is up to the host, and [decision 11](../decisions.md) says that Qahwa needs no special settings. It would also only move time from the compilation to the loading.

**How often blocks run**, over the 82 valid programs of `tests/programs6` and `tests/student` [measured]:

| A block counts as cold if it runs at most ... times per program | Hot bytes | Cold bytes | Instructions executed in cold blocks, per program | Hot bytes that `Main.java` runs |
|---:|---:|---:|---:|---:|
| 0 | 333,355 | 110,720 | 0 | 178,797 |
| 1 | 236,839 | 207,236 | 19,000 | 153,646 |
| 2 | 203,864 | 240,211 | 41,000 | 145,959 |
| 5 | 154,074 | 290,001 | 118,000 | 125,224 |
| 10 | 126,783 | 317,292 | 213,000 | 109,661 |
| 20 | 104,109 | 339,966 | 369,000 | 94,775 |

A whole first compilation executes 48 million instructions, a third of them for unpacking the library.

**How dense cold code gets** [measured, as a calculation: no decoder exists yet]. Every instruction with its number is a symbol; pairs that come often become new symbols; each symbol gets a code by its frequency. The tables are counted.

| Limit | Cold bytes | gzip over all | Pairs and codes, readable function by function |
|---:|---:|---:|---:|
| 1 | 207,236 | 91,976 | 98,233 (47%) |
| 5 | 290,001 | 126,696 | 132,334 (46%) |
| 10 | 317,292 | 138,063 | 143,165 (45%) |

Different codes depending on the instruction before are not in this yet.

**What did not help** [measured]:

- LLVM's own split of hot and cold code (`-hot-cold-split` with a profile) moved almost nothing, and with a profile LLVM inlines more: 805,000 bytes instead of 615,000.

**The constants** [measured]: 126,032 bytes are the packed library (248,625 unpacked; `gzip` 132,302, `xz` 111,140) and 36,766 are others: 10 KB of error keys and texts, 25 KB of names of the JDK and tables. Packed the way the library is, these take about 19,000.

## Where the frontier is

Storing rarely executed code in a compressed form is known as profile-guided code compression: [Debray and Evans, PLDI 2002](https://smsf.cs.arizona.edu/~debray/Publications/profcompact.pdf) unpack cold code when it is reached. They report programs that are 13.7 to 18.8% smaller for low limits [read in the abstract]. That is less than we hope for, so our estimate needs an early test. A search on 2026-12-30 found nobody who does this inside a WebAssembly module. Our case is better than theirs: the engine would compile the unpacked code again, so running it in an interpreter also saves that time.

## What it means for Qahwa

- A tool that runs after `wasm-opt` counts how often blocks run, moves cold parts of hot functions into functions of their own, and stores cold functions densely. The sources stay ordinary Rust, and the native build does not change.
- The interpreter must give the same result as the engine for every program. `tools/both-builds` compares the two builds byte for byte, and a build in which *everything* is interpreted is a strong test of the interpreter.
- The programs that decide what is cold must not include `tools/speed/Main.java`, or the measurement would flatter itself.
- Wrong programs and rare features run interpreted code. Their time has to be measured, too, and so do the limits for hostile input.

## Still unknown

- The time per interpreted instruction under Liftoff, and the time to decode a function. If both together take more than about 0.8 ms for `Main.java`, the limit for "cold" has to be lower.
- What the calls between hot and cold parts cost in bytes. The estimate has 15 KB for them.
- Whether a better model than pairs and codes gets below 45%.
