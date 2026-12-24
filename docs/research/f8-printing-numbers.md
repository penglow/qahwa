# F8. Printing and parsing double and float

Searched: 2026-12-23. Versions: Temurin 25, Node 22, Apple M6. Repeat every [measured] claim with `experiments/printing/run.sh` unless another command is named.

## Question

How should Qahwa's own library produce exactly the text of `Double.toString` and `Float.toString`, and read it back, in the least code?

## Short answer

Use the Schubfach method with **no table**: compute the one power of ten it needs, by repeated squaring in 192-bit arithmetic. One routine serves `double` and `float`. The prototype had no mismatch with the JDK in 10 million random values of each type or in any special case. The same power routine also drives parsing. Printing `double` compiles from Rust to a 2,158-byte WebAssembly module, and one print costs about 0.1 to 2 µs under Liftoff.

## Evidence

### Java's rule

- [read] The result is the shortest decimal that rounds back to the value, but if one digit would be enough, Java picks the closest among decimals of one or two digits. Plain form for 10^-3 up to 10^7, `E` form otherwise ([Double.toString](https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/lang/Double.html#toString(double))).
- [measured] In Schubfach the two-digit rule needs one special case: subnormals too small to have two digits (below 3 units for `double`, 8 for `float`) are multiplied by 10 first. The other test is `s >= 100` before trying the shorter candidate.

### Correctness

- [measured] Printing: 0 mismatches in 10,000,000 random `double` and 10,000,000 random `float` bit patterns.
- [measured] 0 mismatches for all powers of two; 1 to 99 times every power of ten; the neighbors of both; the first 200,000 subnormals of each type; integers and two- and three-decimal numbers up to 200,000 steps; infinities, NaN and both zeros.
- [measured] The computed 126-bit power equals the exact one (by `BigInteger`) for all 661 exponents from -330 to 330. Printing needs no others, so this check covers every power it can use.
- [measured] Parsing: 0 mismatches as `double` and as `float` over 4 million random texts, the special values above, and almost 60,000 points, most of them exactly halfway between two values, with a text just above and just below each.
- [measured] The first version of the parser was wrong (it guessed a normalization shift, and missed an overflow). Random printed values alone rarely showed it; mixed `digits e exponent` texts did. Keep that kind of test.

### Hexadecimal text and error messages

- [measured] `CheckText.java`: 0 differences in 55 million calls, comparing the result or the exception with its message; 32 million of them throw. This includes 5.6 million hexadecimal texts with exact halfway points and subnormals (`CheckText 200000`; `run.sh` uses 50,000).
- [measured] Hexadecimal text needs no power of ten and no exact comparison: 15 digits, one bit for "something follows", and the rounding step that decimal text uses.
- [measured] Messages when reading `double` and `float`, in this order:

| Case | Message |
|---|---|
| null | a `NullPointerException`: `Cannot invoke "String.length()" because "in" is null` |
| nothing left after `trim()` | `empty String` |
| a second point, before any other wrong character | `multiple points` |
| anything else | `For input string: "..."`, with the text before `trim()` |

- [measured] In that last message, a text longer than 1,000 characters becomes its first 497, ` ... `, and its last 498. `Integer.parseInt` and the others never shorten.
- [measured] Messages when reading integers:

| Case | Message |
|---|---|
| null | `Cannot parse null string` (`decode` throws a `NullPointerException`) |
| wrong radix | `radix 1 less than Character.MIN_RADIX`, `radix 37 greater than Character.MAX_RADIX` |
| wrong character, or too large for `int` or `long` | `For input string: "x"`, plus ` under radix 16` unless the radix is 10 |
| too large for `short` or `byte` | `Value out of range. Value:"300" Radix:10`; for `decode`, `Value 300 out of range from input 300` |
| unsigned, with a minus | `Illegal leading minus sign on unsigned string -1.` |
| unsigned, too large | `String value 4294967296 exceeds range of unsigned int.`, unless a wrong character comes first |
| part of a text (`parseInt(s, from, to, radix)`) | `Error at index 2 in: "12x"`, counted from `from` |
| `decode`, sign after the prefix | `Sign character in wrong position` |
| `decode`, empty text | `Zero length string` |

### Size

- [measured] Printing is about 1,150 bytes of JVM bytecode, the power routine included, and has 0 bytes of tables.
- [measured] The same method for `double`, written in Rust (`opt-level=s`), is a 2,158-byte WebAssembly module in total: layout of the text, NaN and infinities included, `float` and parsing not included. Over 40,000 values its digits equal JavaScript's. This port was not compared with the JDK directly. Repeat: `experiments/printing/wasm/run.sh`.
- [guessed] A 584-byte compact table would therefore add about a quarter to the size, less the code that computes the powers.

### Speed, against the JDK after warm-up

Minimum / median of 15 rounds of 50,000 values. The machine was busy.

| | prototype | JDK |
|---|---|---|
| print random bit patterns (new power almost every time) | 344 / 795 ns | 41 / 55 ns |
| print amounts such as 1234.56 | 82 / 116 ns | 28 / 34 ns |
| print values between 1 and 2 (power remembered) | 36 / 41 ns | 25 / 28 ns |
| parse amounts | 58 / 65 ns | 23 / 27 ns |

[measured] The WebAssembly module under `node --liftoff-only`, minimum / median of 15 rounds of 20,000 values: random bit patterns 1,199 / 2,141 ns, amounts 108 / 175 ns. The first call took 113 µs, once, probably including lazy compilation; the second, with a new power, took 2 µs.

[measured] The table above holds HotSpot numbers, not Liftoff numbers. They show the cost of computing the power: the prototype remembers only the last one.

## The candidates

| Method | Table for `double` | Code | Verdict |
|---|---|---|---|
| Schubfach (Giulietti) | 617 powers x 16 = 9,872 bytes [arithmetic]; 0 when computed [measured] | small: three wide multiplications, no search | **use, computed** |
| Dragonbox (Jeon) | 9,904 bytes full, 584 compact; compact is about 20% slower ([README](https://github.com/jk-jeon/dragonbox)) [read] | more cases than Schubfach [guessed] | faster, but more code |
| Ryu (Adams) | about 10 KB, with smaller variants [guessed] | digit-removal loop, two power tables [guessed] | no advantage here |
| Grisu with fallback | about 1 KB [guessed] | needs a second exact algorithm for the values it rejects | most code |
| Big integers only | 0 | short, but needs big-integer multiply, compare and subtract; many steps for large exponents [guessed] | second choice |

Only Schubfach was built. The papers were not opened in this session: the method was written from knowledge of the Schubfach paper, and the [guessed] cells need checking before anyone relies on them.

## Where the frontier is

Dragonbox and Schubfach are the fast methods. Match their output, not their speed: about 10 KB of table would be 3% of the 0.3 MB limit, to save at most about 2 µs per number.

## Who chose differently

- JavaScript's own formatter picks one digit where Java wants two, and has no `float` form ([F6](f6-library-algorithms.md)). Calling the host is not enough.

## What it means for Qahwa

1. Port `Num.java`'s design: one `text` routine with format parameters, one 192-bit multiply, one `pow10`. No tables.
2. Remember the last power used. If a program that prints many numbers shows up as slow, add a small cache filled at run time (16 bytes per exponent). It costs no download size.
3. Return digits and exponent from one inner routine, so that `%f`, `StringBuilder.append` and `println` share it.
4. Parsing: the same `pow10`, using the first 18 digits. If digits were dropped, round both `w` and `w + 1`; equal results are final. Only the rest needs an exact comparison.
5. That exact comparison uses `BigDecimal` in the prototype. Qahwa needs a small big-integer compare for it, included only when `parseDouble` is reachable.
6. Error messages follow the two tables above; `Ints.java` is the model for integers.
7. Milestone 1, step 7: reuse `Check.java`'s value sets, and check all 661 powers exactly.

## Still unknown

- Size and speed in Qahwa's own output. The WebAssembly numbers come from Rust with linear memory, not from WasmGC arrays.
- WebAssembly size of `float` printing (expected to be small, since the routine is shared) and of parsing.
- Size of the exact comparison for long inputs.
- The sub-range overloads with a null text or a wrong range, and the messages of the unsigned ones, were probed but are not in the model.
- All 2^32 `float` values. At the measured rate this takes under 20 minutes on one core; run it once on the ported version.
