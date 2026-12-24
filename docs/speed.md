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
