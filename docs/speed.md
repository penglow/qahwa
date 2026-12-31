# Speed and size

Measured on the development Mac (Apple M6) with Node 22.24.0 and `--liftoff-only`. Add new numbers above old ones, with the date and the reason for a change.

- Compile time and size: `tools/bench tools/speed/speed.mjs`. The input is `tools/speed/Main.java`, 4.8 KB. Cold means the first compilation in a fresh process, without starting Node: the median of 21 processes. Warm is the fastest of 200 later ones.
- Run time: `RESULT=bench-qahwa ENGINES=teavm,qahwa ROUNDS=5 tools/bench mise x node@22.24.0 java@temurin-25 -- node --liftoff-only experiments/baseline/bench.mjs` and the names of the programs. It needs a copy of Leet70 for TeaVM; see `experiments/baseline/README.md`.

## 2026-12-31, source lines, printed traces and repeated text

Compared `9036b4a7` with `f9dd674a`. Run the same script against each build and its
matching host with `tools/bench mise x node@22 -- node --liftoff-only tools/speed/paths.mjs`.
Each row is the median of 11 runs after one warmup. Compilation uses a loaded
WebAssembly compiler. Program timings include instantiation and discard output
at the host boundary. Each repetition test builds 50 results of 100,000 copies.

| Workload | Before (ms) | After (ms) | Speedup |
|---|---:|---:|---:|
| Compile tools/speed/Main.java | 2.230 | 2.225 | 1.00× |
| Compile 2,500 calls | 19.448 | 19.081 | 1.02× |
| Same with a Unicode escape in a comment | 57.659 | 19.182 | 3.01× |
| Compile 10,000 calls | 74.433 | 74.253 | 1.00× |
| Same with a Unicode escape in a comment | 683.944 | 74.768 | 9.15× |
| Print 500 stack traces | 7.934 | 3.231 | 2.46× |
| Same with 2,500 additional call sites | 28.135 | 6.173 | 4.56× |
| `"x".repeat(100000)` | 38.099 | 2.072 | 18.39× |
| StringBuilder.repeat with U+1F600 | 35.639 | 3.648 | 9.77× |
| StringBuilder.repeat with "xy" | 41.933 | 3.700 | 11.33× |

A single escape used to force a scan from the beginning of the file for
every source line lookup. The compiler now maps each position back to the
original text and uses the same line index as for plain files. The host
decodes the Java location table on the first printed trace and reuses it
for the life of the prepared program. Repetition doubles the filled prefix
with bulk copies, reducing 100,000 individual copies to 17 after the first.

The compiler grew by 159 bytes to 635,223. All 31 programs in
`experiments/baseline/bench` compiled to identical bytes across builds.
These timings measure the specific operations above.

## 2026-12-31, milestone 7 checkpoint

Measured on `main` at `27085914` after integrating big numbers, regular expressions
and lazy library loading. The default build leaves cold-code splitting off.
The separate `java.time` branch is excluded.

| Build | Bytes | First compilation (ms) | Later compilation (ms) |
|---|---:|---:|---:|
| WebAssembly | 635,064 | 9.77 | 2.10 |
| Native | 1,262,480 | 1.98 | 0.48 |

The WebAssembly run measured 0.63 ms for loading separately. The first
compilation includes 1.90 ms for lexing and parsing, 4.32 ms for checking,
1.29 ms for linking and 2.03 ms for emitting. Each median is calculated
separately, so the pass times need not add up to the whole.

## 2026-12-30, milestone 6: enums, records, sealed types, patterns

Other work was running on the machine, so compare the columns and not the dates. For the compile time both compilers ran one after the other, twice:

| Whole compilation, ms | WebAssembly cold | warm | native cold | warm |
|---|---:|---:|---:|---:|
| Milestone 6 | 11.4 / 11.6 | 2.41 | 1.76 / 1.83 | 0.53 |
| Milestone 5, at the same time | 11.2 / 11.5 | 2.35 | 1.71 / 1.73 | 0.50 |

**The first compilation takes as long as before**, within what two runs differ by, although the compiler knows much more of the language. The target of 9 ms for it is still missed, as in milestone 5; later compilations are inside their 3 ms.

| Run time, ms, median of 5 | Qahwa | TeaVM | JDK, first call | Module: Qahwa | TeaVM |
|---|---:|---:|---:|---:|---:|
| ArrayListSum | 131 | **105** | 26.6 | 18,988 | 23,565 |
| BinaryTrees | **59** | 83 | 34.8 | 12,057 | 20,408 |
| Boxes | 68 | **60** | 46 | 20,546 | 38,523 |
| Collatz | **123** | 186 | 88 | 743 | 20,142 |
| CommonSubsequence | 196 | 198 | 29.1 | 13,647 | 21,002 |
| Digits | 32.4 | **30.2** | 19.5 | 921 | 20,891 |
| DispatchMany | **98** | 167 | 41 | 13,580 | 22,216 |
| DispatchOne | **95** | 108 | 49 | 11,918 | 20,360 |
| EnumSwitch | **279** | 322 | 137 | 13,891 | 21,036 |
| Exceptions | 222 | **99** | 59 | 14,639 | 21,203 |
| Fib | **77** | 195 | 23.8 | 645 | 19,995 |
| Formatting | **20.2** | 51 | 42 | 47,969 | 244,515 |
| IntegerMap | **83** | 107, wrong output | 43 | 36,145 | 26,557 |
| LinkedLists | **91** | 117 | 38.3 | 18,940 | 23,909 |
| LongMix | 62 | 64 | 52 | 11,811 | 20,352 |
| Mandelbrot | 62 | **58** | 27.6 | 1,058 | 20,214 |
| MatrixMultiply | **128** | 187 | 25.8 | 13,020 | 21,071 |
| PatternTrees | **237** | 310 | 45 | 14,485 | 25,365 |
| PrintDoubles | 198 | 111, wrong output | 37.0 | 15,032 | 35,105 |
| PrintLines | **1.0** | 1.4 | 7.3 | 11,466 | 19,861 |
| PrintNumbers | **18.0** | 26.2, wrong output | 21.4 | 13,773 | 35,585 |
| RecordKeys | **284** | 363 | 132 | 35,482 | 25,978 |
| Sieve | 53 | 55 | 31.4 | 11,866 | 20,358 |
| SortLambda | **46** | 91 | 72 | 33,086 | 29,877 |
| Statics | **133** | 221 | 56 | 778 | 20,117 |
| StreamChain | **31.7** | 69 | 22.2 | 47,693 | 38,494 |
| StringBuild | **59** | 152 | 27.8 | 13,528 | 21,271 |
| StringCompare | **51** | 102 | 16.7 | 15,311 | 22,695 |
| SwitchLoop | 29.1 | 30.2 | 18.3 | 773 | 20,201 |
| TreeMapOrder | **36.0** | 51 | 25.7 | 27,684 | 30,079 |
| WordCount | **45** | 64, wrong output | 39.3 | 31,121 | 26,723 |

EnumSwitch, PatternTrees and RecordKeys are new: a small machine whose instructions are an enum, trees of sealed records, and records as keys of a map. TeaVM was ahead on the first two at first; two changes put us ahead there, too:

- **One look for null instead of two.** An element of an array of objects is cast to its class and then looked at for null, and the engine looks for null in the cast, too. Now our own look comes first and the cast knows that there is an object. EnumSwitch went from 442 to 406 ms next to TeaVM's 476.
- **The components of a record go right into the variables of the pattern.** Before, each went to a place of its own first; `eval` in PatternTrees had 23 locals, and the engine clears all of them in each call. From 385 to 306 ms next to TeaVM's 358.

Where TeaVM is faster in the table:

- **ArrayListSum and Boxes** came first in their run, which was disturbed. Run in turns, nine times each, ArrayListSum takes 90 ms and TeaVM 104, Boxes 55 and 60; the compiler of milestone 5 gives the same as now.
- **Exceptions, Mandelbrot and PrintDoubles** for the reasons given below. TeaVM prints wrong digits in PrintDoubles.
- **Digits** (32 and 30 ms) is level, as before.

The tests of a sealed family stay one after the other. A jump by the number of the class was not tried, because PatternTrees is ahead without it.

## 2026-12-29, milestone 5: streams, sorted maps, formatting

One reviewer was at work on the machine, which mostly waits. The times agree with those of milestone 3, so the machine counts as quiet.

| Compile time, ms | WebAssembly cold | warm | native cold | warm |
|---|---:|---:|---:|---:|
| Load the compiler | 0.63 | | | |
| Lex and parse, and unpack the library | 2.29 | 0.10 | 0.71 | 0.03 |
| Check | 4.06 | 1.00 | 0.39 | 0.22 |
| Link | 1.45 | 0.52 | 0.16 | 0.09 |
| Emit | 2.22 | 0.64 | 0.22 | 0.13 |
| **Whole compilation** | **10.2** | **2.33** | **1.48** | **0.48** |

**The first compilation misses its target of 9 ms by 1.2 ms; later ones are inside theirs of 3 ms.** Milestone 4 took 8.97 and 2.56. What is new is unpacking the library: 1.25 ms, once for each instance of the compiler. It grew with the library, from 70 to 120 KB packed. About 6 of the other 9 ms are the engine translating our own code, so making single passes faster hardly helps. A host that compiles an empty class right after loading has nearly all of this behind it when the first real program comes ([embedding.md](embedding.md)).

Size: **593,721 bytes** for the WebAssembly build, 1,130,288 for the native one.

**2026-12-30, after the review:** 10.4 ms for the first compilation and 2.33 for later ones, with other work on the machine; 601,181 bytes.

Whole programs of `tests/programs`, of 100 to 340 lines, from source to result: compile time + run time in ms, first time in a new process and third time in the same one (`experiments/baseline/programs.mjs`):

| Program | Qahwa, first | later | TeaVM, first | later | Module: Qahwa | TeaVM |
|---|---:|---:|---:|---:|---:|---:|
| Elevators | 14.7 + 1.8 | 6.1 + 0.4 | 722.9 + 2.2 | 159.0 + 0.6, wrong output | 44,111 | 36,502 |
| Epidemic | 10.1 + 0.8 | 2.2 + 0.5 | 593.5 + 1.6 | 110.4 + 0.4 | 14,937 | 22,492 |
| Market | 17.5 + 2.1 | 8.2 + 0.4 | 1372.7 + 5.2 | 591.7 + 1.5, wrong output | 84,723 | 260,638 |
| MazeGeneratorAndSolver | 11.7 + 0.8 | 3.0 + 0.1 | 628.6 + 1.5 | 119.7 + 0.4, wrong output | 24,500 | 26,293 |
| PolynomialArithmetic | 19.9 + 2.0 | 10.7 + 0.3 | 1398.4 + 4.9 | 630.4 + 1.4, wrong output | 99,901 | 269,711 |
| RoutePlanner | 22.9 + 2.3 | 13.6 + 0.5 | 1454.9 + 5.9 | 691.0 + 1.5 | 130,289 | 301,242 |
| Sorting | 22.3 + 3.7 | 12.5 + 1.6 | 1472.8 + 7.3 | 681.8 + 2.8, wrong output | 125,123 | 294,424 |
| TextPipeline | 25.3 + 3.1 | 15.5 + 0.6 | 1468.9 + 7.2 | 686.8 + 2.0 | 150,402 | 307,709 |

TeaVM's wrong output comes from other numbers of a seeded `Random` and other rounding in `format`.

From source to result Qahwa takes 11 to 28 ms where TeaVM takes 600 to 1,480, and later 3 to 16 where TeaVM takes 110 to 690.

These programs were the slow part when step 12 began: TextPipeline took 38 ms at first and 29 later. A profile showed three causes, all gone now:

- **Too much of the library.** One constant of `Collections` brought `TreeMap` and its views into every program that sorts a list or uses a collector, and the set of a collector's characteristics brought `HashMap`. A static field of the library now gets its first value only if the program uses the field, and the characteristics are bits. A stream collected into a list went from 90 to 27 KB, `Collections.sort` from 45 to 28.
- **Work that grew with the number of classes times the number of types** in the linker. It now looks only at the types above a class, and at each pair of a call and a class once. Linking takes less than half the time; the modules are the same byte for byte.
- **Looking up classes that the JDK has and we do not**, for each name again. That was a third of the check.

| Run time, ms, median of 5 | Qahwa | TeaVM | JDK, first call | Module: Qahwa | TeaVM |
|---|---:|---:|---:|---:|---:|
| ArrayListSum | 99 | 102 | 24.6 | 18,709 | 23,565 |
| BinaryTrees | **47** | 83 | 33 | 11,840 | 20,408 |
| Boxes | 59 | 58 | 44 | 20,293 | 38,523 |
| Collatz | **110** | 186 | 85 | 727 | 20,142 |
| CommonSubsequence | **157** | 196 | 26.8 | 13,408 | 21,002 |
| Digits | 29.7 | 30 | 19.4 | 905 | 20,891 |
| DispatchMany | **92** | 169 | 39 | 13,311 | 22,216 |
| DispatchOne | 89 | 91 | 47 | 11,701 | 20,360 |
| Exceptions | 209 | **95** | 55 | 14,350 | 21,203 |
| Fib | **73** | 184 | 22.0 | 629 | 19,995 |
| Formatting | **18.5** | 42 | 42 | 47,369 | 244,515 |
| IntegerMap | **70** | 84, wrong output | 38 | 35,867 | 26,557 |
| LinkedLists | **79** | 101 | 37 | 18,675 | 23,909 |
| LongMix | 59 | 62 | 51 | 11,594 | 20,352 |
| Mandelbrot | 61 | **57** | 26.7 | 1,042 | 20,214 |
| MatrixMultiply | **127** | 146 | 22.1 | 12,779 | 21,071 |
| PrintDoubles | 193 | 107, wrong output | 29.6 | 14,817 | 35,105 |
| PrintLines | **1.0** | 1.3 | 6.5 | 11,253 | 19,861 |
| PrintNumbers | **17.6** | 24.7, wrong output | 18.5 | 13,560 | 35,585 |
| Sieve | 51 | 51 | 23.2 | 11,629 | 20,358 |
| SortLambda | **48** | 86 | 50 | 32,762 | 29,877 |
| Statics | **127** | 226 | 54 | 762 | 20,117 |
| StreamChain | **32** | 73 | 17.7 | 45,826 | 38,494 |
| StringBuild | **57** | 151 | 25.6 | 13,313 | 21,271 |
| StringCompare | **49** | 99 | 15.4 | 15,083 | 22,695 |
| SwitchLoop | 28.3 | 29.5 | 17.3 | 757 | 20,201 |
| TreeMapOrder | **36** | 49 | 24.9 | 27,416 | 30,079 |
| WordCount | **44** | 58, wrong output | 36 | 30,855 | 26,723 |

Faster on 18 of 28, level on ArrayListSum, Boxes, Digits, DispatchOne, LongMix, Sieve and SwitchLoop. Where TeaVM is faster:

- **Exceptions, Mandelbrot and PrintDoubles** for the reasons given below. TeaVM prints wrong digits in PrintDoubles.

`LinkedHashMap` needs places in `HashMap` where it can note the order. They cost programs with a plain `HashMap` 3 to 6%: IntegerMap takes 65 ms instead of 62, WordCount 43 instead of 40.5, measured next to the compiler of milestone 4. Leaving out the calls of empty methods gave about 1 ms of it back, too little for the code it takes.

## 2026-12-28, milestone 4, measured again after the review

Nothing else ran this time, but the machine was still slower than on 2026-12-25: the compiler of milestone 3 took 7.9 ms where it took 7.1 then, and the longer benchmarks take 1.5 to 2 times as long as then, TeaVM's too. So compare the columns, not the dates. These numbers replace the ones in the next section.

| Compile time, ms | WebAssembly cold | warm | milestone 3, cold | warm |
|---|---:|---:|---:|---:|
| Load the compiler | 0.60 | | 0.54 | |
| Lex and parse | 1.04 | 0.07 | 1.18 | 0.11 |
| Check | 4.06 | 1.09 | 3.66 | 0.81 |
| Link | 1.58 | 0.70 | 1.15 | 0.33 |
| Emit | 2.15 | 0.61 | 1.74 | 0.38 |
| **Whole compilation** | **8.97** | **2.56** | **7.86** | **1.66** |

**The targets are 9 and 3, so the cold time has no room left.** Milestones 5 and 6 add more library, and most of the growth comes from it. The next thing to do is to read the members of a library class only when a program uses it.

Size: **567,254 bytes** for the WebAssembly build, 1,097,152 for the native one.

| Run time, ms, median of 5 | Qahwa | TeaVM | JDK, first call | Module: Qahwa | TeaVM |
|---|---:|---:|---:|---:|---:|
| Exceptions | 363 | **159** | 104 | 14,437 | 21,203 |
| IntegerMap | **140** | 181, wrong output | 94 | 35,349 | 26,557 |
| SortLambda | **77** | 164 | 105 | 37,323 | 29,877 |
| WordCount | **78** | 108, wrong output | 79 | 30,498 | 26,723 |
| ArrayListSum | **188** | 219 | 42 | 18,799 | 23,565 |
| BinaryTrees | **91** | 161 | 58 | 11,927 | 20,408 |
| Boxes | **98** | 112 | 59 | 20,386 | 38,523 |
| Collatz | **184** | 282 | 118 | 756 | 20,142 |
| CommonSubsequence | **293** | 365 | 58 | 13,500 | 21,002 |
| Digits | **47** | 52 | 30 | 934 | 20,891 |
| DispatchMany | **147** | 291 | 72 | 13,399 | 22,216 |
| DispatchOne | **144** | 153 | 57 | 11,790 | 20,360 |
| Fib | **127** | 321 | 37 | 658 | 19,995 |
| LinkedLists | **169** | 226 | 69 | 18,764 | 23,909 |
| LongMix | 101 | 100 | 63 | 11,682 | 20,352 |
| Mandelbrot | 82 | 81 | 31 | 1,071 | 20,214 |
| MatrixMultiply | **197** | 241 | 38 | 12,866 | 21,071 |
| PrintDoubles | 312 | 173, wrong output | 68 | 14,909 | 35,105 |
| PrintLines | 1.6 | 1.9 | 15 | 11,343 | 19,861 |
| PrintNumbers | **33** | 42, wrong output | 40 | 13,647 | 35,585 |
| Sieve | 95 | 94 | 42 | 11,716 | 20,358 |
| Statics | **223** | 353 | 83 | 791 | 20,117 |
| StringBuild | **104** | 265 | 49 | 13,401 | 21,271 |
| StringCompare | **87** | 183 | 34 | 15,171 | 22,695 |
| SwitchLoop | 50 | 50 | 21 | 786 | 20,201 |

We are faster on 19 of 25, level on LongMix, Mandelbrot, Sieve and SwitchLoop, and slower on Exceptions and PrintDoubles, for the reasons given below.

## 2026-12-28, milestone 4: exceptions, lambdas and hash maps

**The machine was two to three times slower than usual** (battery at 7%, other programs running), so compare these times only with each other. The column "milestone 3" is the old compiler, measured minutes apart.

| Compile time, ms | WebAssembly cold | warm | milestone 3, cold | warm |
|---|---:|---:|---:|---:|
| Load the compiler | 2.00 | | 1.98 | |
| Lex and parse | 3.13 | 0.27 | 3.51 | 0.37 |
| Check | 11.90 | 2.73 | 10.73 | 2.35 |
| Link | 4.92 | 1.94 | 3.55 | 1.03 |
| Emit | 6.57 | 1.63 | 4.95 | 1.09 |
| **Whole compilation** | **27.81** | **6.83** | **23.13** | **5.01** |

That is 1.2 times the cold time of milestone 3 and 1.4 to 1.5 times the warm one. On a quiet machine this gives about 8.6 and 2.4 ms; the targets are 9 and 3.

- **Reading the library** was a quarter of the native compile time. Its names are no longer copied before they are looked up, its lists get their room at once, and the types above a class are worked out when something asks for them. This took 14% off the warm compilation. What is left still grows with the library. If milestones 5 and 6 pass the target, the next step is to read the members of a class only when a program uses it.
- **Link and emit** grew because every program that can fail now brings the exception classes and the printing of traces. The profile shows no single slow place.

Size: **560,574 bytes** for the WebAssembly build, 1,080,608 for the native one.

| Run time, ms, median of 5 | Qahwa | TeaVM | JDK, first call | Module: Qahwa | TeaVM |
|---|---:|---:|---:|---:|---:|
| Exceptions | 738 | **327** | 188 | 14,418 | 21,203 |
| IntegerMap | **383** | 445, wrong output | 164 | 34,696 | 26,557 |
| SortLambda | **220** | 367 | 193 | 37,107 | 29,877 |
| WordCount | **165** | 223, wrong output | 134 | 29,905 | 26,723 |
| ArrayListSum | **359** | 423 | 80 | 18,769 | 23,565 |
| BinaryTrees | **180** | 311 | 101 | 11,908 | 20,408 |
| Boxes | 205 | 209 | 145 | 20,367 | 38,523 |
| Collatz | **381** | 476 | 209 | 756 | 20,142 |
| CommonSubsequence | **605** | 837 | 104 | 13,481 | 21,002 |
| Digits | **209** | 333 | 79 | 934 | 20,891 |
| DispatchMany | **170** | 390 | 134 | 13,380 | 22,216 |
| DispatchOne | 280 | 269 | 109 | 11,771 | 20,360 |
| Fib | **171** | 399 | 82 | 658 | 19,995 |
| LinkedLists | **337** | 396 | 123 | 18,745 | 23,909 |
| LongMix | **358** | 564 | 105 | 11,663 | 20,352 |
| Mandelbrot | 147 | **136** | 63 | 1,071 | 20,214 |
| MatrixMultiply | **443** | 697 | 80 | 12,847 | 21,071 |
| PrintDoubles | 570 | 494, wrong output | 147 | 14,890 | 35,105 |
| PrintLines | 3.0 | 4.1 | 29 | 11,324 | 19,861 |
| PrintNumbers | **50** | 69, wrong output | 61 | 13,628 | 35,585 |
| Sieve | 136 | 136 | 68 | 11,697 | 20,358 |
| Statics | **272** | 479 | 145 | 791 | 20,117 |
| StringBuild | **180** | 451 | 110 | 13,382 | 21,271 |
| StringCompare | **133** | 244 | 49 | 15,152 | 22,695 |
| SwitchLoop | 80 | 71 | 51 | 786 | 20,201 |

Where TeaVM is faster:

- **Exceptions.** Java notes the stack when an exception is made, and we ask the engine for it with `new Error()`. That is about 500 of the 740 ms: some 0.5 µs for each call on the stack, 4.7 µs for each exception here. Without it the program takes 240 ms, less than TeaVM, which in Leet70's host keeps no stack at all. A program that never shows a trace could do without, but the compiler cannot know which exceptions stay unseen without following each one through the whole program. It matters only for programs that throw more than about ten thousand times, so it stays.
- **Mandelbrot and PrintDoubles** for the reasons given for milestone 2 below. DispatchOne and SwitchLoop differ by less than their runs differ from each other.

A call of a lambda is direct when no other object can be there: `map.merge(k, 1, Integer::sum)` in IntegerMap calls the code of `Integer::sum` without a table. Our modules with maps and sorting are larger than TeaVM's. About 10,500 of the 34,696 bytes of IntegerMap are the messages of exceptions, other texts, and the names and lines for traces.

## 2026-12-25, milestone 3: generics, boxes and lists

Quiet machine. Measured with the change "Make objects in place of the call" in the compiler; TeaVM's times are from the same day.

| Compile time, ms | WebAssembly cold | warm | native cold | warm |
|---|---:|---:|---:|---:|
| Load the compiler | 0.53 | | | |
| Lex and parse | 1.10 | 0.11 | 0.06 | 0.04 |
| Check | 3.28 | 0.81 | 0.27 | 0.17 |
| Link | 1.03 | 0.34 | 0.09 | 0.06 |
| Emit | 1.57 | 0.38 | 0.12 | 0.09 |
| **Whole compilation** | **7.08** | **1.66** | **0.54** | **0.36** |

The targets are 9 and 3 ms. A program that prints one number takes 5.5 ms cold and 0.54 warm. In the native build 79 of its 125 µs are the check, and most of that is entering the signatures of the library's classes, whatever the program uses. This part grows with the library, so it is the one to watch in milestones 4 to 6. A profile shows no single slow place: allocating memory, copying it and reading numbers take most of the time.

Size: **440,756 bytes** for the WebAssembly build, 931,728 for the native one.

| Run time, ms, median of 5 | Qahwa | TeaVM | JDK, first call | Module: Qahwa | TeaVM |
|---|---:|---:|---:|---:|---:|
| ArrayListSum | **91** | 101 | 25 | 12,124 | 23,565 |
| BinaryTrees | **42** | 82 | 33 | 6,173 | 20,408 |
| Boxes | **51** | 57 | 44 | 16,095 | 38,523 |
| Collatz | **110** | 179 | 85 | 756 | 20,142 |
| CommonSubsequence | **153** | 189 | 27 | 8,562 | 21,002 |
| Digits | 30 | 30 | 20 | 934 | 20,891 |
| DispatchMany | **85** | 167 | 39 | 7,718 | 22,216 |
| DispatchOne | **80** | 89 | 47 | 6,037 | 20,360 |
| Fib | **71** | 185 | 22 | 658 | 19,995 |
| LinkedLists | **78** | 101 | 36 | 11,480 | 23,909 |
| LongMix | **56** | 58 | 51 | 5,879 | 20,352 |
| Mandelbrot | 60 | **55** | 26 | 1,071 | 20,214 |
| MatrixMultiply | **127** | 144 | 22 | 7,373 | 21,071 |
| PrintDoubles | 183 | 103, wrong output | 31 | 9,293 | 35,105 |
| PrintLines | 1.0 | 1.1 | 7 | 5,661 | 19,861 |
| PrintNumbers | **17** | 24, wrong output | 19 | 7,916 | 35,585 |
| Sieve | 50 | **49** | 23 | 6,202 | 20,358 |
| Statics | **123** | 209 | 55 | 791 | 20,117 |
| StringBuild | **54** | 143 | 26 | 8,466 | 21,271 |
| StringCompare | **48** | 95 | 16 | 9,703 | 22,695 |
| SwitchLoop | **28** | 29 | 18 | 786 | 20,201 |

- **New objects without calls.** A constructor that only stores its parameters in the order of the fields, as in list nodes, pairs and all boxes, is no longer called: the object is made where `new` stands. Other constructors give the values they store first to the new object at once. Constructors of the library that do nothing are left out. Boxes went from 64 to 51 ms, BinaryTrees from 56 to 42, ArrayListSum from 102 to 91 and LinkedLists from 87 to 78. It took 4,300 bytes of the compiler.
- **Where TeaVM is faster:** Mandelbrot, PrintDoubles and Sieve, for the reasons given for milestone 2 below. In a part of Boxes, sorting pairs by `getKey().compareTo(...)`, TeaVM takes 4.8 ms and we take 6.2: `javac` adds a method that casts the argument, and we call it, because a wrong object has to fail there with its own line in the trace.
- **Numbers without boxes** were not tried: the profile does not ask for it.

## 2026-12-24, milestone 2: classes, arrays, strings

Quiet machine, commit `d9ce205`. The library is now stored as checked trees, and the whole check of a program covers classes.

| Compile time, ms | WebAssembly cold | warm | native cold | warm |
|---|---:|---:|---:|---:|
| Load the compiler | 0.49 | | | |
| Lex and parse | 1.51 | 0.09 | 0.06 | 0.03 |
| Check | 1.64 | 0.31 | 0.13 | 0.07 |
| Link | 0.54 | 0.17 | 0.06 | 0.04 |
| Emit | 1.25 | 0.29 | 0.11 | 0.07 |
| **Whole compilation** | **5.05** | **0.87** | **0.36** | **0.21** |

The targets of the [design](design.md) are 9 ms for the first compilation and 3 ms for later ones. Storing the library as trees (step 10) took the first compilation of a very small program from 2.28 to 0.41 ms and later ones from 0.69 to 0.10 ms, in the native build.

Size: **290,025 bytes** for the WebAssembly build, 700,080 for the native one. Step 10 took it from 379,220 to 271,084; the errors like `javac` of step 11 and the faster code below added the rest. A program that prints one line is a module of 5,436 bytes.

| Run time, ms, median of 5 | Qahwa | TeaVM | JDK, first call | Module: Qahwa | TeaVM |
|---|---:|---:|---:|---:|---:|
| BinaryTrees | **57** | 83 | 33 | 6,215 | 20,408 |
| Collatz | **111** | 186 | 86 | 779 | 20,142 |
| CommonSubsequence | **154** | 190 | 28 | 8,315 | 21,002 |
| Digits | 32 | **30** | 20 | 957 | 20,891 |
| DispatchMany | **94** | 170 | 38 | 7,695 | 22,216 |
| DispatchOne | **87** | 89 | 47 | 5,898 | 20,360 |
| Fib | **73** | 184 | 22 | 681 | 19,995 |
| LongMix | **56** | 58 | 51 | 5,857 | 20,352 |
| Mandelbrot | 60 | **56** | 26 | 1,094 | 20,214 |
| MatrixMultiply | **127** | 145 | 22 | 7,289 | 21,071 |
| PrintDoubles | 182 | 103, wrong output | 34 | 9,262 | 35,105 |
| PrintLines | **1.0** | 1.2 | 7 | 5,485 | 19,861 |
| PrintNumbers | **18** | 25, wrong output | 19 | 7,894 | 35,585 |
| Sieve | 50 | **49** | 23 | 6,026 | 20,358 |
| Statics | **124** | 213 | 55 | 814 | 20,117 |
| StringBuild | **61** | 143 | 26 | 8,435 | 21,271 |
| StringCompare | **49** | 95 | 15 | 9,580 | 22,695 |
| SwitchLoop | **28** | 29 | 18 | 809 | 20,201 |

The other eight programs use generics, collections, lambdas or `catch`, which come later.

What made the difference in this step. The times before are from a busier machine, so they only compare with each other:

- **Small methods.** A method that only returns a value and cannot fail is put in place of its call. No stack trace could show it. DispatchOne went from 358 to 107 ms.
- **Narrower types.** A variable of an interface or class type gets the struct type of the lowest class that covers all objects the program creates for it. Most casts in front of calls disappear.
- **Arrays in loops.** A variable with an array that a loop looks into also keeps the raw array inside it. A variable that never changes is checked for null once per block. In `for (int i = 0; i < a.length; i++)`, also with the length in a variable, `a[i]` needs no check if nothing changes `a` or `i`. Sieve went from 88 to 69 ms, next to TeaVM's 70.

Where TeaVM is faster:

- **Mandelbrot**, 8%. TeaVM works out `a * a` and `b * b` once per round, we do it twice. With two more variables in the Java source our time fell from 68 to 56 ms in a test of its own, so this is all of the difference. Finding repeated expressions is left for later.
- **PrintDoubles.** TeaVM prints wrong digits here. We print the shortest digits that give the same number back, like the JDK, which is more work.
- **Digits and Sieve** differ by less than 2 ms, and the fastest runs by 0.4 and 1.3 ms. That is about the noise between runs.

**Fib was 58 ms in milestone 1.** The code of `fib` is the same. Node 22 makes every call slower as soon as a module has a struct type: adding one unused struct to the old module gives the new time. In Node 24 both take the new time. Every program that prints now contains strings, so this cannot be avoided.

## 2026-12-23, milestone 1

| Compile time, ms | WebAssembly cold | warm | native cold | warm |
|---|---:|---:|---:|---:|
| Load the compiler | 0.35 | | | |
| Lex and parse | 1.44 | 0.15 | 0.08 | 0.05 |
| Check | 0.84 | 0.13 | 0.06 | 0.03 |
| Link | 0.14 | 0.02 | 0.01 | under 0.01 |
| Emit | 0.38 | 0.06 | 0.04 | 0.02 |
| **Whole compilation** | **2.86** | **0.37** | **0.19** | **0.10** |

The budget for this milestone is 5 ms. Cold runs are slow mostly because the engine compiles each of our functions at its first use. Every compilation also reads the library's 15 KB of Java again, until milestone 2 stores it as trees. TeaVM needs 1,409 ms cold and 118 ms warm for typical Leet70 answers ([I1](research/i1-leet70-baseline.md)); those programs use more of Java than ours can yet, so the two are not directly comparable.

Size: 169,126 bytes for the WebAssembly build, 501,568 for the native one.

| Run time, ms, median of 5 | Qahwa | TeaVM | JDK, first call | Module: Qahwa | TeaVM |
|---|---:|---:|---:|---:|---:|
| Collatz | **110** | 186 | 86 | 683 | 20,142 |
| Digits | 30 | 30 | 19 | 845 | 20,891 |
| Fib | **59** | 182 | 23 | 592 | 19,995 |
| LongMix | 63 | **59** | 51 | 1,661 | 20,352 |
| Mandelbrot | 62 | **57** | 27 | 1,011 | 20,214 |
| PrintNumbers | **17** | 25, wrong output | 19 | 2,840 | 35,585 |
| Statics | **126** | 215 | 55 | 710 | 20,117 |
| SwitchLoop | **26** | 28 | 18 | 713 | 20,201 |

- **Changed after the first measurement:** a `switch` jumps straight from its value (SwitchLoop 43 to 26 ms); `/` and `%` by a power of two are shifts and masks (Collatz 187 to 110 ms).
- **Where TeaVM is faster:** Mandelbrot by 8%. A loop that tests its condition at the end took 53 ms there, but made Collatz 6% and SwitchLoop 15% slower, so we keep one simple form. LongMix is within the noise: the fastest runs are 58.7 and 56.2 ms.
- **Tried and left out:** multiplying instead of dividing by constants such as 10. It gained 11% on Digits on this processor. Try again on a server, where division may be slower.

## 2026-12-24, review fixes and size trimming

After fixing every milestone 1 review finding, the module embeds the library sources with their indentation and comments stripped at build time, and the plain error sentences live in the host loader rather than in the module. Shift counts that are constants are emitted as `i64.const` directly.

Compile time, ms (Apple M6, quiet machine; `tools/bench tools/speed/speed.mjs`):

| Compile time, ms | WebAssembly cold | warm | native cold | warm |
|---|---:|---:|---:|---:|
| Load the compiler | 0.36 | | | |
| Lex and parse | 1.43 | 0.15 | 0.08 | 0.05 |
| Check | 0.86 | 0.13 | 0.05 | 0.03 |
| Link | 0.15 | 0.03 | 0.01 | under 0.01 |
| Emit | 0.39 | 0.06 | 0.03 | 0.02 |
| **Whole compilation** | **2.88** | **0.37** | **0.17** | **0.10** |

WebAssembly module: **165,954 bytes** (was 169,126), under the 170 KB limit; native 501,584 bytes.

| Run time, ms, median of 5 | Qahwa | TeaVM | JDK, first call | Module: Qahwa | TeaVM |
|---|---:|---:|---:|---:|---:|
| Collatz | **110.4** | 185.1 | 83.4 | 690 | 20,142 |
| Digits | 30.2 | 30.3 | 19.4 | 852 | 20,891 |
| Fib | **58.4** | 185.6 | 22.1 | 599 | 19,995 |
| LongMix | **54.9** | 57.9 | 50.7 | 1,665 | 20,352 |
| Mandelbrot | 60.7 | **56.3** | 25.8 | 1,018 | 20,214 |
| PrintNumbers | **16.7** | 24.4 | 18.6 | 2,828 | 35,585 |
| Statics | **123.0** | 211.9 | 54.4 | 717 | 20,117 |
| SwitchLoop | **27.2** | 29.2 | 17.5 | 720 | 20,201 |

- **Changed:** constant shift counts now use `i64.const`; LongMix fell from 61.8 to 54.9 ms, ahead of TeaVM, and the module got smaller.
- **Still behind:** Mandelbrot is 4% to 8% slower across runs. Comparing generated modules shows why: TeaVM caches the `a*a` and `b*b` subexpressions from the loop condition into locals for the body and inlines `steps`; Qahwa does neither yet, and the gap is consistent with that. Digits is level.
- The other 17 programs in `experiments/baseline/bench/` use features milestone 2 has not built yet (`not supported yet`), so their rows are absent here.
