# Milestone 7: four whole libraries, 500 KB and 7 ms

**Paused on 2026-12-31.** See the [checkpoint and remaining work](status.md#milestone-7).

The goal is to support `java.math`, `java.util.regex` and `java.time` in full, keep the compiler within 512,000 bytes and complete the first compilation in at most 7 ms ([decision 23](decisions.md)). The measurements behind this plan are in [F17](research/f17-cold-code.md), the trials of the libraries in [F15](research/f15-library-trials.md). The state of each step is in [status.md](status.md).

**Where it starts from** (measured on 2026-12-30): 615,078 bytes; first compilation 11.0 to 11.7 ms, later ones 2.4 to 2.8.

**The main idea:** two thirds of the compiler's code run at most five times in a compilation. That code is stored densely and interpreted, so it takes less than half of the bytes and the engine need not compile it ([decision 24](decisions.md)).

**In**

- `BigInteger`, `BigDecimal`, `MathContext`, `RoundingMode`: every public member.
- `java.util.regex`: every public member, and all of its pattern syntax. It replaces our own small `qahwa/Pattern.java`, also behind `split`, `replaceAll` and `Scanner`.
- `java.time` with `format`, `temporal`, `zone` and `chrono`: every public member, all time zones with their whole history, offsets, clocks, the other calendars.
- What these need from the rest of the library, such as `StringBuffer`, `Locale` as far as it has a meaning here, and dates in `String.format`.

**Out:** languages other than English for names of months and days, as the library has no other language data; serialization; anything that needs threads or files. A member that is left out is "not supported yet" and listed.

| # | Step | Done when |
|---|---|---|
| 1 | Measure and plan | F17, this page |
| 2 | Data of the time zones: how many bytes, from where | a note (F16) with measured sizes; the source is recorded as a decision |
| 3 | Order of static initializers in the library | a test that failed before; the workarounds of the trials are gone |
| 4 | Other constants (error keys, names of the JDK, tables) go into the packed library | same output for all programs; at least 14 KB less |
| 5 | Splitting: a tool counts blocks and moves cold parts of hot functions into functions of their own | the module is valid and gives the same bytes as the native build for all programs; the first compilation is at least 1.5 ms faster |
| 6 | Interpreter for cold functions, in a plain form first | a build with **everything** interpreted passes `tools/both-builds`; the time per instruction is measured |
| 7 | Dense form for cold functions | all code together, interpreter included, has at most 330 KB; first compilation at most 8 ms, later ones under 3; hostile input still ends in time |
| 8 | The library is unpacked only where a program needs it, and is packed more densely | unpacking takes at most 0.4 ms in the first compilation; the stored library is at least 8% smaller |
| 9 | Less work: the slowest parts of a warm compilation | later compilations at most 2.3 ms |
| 10 | `BigInteger`, `BigDecimal` | `tools/api` finds no missing member; a million random operations agree with the JDK, failures and messages too |
| 11 | `java.util.regex` | the same; random patterns on random texts, wrong patterns included; the known differences of `split` and `replaceAll` are gone or listed |
| 12 | `java.time` without zones: dates, times, durations, fields, adjusters, formatter with its builder | the same; random formats and texts |
| 13 | Time zones, offsets, clocks, `Instant`; the other calendars | every transition of every zone agrees with the JDK; random conversions agree |
| 14 | Fitting: choose what counts as cold, last savings | **at most 512,000 bytes, 7 ms, later ones under 3 ms** |
| 15 | Random programs and 60 whole programs that use the new libraries, by a model that has not seen the compiler | all agree with the JDK, or the difference is listed |
| 16 | Speed against TeaVM and the JDK, new benchmarks for the libraries; time for wrong programs and rare features before and after | [speed.md](speed.md); each case that got slower is fixed or explained |
| 17 | Review by agents who did not write the part: the tool and the interpreter; each library | serious findings are fixed, each with a test |
| 18 | `api.md`, design, README, status, embedding; report | `tools/check` passes |

**Order:** 3 and 4 first, because the libraries need the room and the right order. 5, 6, 7 follow each other; the study of the dense form can start at once. 8 and 9 are independent of them. 10 and 11 can start after 3, 12 and 13 after the hierarchy of `java.time` is laid out. A library is merged only when the module then stays under 650 KB.

## Budgets

| Bytes | Now | Goal | Why this may work |
|---|---:|---:|---|
| Code that stays WebAssembly | 450,000 | 165,000 | blocks that run more than about 5 times, 154 KB, and the calls to the cold parts |
| Cold code, dense | | 119,000 | 291 KB at 41%, measured with an exact encoder and decoder ([F18](research/f18-dense-form.md)) |
| Decoder and interpreter | | 12,000 | the decoder of the trial has 6,000; the interpreter of the trial has 900 but knows only a few instructions |
| Stored library of today | 126,000 | 112,000 | denser form; `xz` reaches 111,000 |
| The four libraries | | 60,000 | 47 to 69 KB by the trials, less the denser form |
| Data of the time zones and their names | | 24,000 | [F16](research/f16-time-zone-data.md) measured 18,946 bytes packed after step 8, plus 491 for an optional index. The decoder is estimated at 1,431 bytes. |
| Other constants | 37,000 | 19,000 | what `gzip` makes of them |
| Rest of the file | 2,000 | 2,000 | |
| **Together** | **615,000** | **513,000** | 1 KB **over** the goal, to be found in the other parts |

| First compilation, ms | Now | Goal |
|---|---:|---:|
| The engine compiles our code | 6.8 | 3.0 |
| Unpacking the library | 1.3 | 0.4 |
| Our own work | 2.9 | 2.6 |
| Decoding and interpreting cold code | | 0.8 |
| **Together** | **11.0** | **6.8** |

Both tables are estimates. They are counted again after steps 4, 5, 7, 8 and each library. **After step 7 it is known whether the goals can be met; if not, Abdullah gets the numbers and the choices then,** not at the end. The choices would be a part of the libraries in a file of its own, fewer members, or another goal.

`SIZE_LIMIT` in `tools/check` is lowered after each saving and raised for each library, with the reason here. It never passes 665,600.

| Limit | Why |
|---:|---|
| 616,000 | as at the end of milestone 6 |
| 600,500 | error keys, names of the JDK and the identifier table are packed with the library: 615,078 became 599,601 |
| 610,000 | After step 9 the build was 599,442 bytes. The four math classes and their support in Scanner and formatting added 10,392 bytes, bringing it to 609,834. |
| 607,000 | The step 8 packer and lazy reader reduced the module from 609,832 to 606,789 bytes. |
| 635,500 | The regex engine, its Unicode tables and the changes to String and Scanner added 28,275 bytes. The module is 635,064 bytes. |

## How the cold code works

A start, to be corrected by experiments.

1. **Counting.** A tool puts a counter into every block of the finished module and compiles a fixed list of ordinary programs, without `tools/speed/Main.java`. It runs in each build, because the counts belong to exactly this code. The same sources must give the same module.
2. **Splitting.** A run of cold instructions inside a hot function becomes a function of its own if that saves bytes: the locals it reads are its parameters, those it changes and that are read later are its results, and a number says by which way it was left if there is more than one.
3. **Dense form.** Each cold function is decoded when it is first called, into a plain form that the interpreter runs. The plain form stays in memory for later compilations.
4. **Interpreter.** Written in Rust, in a file of its own beside `web.rs`, because it reads and writes memory by address and so needs `unsafe`. Small functions, made by the tool for each type of call, go between compiled and interpreted code.
5. **Testing.** A build that interprets everything and one that interprets nothing must both give what the native build gives.

## Who does what

As in milestone 6 ([its plan](milestone-6.md)): DeepSeek agents (V4.1 Flash 1214, not Fast), and from 2026-12-30 on Grok 4.7, write the code and tests, each in a worktree of its own; the lead agent designs, gives exact tasks, reads every diff, tries variations against the JDK, merges and runs the long checks. Whoever wrote a part does not review it. At most two test runs at a time on the machine; timed measurements run alone.

## Risks

| Risk | Plan |
|---|---|
| The interpreter has a mistake that shows in one program of a thousand | the build that interprets everything, over all test programs and the random ones |
| Interpreted code is too slow for wrong programs, rare features or hostile input | measured in step 7 with all tests; functions with loops over many elements stay compiled |
| What is cold depends on the list of programs | the list is ordinary programs of all kinds; `Main.java` is not in it; another set of programs checks the result |
| The dense form saves less than estimated | the study comes before the code; the limit for "cold" can go up |
| The libraries take more than the trials say | each has a budget; count after each |
| Debugging a module that was rewritten is hard | the tool can leave out each of its steps |
