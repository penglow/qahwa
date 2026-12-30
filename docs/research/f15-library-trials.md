# Library trials: BigInteger, BigDecimal, regex, and java.time

## What follows from it

- **The everyday part of all four fits.** The trials cost 24.9 KB, or 21.5 KB if `java.util.regex` replaces our own small `qahwa/Pattern.java`. They leave out things that ordinary programs use: `ChronoUnit.between`, `\p{Alpha}` and its family, `StringBuffer` in `Matcher`, `sqrt`, some messages. With these about 30 KB is a fair estimate.
- **Everything of `java.time` does not fit.** The estimate for all members of the four parts is 47 to 69 KB, and time zones would add their table of rules on top. The finished compiler may have 650 KB (665,600 bytes).
- **Recommended:** `BigInteger`, `BigDecimal` and `java.util.regex` whole, `java.time` as local dates and times, `Duration`, `Period`, `Instant` and the formatter, without time zones, offsets and other calendars.
- **The stored library may not grow past 256 KB unpacked** until the table of distances in `packed.rs` gets four more places; `pack.rs` stops the build if it does.
- **Initializers in the library.** Static fields of the library get their values when the program starts, in the order of `lib/files`, not when a class is first used. A constant that needs one of another class has to come after it in that list. A user's program cannot notice, but the trials ran into it (`MathContext` and `RoundingMode`).
- The code of the trials is on the branch `feature/library-trials` and is not merged. Another program of our own found three more small differences there: `\p{..}`, the mark under the message for `(a`, and the text for 29 February in a year without one.

## The report

All four parts were implemented as working trials on branch `feature/library-trials` (from `main` at `7047f63`), built with `tools/build`, and tested against JDK 25 with `tools/compare/program` (each part has functional, edge/error, and 5,000-operation seeded random checksum tests). All 19 test programs passed with `0 differ`.

Baseline `compiler/target/qahwa.wasm` (`wc -c`): **614,041 bytes** (limit: 665,600 bytes; 51,559 bytes free). After all four trials: **638,896 bytes** (+24,855 bytes, 26,704 bytes free). Stored `library.bin` size is 150,948 bytes.

| Part | Members covered | Bytes measured | Est. full part | Module size (vs ctrl) | Notes |
| --- | ---: | ---: | ---: | ---: | --- |
| `BigInteger` | 57 | +4,353 | ~6,000–7,500 | 28,123 B (859 B) | 1 file, 810 lines; Knuth D; Karatsuba ~+250–350 B |
| `BigDecimal` | 86 | +3,605 | ~5,000–6,500 | 41,650 B (13,692 B) | 3 files, 743 lines; incl. `MathContext`, `RoundingMode` |
| `java.util.regex` | 76 | +7,075 | ~11,000–15,000 | 76,467 B (13,975 B) | 4 files, 1,668 lines; -3,369 B if replacing `qahwa/Pattern.java` (net +3,706 B) |
| `java.time` | 269 | +9,822 | ~25,000–40,000 | 27,344 B (11,556 B) | 11 files, 1,753 lines; local date/time, ISO + `ofPattern` |
| **Total** | **488** | **+24,855** | **~47,000–69,000** | — | Net +21,486 B if `qahwa/Pattern.java` is removed |

All byte counts are deltas in `compiler/target/qahwa.wasm` measured with `wc -c` after `tools/build`. Compile and run times were measured with `tools/bench` (median of 15 compiles via `tools/qahwac compile`, 10 runs via `node@22 --liftoff-only host/run.mjs`):

| Part | Compile ms (ctrl) | Run ms (ctrl) | Tests run (`tools/compare/program`) |
| --- | ---: | ---: | --- |
| `BigInteger` | 10.56 (11.20) | 73.89 (65.30) | 7 programs (incl. 5,000-op random), 0 differ |
| `BigDecimal` | 11.76 (10.76) | 72.27 (69.80) | 4 programs (incl. 5,000-op random), 0 differ |
| `java.util.regex` | 10.63 (7.43) | 72.69 (69.91) | 4 programs (incl. 5,000-op random), 0 differ |
| `java.time` | 9.83 (9.25) | 72.99 (76.85) | 4 programs (incl. 5,000-op random), 0 differ |

Node startup dominates short runs (~50–70 ms on this machine); `BigIntRandom.java` (5,000 mixed operations up to 200 bits) compiled to 33,410 B and ran in 59.69 ms median.

## BigInteger (`b512847`)

- **Design:** Little-endian unsigned `int[]` magnitude with no trailing zero words and `signum` (`-1`, `0`, `1`). Arithmetic uses schoolbook multiplication and Knuth's Algorithm D (`divMag`, using `Long.divideUnsigned`, `Long.remainderUnsigned`, and `Integer.numberOfLeadingZeros`). Shifts, two's-complement bit ops (`and`, `or`, `xor`, `andNot`, `not`, `testBit`, `setBit`, `clearBit`, `flipBit`, `bitCount`, `bitLength`, `getLowestSetBit`), `toByteArray`, `gcd`, `modInverse`, `pow`, `modPow`, chunked base 2–36 parsing and `toString`, `isProbablePrime` (trial division by small primes + Miller-Rabin), `nextProbablePrime`, `probablePrime`, `intValueExact`, `longValueExact`, `floatValue`, `doubleValue`.
- **Karatsuba estimate:** At ~5.4 packed bytes/line, a compact Karatsuba multiplier (~45–55 lines reusing add/sub helpers) would add roughly 250–350 bytes to `qahwa.wasm`.
- **Left out:** Karatsuba/Toom-Cook/Burnikel-Ziegler, `sqrt`/`sqrtAndRemainder`, `byteValueExact`/`shortValueExact`, `parallelMultiply`, sub-range `byte[]` constructors, serialization, and `BigInteger.hashCode()` parity (unspecified by Javadoc).
- **What surprised me:** Calling `Math.log` only to estimate `estWords` in `BigInteger(String, int)` pulled `Sun.java` into every compiled user module using `BigInteger`. Replacing it with `Integer.numberOfLeadingZeros` added 9 bytes to `qahwa.wasm` (618,385 → 618,394) but shrank `UseBigInt.wasm` by 753 bytes (28,862 → 28,109 B; final re-run 28,123 B).

## BigDecimal (`08355a6`)

- **Design:** Built directly on `BigInteger` (`intVal`, `scale`, lazy `prec`), plus `MathContext` and `RoundingMode`. Covers all 8 rounding modes, exact terminating `divide` (strips `gcd` and factors of 2 and 5), `divide` with scale/mode/`MathContext`, `divideToIntegralValue`, `divideAndRemainder`, `remainder`, `pow` (including negative exponents with `MathContext`), `setScale`, `stripTrailingZeros`, `movePointLeft`/`Right`, `scaleByPowerOfTen`, exact IEEE-754 `BigDecimal(double)`, `valueOf`, `toString`, `toPlainString`, `toEngineeringString`, and exact conversions.
- **Left out:** `sqrt`, `ulp`, `precision` fast-path for `long` (compact `long` fast path omitted), `BigDecimal(char[], ..., MathContext)` edge checks, `byteValueExact`/`shortValueExact`, and `floatValue`/`doubleValue` direct bit conversion (delegates to `parseDouble(toString())`).
- **What surprised me:**
  1. **Static initializer ordering bug in Qahwa:** When a library class (`MathContext` or `BigDecimal`) reads static final fields of an enum (`RoundingMode`) or another library class (`BigInteger`) in its `<clinit>`, Qahwa can run the dependent `<clinit>` first, seeing `null`. Workaround in the trial: store primitive `int mode` in `MathContext` with lazy `getRoundingMode()`, make `BigDecimal.tenPow` lazy, and construct `BigDecimal.ZERO/ONE/TWO/TEN` via `new BigInteger("...")` without reading `BigInteger.EMPTY` or `BigInteger.ZERO`.
  2. JDK `divide(divisor, MathContext)` only strips trailing zeros toward preferred scale when the division is **exact**; rounded results keep all `precision` digits (caught by `BigDecRandom`).
  3. JDK `divideToIntegralValue` never discards non-zero integer digits for negative preferred scale, and `0E-7.toEngineeringString()` formats as `0.0E-6` (caught by `BigDecRandom` and `BigDecEdge`).

## java.util.regex (`830a315`)

- **Design:** Backtracking matcher over a compiled single-class `Node` tree (avoids per-node subclasses to save size). Supports capturing/non-capturing/named (`(?<name>...)`) and atomic (`(?>...)`) groups, greedy/lazy/possessive quantifiers (`*`, `+`, `?`, `{n,m}`), lookahead and lookbehind (fixed, bounded, and variable-width with capture commit), numbered and named back references, anchors (`^`, `$`, `\A`, `\Z`, `\z`, `\b`, `\B`, `\G`), inline and scoped flags (`idmsuxU`), character classes with nesting and `&&` intersection, `\Q...\E`, `\R`, `\xHH`, `\x{...}`, `\uHHHH`, `\0ooo`, `PatternSyntaxException`, `MatchResult`, `Matcher.find`/`matches`/`lookingAt`/`replaceAll`/`replaceFirst` (string and `Function`), `appendReplacement`/`appendTail` (`StringBuilder`), `quoteReplacement`, `region`/`anchoringBounds`/`transparentBounds`, `hitEnd`, `results()`, `split`, `splitAsStream`, `asPredicate`/`asMatchPredicate`.
- **Replacing `qahwa/Pattern.java`:** Measured by removing `qahwa/Pattern.java` from `lib/files` and pointing `String.java` and `ScannerRegex.java` at `java.util.regex.Pattern`, rebuilding with `tools/build`: `qahwa.wasm` dropped from **629,074** to **625,705 bytes** (**-3,369 bytes**). Net cost of upgrading to `java.util.regex` is **+3,706 bytes**.
- **Left out:** `CANON_EQ` normalization, POSIX/Unicode script classes (`\p{...}`), `StringBuffer` overloads (no `StringBuffer` in `lib/`), `splitWithDelimiters`, `requireEnd`, `toString()` on `Matcher`.
- **What surprised me:**
  1. **Packed distance limit hit:** Adding `java.util.regex` pushed the uncompressed stored library past 262,144 bytes, causing `compiler/pack.rs:94` to panic (`len is 37 but index is 37`). Raising `PLACES` in `compiler/src/packed.rs` from `1 + 36` to `1 + 40` fixed it.
  2. **Library scoping rules:** `lib/` files share a flat scope without imports, so `qahwa.Pattern` had to be renamed to `SmallPattern` while both existed. Also `store.rs` forbids autoboxing/unboxing (`store.rs:414`) and anonymous classes (`store.rs:712`) inside `lib/`.
  3. **User module size:** `UseRegex.wasm` is 76,467 bytes (vs 13,975 B ctrl) because named groups pull in `HashMap`, `Collections.unmodifiableMap`, `ArrayList`, streams, and `Unicode` tables.
  4. `PatternSyntaxException.getIndex()` reports the offending token index (off by 1 from our post-advance cursor until adjusted).

## java.time (`7cff0f2`)

- **Design:** 11 files (`LocalDate`, `LocalTime`, `LocalDateTime`, `Duration`, `Period`, `DayOfWeek`, `Month`, `ChronoUnit`, `DateTimeFormatter`, `DateTimeParseException`, `DateTimeException`). Dates use Howard Hinnant's civil-from-days and days-from-civil formulas. `DateTimeFormatter` supports `ISO_LOCAL_DATE`, `ISO_LOCAL_TIME`, `ISO_LOCAL_DATE_TIME`, `BASIC_ISO_DATE`, and `ofPattern` with `y`/`u`/`M`/`L`/`d`/`D`/`E`/`e`/`H`/`h`/`a`/`m`/`s`/`S`/`n`, quoted literals `'...'`, escaped `''`, and optional `[...]`. Enum caches (`DayOfWeek.ALL`, `Month.ALL`) and `DateTimeFormatter` constants avoid cross-class `<clinit>` dependencies.
- **Left out:** Time zones and offsets (`ZoneId`, `ZoneOffset`, `ZonedDateTime`, `OffsetDateTime`, `Instant`), `Clock`/`now()`, `Temporal`/`TemporalAdjuster` hierarchy, non-English locales, `DateTimeFormatterBuilder`, non-ISO chronologies, `parseBest`/`parseUnresolved`, and `Period`/`Duration` overflow paths for extreme values. The full `java.time` API including zone rules (tzdb) is far larger than the 25–40 KB estimate above for non-tzdb classes.
- **What surprised me:**
  1. `LocalTime.toString()` prints `07:09:18.500`, whereas `DateTimeFormatter.ISO_LOCAL_TIME.format(t)` strips trailing zeros (`07:09:18.5`); caught by `TimeFormat.java`.
  2. `LocalDate.toString()` pads years below 1000 to 4 digits (`0500-03-05`, `-0050-01-01`).
  3. Despite having 269 public members across 11 files, `UseTime.wasm` is only 27,344 bytes because `java.time` pulls in no heavy collection or Unicode dependencies.
