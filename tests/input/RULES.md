# Rules for input, readers and Scanner

Public members from the Java 25 API documentation of `System.in`, `InputStream`,
`ByteArrayInputStream`, `Reader`, `StringReader`, `InputStreamReader`, `BufferedReader`,
`Readable`, `Closeable`, `AutoCloseable`, `Scanner`, `InputMismatchException` and the small
`Buffer`/`CharBuffer` that custom `Readable` sources use. "Tests" names programs in
`tests/input`; a blank gap cell means a program calls or shows the member. Random texts and
number forms in every way are also compared by `tools/compare/Input.java`, and the host
behaviour is checked by `tests/host/input.mjs`.

## Input bytes and streams

| Class | Member | Tests | Gap |
|---|---|---|---|
| `System` | `in` field | SumUntilEnd, MenuLoop, NextIntThenNextLine, WordsCount, BufferedReaderSplit, CharByChar, EmptyInput, AccentsEmoji, BufferedReaderEmoji, StreamsReadAll, BufferedReaderLineEnds, ScannerLineEnds, ScannerDelimiters, ScannerNumbers, ReadersAndStreams, ScannerMissingNewline, ClosedAndErrors, UncaughtNextIntMismatch, UncaughtNextLineNoLine, UncaughtNextAtEnd, UncaughtOverflow | |
| `InputStream` | abstract `read()` | CharByChar, EmptyInput | |
| `InputStream` | `read(byte[])` | | gap: called through `readAllBytes` and `readNBytes`, not directly in `tests/input`; `tools/compare/Input.java` covers it |
| `InputStream` | `read(byte[], int, int)` | ReadersAndStreams | |
| `InputStream` | `readAllBytes()` | StreamsReadAll | |
| `InputStream` | `readNBytes(int)` | StreamsReadAll | |
| `InputStream` | `readNBytes(byte[], int, int)` | | gap: not called in `tests/input`; `tools/compare/Input.java` covers it |
| `InputStream` | `skip(long)` | ReadersAndStreams, EmptyInput | |
| `InputStream` | `skipNBytes(long)` | | gap: not called in `tests/input` |
| `InputStream` | `available()` | EmptyInput | |
| `InputStream` | `close()` | ReadersAndStreams | |
| `InputStream` | `markSupported()`, `mark(int)`, `reset()` | | gap: not called in `tests/input` |
| `InputStream` | `transferTo(OutputStream)`, `nullInputStream()` | | gap: not supported yet (no `OutputStream`) |
| `ByteArrayInputStream` | `ByteArrayInputStream(byte[])` | StreamsReadAll, ReadersAndStreams, EmptyInput | |
| `ByteArrayInputStream` | `ByteArrayInputStream(byte[], int, int)` | ReadersAndStreams | |
| `ByteArrayInputStream` | `read()`, `read(byte[], int, int)`, `skip(long)`, `available()`, `close()` | ReadersAndStreams, EmptyInput | |
| `ByteArrayInputStream` | `markSupported()`, `mark(int)`, `reset()` | | gap: not called in `tests/input` |
| `ByteArrayInputStream` | bad offset or length | | gap: not in `tests/input`; the JDK's quirky `count` and negative-offset errors were measured separately |

A host without `read` gives no bytes: `hasNext` and `read` see the end, `readLine` is null
(EmptyInput, `tests/host/input.mjs`). Before the host is asked for bytes, the output buffer
is flushed, so a question written with `print` is on the screen first (`tests/host/input.mjs`).

## Text readers

| Class | Member | Tests | Gap |
|---|---|---|---|
| `Reader` | `read()` | ReadersAndStreams, BufferedReaderEmoji | |
| `Reader` | `read(char[])` | | gap: not called directly in `tests/input`; `tools/compare/Input.java` covers it |
| `Reader` | `read(char[], int, int)` | ReadersAndStreams, BufferedReaderSplit | |
| `Reader` | `read(CharBuffer)` | ReadersAndStreams (custom `Readable`) | |
| `Reader` | `skip(long)`, `ready()`, `close()` | ReadersAndStreams, ClosedAndErrors, EmptyInput | |
| `Reader` | `markSupported()`, `mark(int)`, `reset()` | ReadersAndStreams (StringReader) | |
| `Reader` | `nullReader()`, `of(CharSequence)`, `readAllAsString()`, `readAllLines()`, `transferTo(Writer)` | | gap: not supported yet |
| `StringReader` | `StringReader(String)` | ReadersAndStreams | |
| `StringReader` | `read()`, `read(char[], int, int)`, `skip(long)`, `ready()`, `markSupported()`, `mark(int)`, `reset()`, `close()` | ReadersAndStreams, ClosedAndErrors | |
| `StringReader` | negative `skip`, null string, bounds errors | | gap: not in `tests/input`; checked separately |
| `InputStreamReader` | `InputStreamReader(InputStream)` | ReadersAndStreams, AccentsEmoji, BufferedReaderLineEnds, EmptyInput | |
| `InputStreamReader` | `InputStreamReader(InputStream, Charset)` | ReadersAndStreams | |
| `InputStreamReader` | `InputStreamReader(InputStream, String)` | BufferedReaderEmoji, ClosedAndErrors | |
| `InputStreamReader` | `InputStreamReader(InputStream, CharsetDecoder)` | | gap: not supported yet (no `CharsetDecoder`) |
| `InputStreamReader` | `read()`, `read(char[], int, int)`, `ready()`, `close()`, `getEncoding()` | ReadersAndStreams, BufferedReaderEmoji, BufferedReaderLineEnds, EmptyInput, ClosedAndErrors | |
| `InputStreamReader` | malformed UTF-8, and a character split between reads | ReadersAndStreams, BufferedReaderEmoji, AccentsEmoji | |
| `InputStreamReader` | other charsets (`US-ASCII`, `ISO-8859-1`, `UTF-16`, `UTF-16BE`, `UTF-16LE`) | | gap: not in `tests/input`; `tools/compare/Input.java` uses whole input in those charsets |
| `BufferedReader` | `BufferedReader(Reader)` | BufferedReaderSplit, BufferedReaderSplit, EmptyInput, ClosedAndErrors | |
| `BufferedReader` | `BufferedReader(Reader, int)` | BufferedReaderEmoji (2), BufferedReaderLineEnds (1), ReadersAndStreams (2) | |
| `BufferedReader` | `read()` | | gap: not called directly in `tests/input`; `tools/compare/Input.java` covers it |
| `BufferedReader` | `read(char[], int, int)` | ReadersAndStreams | |
| `BufferedReader` | `readLine()` | BufferedReaderSplit, BufferedReaderEmoji, BufferedReaderLineEnds, EmptyInput, ClosedAndErrors | |
| `BufferedReader` | `ready()` | EmptyInput, ReadersAndStreams | |
| `BufferedReader` | `skip(long)` | ReadersAndStreams, ClosedAndErrors | |
| `BufferedReader` | `close()` | ClosedAndErrors | |
| `BufferedReader` | `markSupported()`, `mark(int)`, `reset()` | | gap: not supported by our class (the JDK 25 reader supports marking; ours inherits the `Reader` refusals) |
| `BufferedReader` | `lines()` | | gap: `public native` wanted, but `java.util.stream.Stream` is not in the library yet |
| `BufferedReader` | `\n`, `\r`, `\r\n` line ends | BufferedReaderLineEnds | |
| `BufferedReader` | closed reader: `IOException: Stream closed` | ClosedAndErrors | |
| `Readable` | `read(CharBuffer)` | ReadersAndStreams (custom source to Scanner) | |
| `Closeable`, `AutoCloseable` | `close()` | ClosedAndErrors, ReadersAndStreams | |
| `Buffer`, `CharBuffer` | `allocate`, `put`, `get`, `remaining`, `position`, `flip`, `wrap` | ReadersAndStreams (`put`) | gap: only the small part that custom `Readable` sources use is implemented; most `Buffer`/`CharBuffer` methods are not there yet |

A reader does not ask the host for more input when it already has enough to answer: one
line is one host read for `System.in`, Scanner and BufferedReader (`tests/host/input.mjs`).
A surrogate pair is not split by `InputStreamReader.read(char[], int, int)` unless only one
char was asked for, and `BufferedReader.ready()` handles a pending `\r\n` like the JDK
(`tools/compare/Input.java`).

## Scanner

| Class | Member | Tests | Gap |
|---|---|---|---|
| `Scanner` | `Scanner(String)` | ScannerDelimiters, ScannerNumbers, ClosedAndErrors | |
| `Scanner` | `Scanner(InputStream)` | SumUntilEnd, MenuLoop, NextIntThenNextLine, WordsCount, EmptyInput, AccentsEmoji, ScannerLineEnds, ScannerMissingNewline, UncaughtNextIntMismatch, UncaughtNextLineNoLine, UncaughtNextAtEnd, UncaughtOverflow | |
| `Scanner` | `Scanner(InputStream, String)` | ClosedAndErrors | |
| `Scanner` | `Scanner(InputStream, Charset)` | | gap: not called in `tests/input` |
| `Scanner` | `Scanner(Readable)` | ReadersAndStreams | |
| `Scanner` | `Scanner(File)`, `Scanner(Path)`, `Scanner(ReadableByteChannel)` and charset variants | | gap: not supported yet (those types are not in the library) |
| `Scanner` | `hasNext()`, `next()` | MenuLoop, WordsCount, ScannerDelimiters, AccentsEmoji, EmptyInput, ClosedAndErrors, UncaughtNextAtEnd | |
| `Scanner` | `hasNextLine()`, `nextLine()` | NextIntThenNextLine, ScannerLineEnds, ScannerMissingNewline, EmptyInput, UncaughtNextLineNoLine | |
| `Scanner` | `hasNextInt()`, `nextInt()` | SumUntilEnd, MenuLoop, NextIntThenNextLine, ScannerNumbers, UncaughtNextIntMismatch, UncaughtOverflow | |
| `Scanner` | `hasNextInt(int)`, `nextInt(int radix)` | ScannerNumbers, ClosedAndErrors | |
| `Scanner` | `hasNextLong()`, `nextLong()` | ScannerNumbers | |
| `Scanner` | `hasNextShort()`, `nextShort()` | ScannerNumbers | |
| `Scanner` | `hasNextByte()`, `nextByte()` | ScannerNumbers | |
| `Scanner` | `hasNextDouble()`, `nextDouble()` | ScannerNumbers | |
| `Scanner` | `hasNextFloat()`, `nextFloat()` | ScannerNumbers | |
| `Scanner` | `hasNextBoolean()`, `nextBoolean()` | ScannerNumbers | |
| `Scanner` | `useDelimiter(String)` | ScannerDelimiters, ClosedAndErrors | |
| `Scanner` | `useLocale(Locale)` | ScannerNumbers, ClosedAndErrors | |
| `Scanner` | `close()` | ClosedAndErrors, `tools/compare/Input.java` | |
| `Scanner` | `hasNextByte(int)`, `nextByte(int)`, `hasNextShort(int)`, `nextShort(int)`, `hasNextLong(int)`, `nextLong(int)` | | gap: `public native` (not supported yet) |
| `Scanner` | `hasNext(String)`, `next(String)`, `skip(String)`, `findInLine(String)`, `findWithinHorizon(String, int)`, `useRadix(int)`, `radix()`, `locale()`, `reset()`, `ioException()`, `remove()` | | gap: `public native` (not supported yet) |
| `Scanner` | Pattern overloads (`hasNext(Pattern)`, `next(Pattern)`, `skip(Pattern)`, `findInLine(Pattern)`, `findWithinHorizon(Pattern, int)`, `useDelimiter(Pattern)`, `delimiter()`), `match()`, `findAll(...)`, `tokens()` | | gap: not supported yet (`java.util.regex.Pattern`, `MatchResult` and `Stream` are not in the library) |
| `Scanner` | `nextBigInteger(...)`, `hasNextBigInteger(...)`, `nextBigDecimal()`, `hasNextBigDecimal()` | | gap: not supported yet (no `BigInteger` or `BigDecimal`) |
| `Scanner` | `toString()` | | gap: not there yet; a `native` override of `toString` is linked by Qahwa even when only an object of the class is made, so it could not stay `public native` |
| `Scanner` | `useDelimiter` regular expressions beyond what `qahwa.Pattern` reads | | gap: uses the same regular expression engine as `String.split`; unsupported expressions refuse with `UnsupportedOperationException` |
| `Scanner` | `Locale` other than `US`, `ENGLISH`, `UK`, `ROOT` | | gap: those four number texts are the same and `tools/compare/Input.java` uses `US`; `Locale` has no other constants yet |

### Numbers and tokens

| Rule | Tests | Gap |
|---|---|---|
| An integer has an optional `+` or `-`, digits, or groups of three after commas (`1,234`, not `1234,567` and not `0,123` for ASCII zero) | SumUntilEnd, ScannerNumbers, `tools/compare/Input.java` | |
| Non-ASCII decimal digits work (`\u0665`) | ScannerNumbers, `tools/compare/Input.java` | |
| `int`, `long`, `short` and `byte` limits; too large gives `InputMismatchException` with `For input string: "..."` or `Value out of range...`, and the token stays in the input | MenuLoop, ScannerNumbers, UncaughtOverflow, `tools/compare/Input.java` | |
| A number with the wrong form gives `InputMismatchException` without a message and stays in the input | MenuLoop, UncaughtNextIntMismatch, `tools/compare/Input.java` | |
| `nextInt(radix)`: digits are decimal or letters valid in that radix; commas are dropped; bad radix gives `IllegalArgumentException: radix:N` | ScannerNumbers, ClosedAndErrors, `tools/compare/Input.java` | |
| `nextDouble` and `nextFloat` take a point, an exponent, grouping commas and `NaN`/`Infinity` with an optional sign, not `0x10` or `1.5f` | ScannerNumbers, `tools/compare/Input.java` | |
| `nextBoolean` takes true or false in any case | ScannerNumbers | |
| Lines end with `\n`, `\r\n`, `\r`, U+2028, U+2029 or U+0085 | ScannerLineEnds, BufferedReaderLineEnds, `tools/compare/Input.java` | |
| `nextLine` after `nextInt` gives the rest of that line | NextIntThenNextLine | |
| No input gives `NoSuchElementException`, and `nextLine` says `No line found` | EmptyInput, UncaughtNextIntMismatch, UncaughtNextLineNoLine, UncaughtNextAtEnd | |
| Closed Scanner throws `IllegalStateException: Scanner closed`; `nextLine` after `hasNextLine` and `close` returns the cached line once | ClosedAndErrors, `tools/compare/Input.java` | |
| `useDelimiter` uses one delimiter match per token, so `,` keeps empty tokens between commas; empty matches split into single characters | ScannerDelimiters, `tools/compare/Input.java` | |
| A successful `hasNextX` caches its token; `nextInt` uses it through a delimiter change, including the JDK's default-radix fallback after a failed numeric `hasNext` | | gap: only checked by `tools/compare/Input.java` |

## Programs with other results

| Program | Kind | Shows |
|---|---|---|
| SumUntilEnd, WordsCount, CharByChar, BufferedReaderSplit, StreamsReadAll | runs | reading to the end, words, bytes one at a time, lines split by commas, whole input as bytes |
| MenuLoop, ScannerNumbers, ScannerDelimiters, ReadersAndStreams, ScannerMissingNewline, BufferedReaderEmoji, AccentsEmoji | runs | wrong input in a menu, every number type, delimiters, reader edges, a missing final newline, accents and emoji |
| EmptyInput, ClosedAndErrors | runs | empty host input, closed readers and Scanner, bad radix, null arguments |
| UncaughtNextIntMismatch, UncaughtNextLineNoLine, UncaughtNextAtEnd, UncaughtOverflow | uncaught exception | exit 1 with the JDK's trace lines for Scanner's `nextInt`, `nextLine` and `next` failures |
| `tests/host/input.mjs` | host script | a question is written before the host read; one read per line through `System.in`, Scanner and BufferedReader; a host without `read` gives no input |
| `tools/compare/Input.java` | random comparison | about 97,000 lines per seed: every number form, wrong ones, limits, line ends, empty lines, tabs, non-ASCII, missing newlines, empty input, delimiters, Scanner caches, slow readers and charsets |
