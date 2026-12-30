# Milestone 5: streams, formatting, input and the rest of the everyday library

After this milestone an ordinary Java program of one or a few files finds the library classes it needs: collections of every usual kind, streams, formatted text, random numbers, clocks and input. Other projects can use the compiler from the command line, from Node and from a browser. The design is in [design.md](design.md), sections 3, 5 and 8. The research is in [A1](research/a1-method-calls-and-inference.md) (inference; its traces T1 to T6 use streams), [F6](research/f6-library-algorithms.md) and [F9](research/f9-more-library-behaviour.md) (sorted and linked maps, queues, `Random`), [F1](research/f1-optimizations.md) (speed of streams), [D3](research/d3-built-in-operations.md) (what the host provides). The state of each step is in [status.md](status.md).

**Qahwa is a compiler for everybody, not a part of Leet70.** Abdullah said so again on 2026-12-29 ([decision 21](decisions.md)). The first plan called this milestone "Leet70's questions"; here Leet70 is one user among others, whose programs have to keep working. Whenever there is a choice, take what is right for Java programs in general. Nothing in the compiler, the library or the host files may know Leet70.

**Where the code starts from:**

- The compiler starts the `main` of the first file. There is no way to name another class, as `java Name` does; step 2 adds it.
- A program cannot read input: `System.in` is not there.
- 9 of the 50 student programs that run need enums, records or sealed classes. They wait for milestone 6. Another 12 need only what this milestone brings.
- Leet70's 25 reference answers, tried with a copy on 2026-12-29: 22 pass all their cases if the class to start comes first. The others need `String.getBytes` and probably `format`; streams; and `instanceof` with a variable. All of that is everyday Java and comes with the steps below.
- The compiler has 567,254 bytes. A first compilation takes 9.0 ms; the target is 9, so there is no room left. Later ones take 2.6 ms; the target is 3.

**In**

- **Use by others:** the name of the class to start; input; host files that work in Node and in a browser, with a page that shows how.
- **Language:** `instanceof` with a type and a variable, with all rules about where the variable is known. It is brought forward from milestone 6, because it is common in ordinary programs and small.
- **Collections:** `LinkedHashMap` (also in access order and with `removeEldestEntry`), `LinkedHashSet`, `SortedMap`, `NavigableMap`, `TreeMap`, `SortedSet`, `NavigableSet`, `TreeSet`, `ArrayDeque`, `AbstractQueue`, `PriorityQueue`, `Vector` as far as `Stack` needs it, `Stack`, and the methods of `Collections` for them.
- **Streams:** `Stream`, `IntStream`, `LongStream`, `DoubleStream`, `Collectors`, `Collector.of`, `Optional` and its three relatives, the three summary classes, and `stream()`, `chars()`, `Arrays.stream`, `Random.ints` and the like.
- **Input:** `System.in`, `InputStream`, `Scanner`, and `BufferedReader` over `InputStreamReader`, as far as programs use them to read text and numbers. Files stay out.
- **Text and numbers:** `String.format`, `formatted`, `printf`, `StringJoiner`, `getBytes`, `new String(bytes)`, `Locale` as a name to pass on (`US`, `ENGLISH`, `ROOT`), `Random`, `Math.random`, `Collections.shuffle`, `System.nanoTime`, `System.currentTimeMillis`.

**Out, with a clear "not supported yet" error:** enums, records, sealed classes, record patterns and patterns in `switch` (milestone 6), and so also `EnumMap`, `Collector.Characteristics` and what needs them; `BigInteger`, `BigDecimal`, `BitSet`, `java.time`, dates in `format`, `Spliterator` and `StreamSupport`. `parallel()` and `parallelStream()` are accepted and run one after the other, which the documentation allows. Threads and files stay out for now. `BigInteger` and `BigDecimal` belong to a complete compiler; they come after milestone 6 if the size allows, so write down what they would take.

Each step ends with a command that proves it. Everything from the earlier milestones must keep passing. Each step from 4 to 10 also teaches the random programs its own feature, with runs of a minute or less.

| # | Step | Done when |
|---|---|---|
| 1 | Research and tests first. Answer the questions below in one note. Then write `tests/streams`, `tests/collections`, `tests/format` and `tests/patterns`, and small programs with errors, by JLS 6.3.1, 14.30.1, 15.20.2 and the public documentation of the classes | recorded from the JDK; `RULES.md` in each folder has a test or a named gap for every rule |
| 2 | The class to start can be named: `compile(files, {main})` in `host/compiler.mjs`, `--main` for `qahwac`. Without a name the first file starts, as now | tests with several files and several `main` methods, also a wrong name, a class without `main` and a class in a package, behave like `java -cp . NAME` |
| 3 | Room before growth: the members of a library class are read only when a program uses the class, and the stored library is packed more tightly. Both change the same code (`store.rs`, `stored.rs`) | the modules of all tests are the same byte for byte as before (`tools/compare/stored`); the first compilation takes at most 8 ms on a machine where it takes 9.0 today; the compiler is smaller than 560 KB |
| 4 | `instanceof` with a variable: where the variable is known (`&&`, `\|\|`, `!`, `?:`, `if` with a way out, loops), `final`, the errors for types that cannot fit or always fit, erased types | the snippets agree with `javac`; `tests/student/InstanceofPatterns` passes; `programs.py` and `objects.py` write such tests |
| 5 | `LinkedHashMap`, `LinkedHashSet`, `ArrayDeque`, `PriorityQueue`, `Stack` | `tools/compare/methods` sends a million random operations through every method and agrees with the JDK, the order and the calls of comparators included; `tools/api check` agrees |
| 6 | `TreeMap`, `TreeSet` and their views (`headMap`, `descendingMap`, `pollFirstEntry` and the others) | the same, also for the views, for keys out of range, and for changes during a loop |
| 7 | `Random`, `shuffle`, clocks, `StringJoiner`, bytes and texts, then `format` and `printf` | `tools/compare/run` has a new comparison with random formats and values, wrong formats included, and shows no difference in a million lines; seeded `Random` gives the JDK's numbers |
| 8 | Inference with streams: collectors inside collectors, `Collectors.toMap` and `groupingBy` with constructors, `IntStream` next to `Stream`, long chains | T1 to T6 have `javac`'s types; `tools/fuzz/calls.py` writes chains of stream calls and shows no new kind of difference; a chain of 1,000 calls and 200 nested collectors ends within the limits (`tools/fuzz/hostile.py`) |
| 9 | Streams run: evaluated one element at a time and only as far as needed, `sorted` and `distinct` with their waiting, `flatMap` and `iterate` that stop early, a stream used twice, `null` from an `Optional` | `tools/compare/methods Streams` builds random chains, notes every call of every function and agrees with the JDK, order included; failures in functions have the JDK's type, message and lines of the program |
| 10 | Input: `System.in`, `Scanner`, `BufferedReader`. The host gives the bytes when the program asks for them; a host without input gives none | `tools/compare/run` compares random texts read in every way with the JDK, wrong numbers and the end of the input included; a program that waits for a line shows its question first |
| 11 | At least 100 whole programs of many kinds, written by us, of 50 to 300 lines: algorithms, text tools that read input, simulations, small games, data processing with streams, class designs, and answers in the style of students. About a third of them are wrong: errors of the compiler, exceptions, wrong results. Up to 20 may use enums and records; those are recorded now and wait for milestone 6 | `tests/programs` agree with the JDK in output, exit status and first error; what differed is fixed and has a test of its own |
| 12 | Speed: `StreamChain` and `TreeMapOrder`, formatting, and a choice of the programs of step 11 from source to result, next to TeaVM and the JDK; the time of each stage; the slowest part profiled | numbers in [speed.md](speed.md); the targets of 9 and 3 ms hold; each case where TeaVM is faster is fixed or explained |
| 13 | Use by others: a page `docs/embedding.md` with the interface of the compiler and of the programs, and small examples for the command line, Node and a browser. Then one check with one of the users: `tools/leet70` compiles and runs what Leet70 sends, from a copy whose place is in `$LEET70`, and prints numbers only | the examples run in a check; `tools/leet70` says 25 of 25, and the starter code fails where it fails with the JDK. The check is not part of `tools/check`, so nobody needs Leet70 to work on Qahwa. Nothing in Leet70 is changed |
| 14 | Review by someone who did not write it: one job for the checker, one for the library and the generated code | serious findings are fixed, each with a test |
| 15 | `docs/api.md`, the design, the README, the status and the sizes brought up to date | `tools/check` passes |

These programs must pass at the end, because they need nothing from milestone 6: `BankAccounts`, `BfsGrid`, `BracketMatcher`, `FormatTable`, `InstanceofPatterns`, `MatrixRotate`, `SetOps`, `Shapes`, `StreamBasics`, `StudentGrades`, `TreeMapLeaderboard` and `WordCount` of `tests/student`, and `StreamChain` and `TreeMapOrder` of `experiments/baseline/bench`. The list comes from a search for names in the programs. If one needs something else after all, say so in the status.

**Order:** step 3 before the library grows. Step 8 before 9. Steps 4, 5, 6, 7 and 10 do not depend on each other. Step 9 needs 5, because collectors make maps, and `groupingBy` with `TreeMap` needs 6. Step 11 needs all steps before it.

**Questions for step 1**

1. A search for newer work, with its date: running streams without an optimizing compiler, joining the steps of a chain, storing libraries in small form.
2. What programs can see of how streams run: the order of calls in `peek`, `sorted`, `limit`, `flatMap`, `takeWhile`, `skip` and `concat`; which steps the JDK leaves out, for example `peek` or `map` before `count`; when a stream counts as used; the messages when it is used twice. Use only the documentation and experiments.
3. A failure inside a stream has 10 to 20 lines of the JDK's own classes in its trace. Copying them means copying how the JDK is built inside. **Default: leave them out** and say so under "Known problems". The exception, its message and the program's own lines must be right.
4. `format`: `%e`, `%g`, `%a`, `%,d`, `%(d`, rounding of `%.nf`, widths, the exceptions for wrong formats and their messages. F6 and F9 did not try these.
5. `TreeMap`: which keys the comparator sees, in which order, for removal, navigation and views. F9 only has `put` and `get`.
6. The unseeded `Random` and `Math.random`: where the seed comes from. The compiled program can only ask its host. The clocks need two functions of the host already, but a host may give a clock that stands still, so decide whether a function of its own is better.
7. How input reaches a program that runs in one go: Node can wait for a line, a browser page cannot. Find out what a worker can do, and what others do.
8. `Scanner`: what it takes as a number, what stays in the input after a wrong one, and `nextLine` after `nextInt`.
9. What the errors about variables in `instanceof` are, and their order among the other errors of flow.

**Random programs.** No hour-long runs in this milestone ([decision 20](decisions.md)).

**Size.** The compiler has 567 KB. The finished one may have 650 KB ([decision 18](decisions.md)). That leaves 83 KB for this milestone and the next one, so it has to be planned tightly:

| Part | Estimate | Basis |
|---|---:|---|
| Library: about 760 members, 60 of them for input | +62 KB | the 1,397 members of today take 82 bytes each |
| `format` | +5 KB | guess; [E9](research/e9-library-code-size.md) has 6 for it with the printing of `double`, which is there |
| `instanceof` with a variable | +4 KB | guess |
| What tests and reviews find in the checker | +6 KB | it was 7 in milestone 4 |
| Packing the stored library, and reading it late | -14 KB, **got -40 KB** | estimate of milestone 3; counted after step 3: 528,735 bytes |
| **After this milestone** | **about 630 KB** | |
| Milestone 6: enums, records, patterns | +40 KB | guess |
| Savings known besides packing | -5 to -8 KB | Rust's iterators in fewer forms |
| **Finished compiler** | **about 665 KB** | **15 KB too much** |

So:

- **760 members, not everything the JDK has.** The classes above have about 1,000. Leave out what ordinary programs do not call, such as most of `Vector`; each one left out stays "not supported yet" and is listed in [api.md](api.md). Streams of `long` and `double` share their code with those of `int` and objects where that is not slower.
- `tools/check` keeps a limit, 575 KB now. It goes down to 560 in step 3, and then up step by step, with the reason written here. **At the end of this milestone it is 630 KB at most.** If that does not hold, look for savings before going on to milestone 6.
- Count after steps 3, 6, 7 and 9, and write the numbers next to this table. New code also brings more of Rust's library (19 KB in milestone 4), so prefer writing things in the library's Java to writing them in the compiler.
- Milestone 6 needs about 15 KB more of savings than we know today. Write down each one you see on the way.
- Tell Abdullah at once if the finished compiler will not fit in 650 KB after all. Do not drop a feature of the language for it without asking.

**Counted after step 3 (2026-12-29): 529 KB.** The library is packed as gzip does it, which saves 44 KB instead of about 10, and a new member costs about 50 bytes instead of 82. So the 760 members should take about 40 KB instead of 62, this milestone should end near 585 KB, and the finished compiler near 620. The limit in `tools/check` was 535 KB until the library grew.

**Counted after steps 4 to 7 (2026-12-29): 565 KB.** About 540 new members and their classes took 30 KB, and `instanceof` with a variable 5.8 instead of 4. `TreeMap` and `TreeSet` with their views are 8 KB of it. The limit is 570 KB now.

**Counted after steps 8 to 11 (2026-12-29): 577 KB** (591,296 bytes). Streams, `Collectors`, spliterators and the synchronized collections took 12 KB. The limit is 590 KB (605,000 bytes) now, which leaves room for the repairs of the review.

**Counted after the first repairs of the review (2026-12-29): 582 KB** (596,148 bytes), 48 KB under the 630 KB of the table. With the 40 KB planned for milestone 6 the finished compiler takes about 622 KB, so it should fit in 650 KB. That number for milestone 6 is still a guess.

**Counted at the end (2026-12-30): 587 KB** (601,181 bytes), 43 KB under the 630 KB of the table. The last repairs took 5 KB. The finished compiler should take about 627 KB, with the same guess for milestone 6.

**The first compilation did not get faster**, so the goal of 8 ms from 9.0 is missed: it takes as long as before. Reading members late saves 0.35 ms in every compilation (2.4 ms instead of 2.7 for the 4.8 KB program), but the first one also unpacks the library, which takes 0.6 to 0.8. A test showed what the first one is made of: about 6 of its 9 ms are the engine translating our own code, 60% of which runs in every compilation. With fewer, larger functions (1,190 instead of 1,750) it took the same time. What a host can do: compile an empty class right after loading the compiler. Then the first real compilation has most of that behind it. Step 13 documents it.

**Risks**

| Risk | Plan |
|---|---|
| Streams bring many small classes and functions into every program that uses them, so modules get large and compiling them slow | Measure a program with one short chain as soon as step 9 runs: at most 45 KB, and at most 3 ms more than the same program with a loop. Fewer classes with more cases beat many classes |
| Inference for nested collectors has rules that no text describes, as method references had | Step 8 is only about types, with `calls.py` from the start. Rare kinds go to "Known problems" with their frequency |
| Copying the JDK's order of calls leads to copying its code | Only documentation and experiments. Code by another model that looks like OpenJDK's is not used, as with `HashMap` in milestone 4 |
| Reading library classes late changes which error comes first, or the order of functions in modules | `tools/compare/stored` compares every module byte for byte |
| Leet70's content ends up in this repository | `tools/leet70` prints numbers only, no names and no text, and the copy lies outside. It takes the names of the questions from the copy and looks for them in the files that git tracks |
| Programs written by a model that knows our tests are all alike | Half of them by a model that has seen neither the compiler nor `tests/`, from a list of tasks and typical mistakes |
