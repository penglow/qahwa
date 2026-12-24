# Speed and size

Measured on the development Mac (Apple M6) with Node 22.24.0 and `--liftoff-only`. Add new numbers above old ones, with the date and the reason for a change.

- Compile time and size: `tools/bench tools/speed/speed.mjs`. The input is `tools/speed/Main.java`, 4.8 KB. Cold means the first compilation in a fresh process, without starting Node: the median of 21 processes. Warm is the fastest of 200 later ones.
- Run time: `RESULT=bench-qahwa ENGINES=teavm,qahwa ROUNDS=5 tools/bench mise x node@22.24.0 java@temurin-25 -- node --liftoff-only experiments/baseline/bench.mjs` and the names of the programs. It needs a copy of Leet70 for TeaVM; see `experiments/baseline/README.md`.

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
