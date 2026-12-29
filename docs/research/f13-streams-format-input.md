# F13. What milestone 5 needs to know

Searched: 2026-12-29. Versions: Temurin 25.0.5.1, Node 22.24. Repeat the measurements with [`experiments/everyday`](../../experiments/everyday/README.md). No library source was opened.

## Question

The nine questions of step 1 in [milestone-5.md](../milestone-5.md).

## Short answer

Streams push one element at a time through a chain of small objects. Nearly every rule that a program can see follows from that, plus three facts about the source: is its size known, is it sorted, are its elements distinct. `format` rounds the shortest decimal text of a number, half up. Input is a function of the host that may wait. Lines of the JDK's own classes inside streams are left out.

## 1. Newer work

- **Joining the steps of a chain.** A tool of May 2026 merges neighbouring `map` and `filter` calls in bytecode into one `mapMulti` ([arXiv 2605.02691](https://arxiv.org/abs/2605.02691)). A library for OCaml and Scala guarantees complete joining without help from a compiler, by generating code ([arXiv 2412.15768](https://arxiv.org/abs/2412.15768), revised February 2026). [read: summaries only] Both make code at compile time for each chain. We keep that as an idea for milestone 7 ([F1](f1-optimizations.md)): the calls must run correctly first.
- **Waiting for input in WebAssembly.** The interface that lets a module wait for a promise (JSPI) is in Chrome and Edge since version 137; Firefox and Safari were not there for everybody ([caniuse](https://caniuse.com/wf-wasm-jspi)). [read] A worker can wait with `Atomics.wait` on shared memory everywhere, if the page is sent with two security headers ([MDN](https://developer.mozilla.org/en-US/docs/Web/JavaScript/Guide/Agent_communication_and_coordination)). [read]
- **Libraries in small form:** nothing newer than [E9](e9-library-code-size.md) was looked for; step 3 measures our own.

## 2. How streams run, as programs see it

All [measured] with `StreamProbe.java`.

- Each element goes through the whole chain before the next one starts. `sorted` waits for all of them; what comes after it then runs element by element.
- **Stopping early.** After each element the source asks whether somebody still wants more. `limit(3)` stops right after the third element, `takeWhile` after the first one that fails. This also stops the inner stream of `flatMap`, and what an `iterate` or `generate` would make next.
- With `iterator()`, one element of the source goes through the whole chain, and what comes out waits in a buffer. So with `flatMap` a whole inner stream runs at once.
- **`count` runs nothing if the size is known**: for arrays, collections, ranges, `Stream.of`, `chars`, and after `map`, `peek`, `sorted`, `boxed`, `limit`, `skip`, `concat` of such. After `filter`, `distinct`, `flatMap`, `takeWhile` or with `iterate` it runs everything.
- `sorted()` does nothing on a source that is sorted in natural order (`TreeSet`, an earlier `sorted()`), but `sorted(Comparator.naturalOrder())` does. `distinct()` does nothing on a set; behind `sorted()` it only compares neighbours.
- `limit(0)` runs nothing. `skip(0)` gives back the same stream. `toArray(IntFunction)` asks for the array before the first element if the size is known, else at the end.
- `collect` with three functions and `reduce` with three never call the last one, which joins parts.
- **Used twice:** every method that makes a new stream or ends the chain fails with `IllegalStateException: stream has already been operated upon or closed`. `sequential`, `parallel`, `unordered` and `isParallel` do not check, and `onClose` gives back the same stream but checks. A wrong argument (`map(null)`, `limit(-1)`) is found before, so the stream stays usable.
- **Changes during a loop:** `ArrayList` notices them after the last element, unless the chain can stop early: then after each element.
- `findFirst`, `findAny`, `max`, `min` and `reduce` throw a `NullPointerException` if the result is null.

## 3. Traces

A failure inside a stream has 10 to 20 lines of the JDK's classes. **Left out**, as the plan suggests; it goes to "Known problems". The program's own lines are right.

## 4. `format`

All [measured] with `FormatProbe.java`.

- `%f` and `%e` round the digits of `Double.toString`, half up, so `%.2f` of 1.005 is `1.01`. A `float` is first made a `double`. More digits than there are become zeros.
- `%g` rounds to the precision first, then uses `%f` from 0.0001 to below 10^precision, else `%e`. Precision 0 counts as 1.
- `%,d` groups by three. Zeros for `%0` come after the sign and are not grouped: `%,010d` of 1234 is `000001,234`.
- `%x` of a negative `byte`, `short` or `int` shows it in its own width.
- `%s`, `%b`, `%h`, `%S` take any value; `null` is `null`, and `false` for `%b`.
- The format is read completely before anything is written, so mistakes in its form come before those about arguments. Each has its own exception; the messages are in the output of the probe.
- With `US`, `ENGLISH`, `ROOT` and `null` as the locale the text is the same. `GERMANY` differs, and is left out.

## 5. `TreeMap`

[measured] with `TreeCalls.java`. A search always asks `compare(searched, key in the tree)`, from the root down.

- `floorKey`, `lowerKey` and the others go down the same path and then up; they never ask twice.
- `put` into an empty map asks `compare(key, key)`; so does making `headMap(k)` or `tailMap(k)`. `subMap(a, b)` asks `compare(a, b)`.
- Each call on a view first asks about its ends: the lower end first, then the upper one.
- `remove` asks like `get`. Changing the tree asks nothing.
- Copying from a sorted map with the same comparator asks nothing.

## 6. Random numbers and time

[decided] A program can import three new functions: `clock(kind)`, `random()` and `read(at, count)`. A random number of its own, instead of one made from the clock, because a host may give a clock that stands still. A module imports only those it uses. A host can replace each of them.

## 7. Input

[decided] `read(at, count)` puts bytes into the module's memory and returns how many, or 0 at the end; it may wait. The program writes out its text before it asks. In Node this is a read from the standard input. In a browser the program runs in a worker, and the page either gives the whole input before it starts, or the worker waits with `Atomics.wait`. Without such a function the input is empty.

## 8. `Scanner`

[measured] with `ScanProbe.java`.

- Numbers: an optional `+` or `-`, digits, or groups of three with commas (`1,234`, not `1234,567` nor `0,123`). `nextDouble` also takes a point, an exponent, `NaN` and `Infinity`, not `0x10` or `1.5f`.
- A wrong one stays in the input, and the exception has no message: `InputMismatchException`. Only a number that is too large has one: `For input string: "2147483648"`.
- `nextLine` after `nextInt` gives the rest of that line. Lines end with `\n`, `\r\n`, `\r`, U+2028, U+2029 or U+0085.
- Without input: `NoSuchElementException`, for `nextLine` with `No line found`.

## 9. Variables of `instanceof`

[measured] 113 statements. The scope is what JLS 6.3.1 says. A name outside its scope is simply unknown: `cant.resolve.location`. Two variables of one name in one condition are `match.binding.exists` at the second one, or at the operator if they come together there. A type that cannot fit is `prob.found.req` at the expression, an erased one `instanceof.reifiable.not.safe`, both at the expression's place. Primitive types are a feature that is not final: `preview.feature.disabled.plural`. An `s instanceof String t` that always fits is allowed.

## What it means for Qahwa

1. A stream is one object per call of the chain, and one small object per step that passes elements on. No step knows its source.
2. `format` works on the digits that `Double.toString` finds.
3. Three functions of the host; the list in the design grows from four to seven.

## Still unknown

- `Collectors` and `Optional` were not probed here; their tests record what they do.
