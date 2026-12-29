# Rules for format, text bytes and random

Public members from the Java 25 API documentation of `String.format`, `String.formatted`,
`PrintStream.printf`, `PrintStream.format`, the conversions and flags of `java.util.Formatter`,
the format exceptions, `StringJoiner`, `String.join`, `String.getBytes`, the byte-array
constructors of `String`, `StandardCharsets`, `Locale`, `Random`, `Collections.shuffle`,
`Math.random` and the clocks of `System`. "Tests" names programs in `tests/format`; a blank
gap cell means a program calls or shows the member. Every program cell was checked by searching
the source or the recorded output for the member, conversion, flag or exception.

## Ways to format

| Class | Member | Tests | Gap |
|---|---|---|---|
| `String` | `format(String, Object...)` | FormatBasics, FormatFlags, FormatIndexes, FormatIntegers, FormatFloats, FormatText, FormatExceptionsA, FormatExceptionsB, FormatPartial, UncaughtFormat | |
| `String` | `format(Locale, String, Object...)` | FormatLocale | |
| `String` | `formatted(Object...)` | FormatBasics | |
| `PrintStream` | `printf(String, Object...)` | FormatBasics, FormatPartial, StudentTable, StudentReceipt, StudentDice, StudentHistogram, StudentGrades, StudentTemperature | |
| `PrintStream` | `printf(Locale, String, Object...)` | FormatLocale | |
| `PrintStream` | `format(String, Object...)` | FormatBasics, FormatPartial | |
| `PrintStream` | `format(Locale, String, Object...)` | FormatLocale | |

## Conversions

| Conversion | Meaning | Tests | Gap |
|---|---|---|---|
| `%d` | decimal integer | FormatBasics, FormatFlags, FormatIndexes, FormatIntegers, FormatLocale, FormatExceptionsA, FormatExceptionsB, FormatPartial, UncaughtFormat, StudentTable, StudentDice, StudentGrades, StudentTemperature | |
| `%x` | hexadecimal integer | FormatBasics, FormatFlags, FormatIntegers, FormatExceptionsA, FormatExceptionsB | |
| `%X` | hexadecimal integer, upper case | FormatBasics, FormatFlags, FormatIntegers | |
| `%o` | octal integer | FormatBasics, FormatFlags, FormatIntegers, FormatExceptionsA | |
| `%f` | decimal floating point | FormatBasics, FormatFlags, FormatFloats, FormatLocale, FormatExceptionsA, StudentReceipt, StudentGrades, StudentTable | |
| `%e` | scientific floating point | FormatBasics, FormatFlags, FormatFloats, FormatLocale, FormatExceptionsA | |
| `%E` | scientific floating point, upper case | FormatBasics, FormatFlags, FormatFloats | |
| `%g` | general floating point | FormatBasics, FormatFloats, FormatLocale, FormatExceptionsB | |
| `%G` | general floating point, upper case | FormatBasics, FormatFloats | |
| `%a` | hexadecimal floating point | FormatBasics, FormatFloats, FormatExceptionsB | |
| `%A` | hexadecimal floating point, upper case | FormatFloats | |
| `%s` | text | FormatBasics, FormatFlags, FormatIndexes, FormatLocale, FormatText, FormatExceptionsA, FormatExceptionsB, FormatPartial | |
| `%S` | text, upper case | FormatBasics, FormatLocale, FormatText | |
| `%c` | character | FormatBasics, FormatLocale, FormatText, FormatExceptionsA, FormatExceptionsB | |
| `%C` | character, upper case | FormatBasics, FormatText | |
| `%b` | boolean or true | FormatBasics, FormatText, FormatExceptionsB | |
| `%B` | boolean or TRUE | FormatBasics, FormatText | |
| `%h` | hash code in hex | FormatBasics, FormatIndexes, FormatText | |
| `%H` | hash code in hex, upper case | FormatBasics, FormatText | |
| `%n` | line break | FormatBasics, FormatText, FormatPartial, StudentTable, StudentReceipt, StudentDice, StudentHistogram, StudentGrades, StudentTemperature | |
| `%` (`%%`) | percent sign | FormatBasics, FormatText, FormatExceptionsA, FormatExceptionsB, StudentGrades | |
| `%t...`, `%T...` | date and time | | gap: date and time conversions are not tested |
| `BigInteger` arguments to `%d`, `%x`, `%X`, `%o` | | | gap: `BigInteger` is not tested |

## Flags, width, precision and indexes

| Item | Syntax | Tests | Gap |
|---|---|---|---|
| `-` flag | left justify | FormatBasics, FormatFlags, FormatIndexes, FormatText, FormatExceptionsA, FormatExceptionsB, StudentTable, StudentHistogram, StudentReceipt, StudentGrades | |
| `#` flag | alternate form | FormatFlags, FormatFloats, FormatExceptionsB | |
| `+` flag | always show sign | FormatFlags, FormatFloats, FormatIntegers, FormatLocale, FormatExceptionsB | |
| space flag | space before positive numbers | FormatFlags, FormatFloats, FormatIntegers, FormatExceptionsB | |
| `0` flag | zero padding | FormatFlags, FormatFloats, FormatIntegers, FormatLocale, FormatExceptionsA, FormatExceptionsB | |
| `,` flag | grouping separator | FormatFlags, FormatFloats, FormatIntegers, FormatLocale, FormatExceptionsA, FormatExceptionsB | |
| `(` flag | parentheses for negative numbers | FormatFlags, FormatFloats, FormatIntegers, FormatLocale | |
| width | minimum field width | FormatFlags, FormatIndexes, FormatIntegers, FormatText, FormatLocale, StudentTable | |
| precision | digits or characters | FormatFlags, FormatIndexes, FormatFloats, FormatText, FormatLocale, FormatExceptionsB | |
| `%n$` | explicit argument index | FormatIndexes, FormatExceptionsA, FormatExceptionsB | |
| `%<` | reuse the previous argument | FormatIndexes, FormatExceptionsA | |
| `%t` flags and width | date and time | | gap: date and time conversions are not tested |

## Exceptions

| Exception | Tests | Gap |
|---|---|---|
| `UnknownFormatConversionException` | FormatExceptionsA, FormatPartial | |
| `MissingFormatArgumentException` | FormatExceptionsA, FormatPartial | |
| `IllegalFormatConversionException` | FormatExceptionsA, FormatPartial, UncaughtFormat | |
| `MissingFormatWidthException` | FormatExceptionsA | |
| `FormatFlagsConversionMismatchException` | FormatExceptionsB | |
| `IllegalFormatPrecisionException` | FormatExceptionsB | |
| `IllegalFormatWidthException` | FormatExceptionsB | |
| `IllegalFormatFlagsException` | FormatExceptionsB | |
| `DuplicateFormatFlagsException` | FormatExceptionsB | |
| `IllegalFormatCodePointException` | FormatExceptionsB | |
| `IllegalFormatArgumentIndexException` | FormatExceptionsB | |
| `IllegalArgumentException` from `Random` bounds | RandomInts, UncaughtRandom | |
| null format string, null argument array, null locale | | gap: null format and null argument array are not tested; null locale is tested in FormatLocale |

## Text joining

| Class | Member | Tests | Gap |
|---|---|---|---|
| `StringJoiner` | `StringJoiner(CharSequence)` | Joiner | |
| `StringJoiner` | `StringJoiner(CharSequence, CharSequence, CharSequence)` | Joiner | |
| `StringJoiner` | `add(CharSequence)` | Joiner | |
| `StringJoiner` | `merge(StringJoiner)` | Joiner | |
| `StringJoiner` | `length()` | Joiner | |
| `StringJoiner` | `setEmptyValue(CharSequence)` | Joiner | |
| `StringJoiner` | `toString()` | Joiner | |
| `StringJoiner` | `setEmptyValue(null)`, `merge(null)` | | gap: null arguments for these calls are not tested |
| `String` | `join(CharSequence, CharSequence...)` | Join | |
| `String` | `join(CharSequence, Iterable<? extends CharSequence>)` | Join | |
| `String` | `join` with null delimiter, null array or null iterable | | gap: these null cases are not tested |

## Bytes and charsets

| Class | Member | Tests | Gap |
|---|---|---|---|
| `String` | `getBytes()` | BytesUtf8 | |
| `String` | `getBytes(Charset)` | BytesUtf8, BytesCharsets, BytesBroken | |
| `String` | `getBytes(String)` | | gap: charset names are not used in tests |
| `String` | `String(byte[])` | BytesUtf8 | |
| `String` | `String(byte[], Charset)` | BytesUtf8, BytesCharsets, BytesBroken | |
| `String` | `String(byte[], int, int)` | BytesCharsets | |
| `String` | `String(byte[], int, int, Charset)` | BytesCharsets | |
| `String` | `String(byte[], String)`, `String(byte[], int, int, String)` | | gap: charset names are not used in tests |
| `String` | `codePointAt(int)` | BytesBroken | |
| `String` | `codePointCount(int, int)` | BytesBroken | |
| `StandardCharsets` | `UTF_8` field | BytesUtf8, BytesCharsets, BytesBroken | |
| `StandardCharsets` | `US_ASCII` field | BytesCharsets, BytesBroken | |
| `StandardCharsets` | `ISO_8859_1` field | BytesCharsets, BytesBroken | |
| `StandardCharsets` | `UTF_16` field | BytesCharsets, BytesBroken | |
| `StandardCharsets` | `UTF_16BE`, `UTF_16LE` fields | | gap: not tested, only `UTF_16` is named |
| `Locale` | `US`, `ENGLISH`, `ROOT` fields | FormatLocale | |
| `Locale` | null `Locale` argument | FormatLocale | |
| `Locale` | `getLanguage()` | FormatLocale | |
| `Locale` | other locales with different number text | | gap: not tested, the task asks for locales with the same text |

## Random, shuffle and clocks

| Class | Member | Tests | Gap |
|---|---|---|---|
| `Random` | `Random(long)` | RandomInts, RandomFloats, RandomShuffle, StudentDice, StudentHistogram, UncaughtRandom | |
| `Random` | `Random()` | RandomShuffle | |
| `Random` | `nextInt()` | RandomInts | |
| `Random` | `nextInt(int)` | RandomInts, RandomShuffle, StudentDice, StudentHistogram, UncaughtRandom | |
| `Random` | `nextInt(int, int)` | RandomInts | |
| `Random` | `nextLong()` | RandomInts | |
| `Random` | `nextDouble()` | RandomFloats, RandomShuffle | |
| `Random` | `nextFloat()` | RandomFloats | |
| `Random` | `nextBoolean()` | RandomFloats | |
| `Random` | `nextGaussian()` | RandomFloats | |
| `Random` | `nextBytes(byte[])` | RandomFloats | |
| `Random` | `setSeed(long)` | RandomInts, RandomFloats | |
| `Random` | stream methods (`ints`, `longs`, `doubles`) | | gap: streams are not allowed in tests |
| `Collections` | `shuffle(List, Random)` | RandomShuffle | |
| `Collections` | `shuffle(List)` | RandomShuffle | |
| `Math` | `random()` | RandomShuffle | |
| `System` | `nanoTime()` | RandomShuffle | |
| `System` | `currentTimeMillis()` | RandomShuffle | |

## Programs with other results

| Program | Kind | Shows |
|---|---|---|
| StudentTable, StudentReceipt, StudentDice, StudentHistogram, StudentGrades, StudentTemperature | runs | student-style tables, receipt, dice, histogram, grade report and temperature table |
| UncaughtFormat | uncaught exception | exit 1 after printing `before`, with the text of the `IllegalFormatConversionException` |
| UncaughtRandom | uncaught exception | exit 1, `IllegalArgumentException` from `nextInt(0)` after printing one roll |
| BadCharsetType | compile error | one error: `String` cannot be converted to `Charset` |
| BadFormatAssign | compile error | one error: `String` cannot be converted to `int` |
| BadFormatCall | compile error | one error: no suitable `String.format` method for `(int, String)` |
| BadJoinType | compile error | one error: no suitable `String.join` method for `(String, int, int)` |
