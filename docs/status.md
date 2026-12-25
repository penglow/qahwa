# Status

**Stage:** the design is approved. Milestone 1 is built and reviewed, and every review finding has a fix and a test; see [its plan](milestone-1.md). Milestone 2 is being built: steps 1 to 10 and 12 are done; the findings of the reviews of step 13 are fixed. Only the hour of random programs of step 11 is left, and it is put off. Milestone 3 is being built: steps 1 and 2 are done. This page is updated after every step.

## Milestone 1

| Step | State |
|---|---|
| 0 Rules | tests for numbers and control flow are listed by rule in `tests/*/RULES.md`; gaps are named there |
| 1 Test runner | done: `tools/tests`, 376 recorded programs, of which 265 are for this milestone |
| 2 One check command | done: `tools/check` takes about 50 seconds; it was shown to fail for a wrong result and for a size over the limit |
| 3 Lexer and parser | done for the whole grammar: accepts all valid test programs. `tools/fuzz/crash` compiled 30 million damaged programs in 10 minutes on 10 threads without a crash, a hang or an invalid module, and it does find faults planted on purpose. Of 2,500 randomly damaged programs, 36 gave another first syntax error than `javac` (`tools/fuzz/errors.py syntax`) |
| 5 Checker | done for this milestone: all 265 tests give `javac`'s answer; `tools/snippets check` compares 593 small programs (all the same, 167 use later features); the review fixes below added tests for definite assignment, switch typing, limits and error positions. A class that the JDK has and we do not is "not supported yet" |
| 4 WebAssembly writer, 6 Emit | done for this milestone: all 265 tests pass in Node 22, 24 and 26 with `--liftoff-only`; `tests/lines` has 65 programs about stack traces |
| 7 Printing numbers | done, by library code written in Java: 5.25 million lines from 8 runs of `tools/compare/Printing.java`, a million each of `double`, `float`, `long` and `int` among them, are the same as the JDK's |
| 8 Uncaught exceptions | done for division by zero, also inside static initializers, with traces; `StackOverflowError` comes from the host |
| 9 Host files | done: `host/program.mjs` runs a module, `host/run.mjs` is the command line for it, `host/compiler.mjs` runs the compiler's WebAssembly build. Both builds give the same bytes for all 395 Java files here (`tools/both-builds`) |
| 10 Program generator | done: `tools/fuzz/programs.py` writes random programs and compares output, exit status, traces and first errors with the JDK. The generator now includes boolean switches, switches with mixed result types and expressions spread over several lines. 10,800 programs with 2.3 million lines of output gave no difference (one program where `javac` itself wrote unverifiable bytecode is skipped). `tools/fuzz/reduce.py` shrinks a program that differs |
| 11 Speed history | done: [speed.md](speed.md). First compilation of 4.8 KB: 2.9 ms (budget 5). Compiled programs are faster than TeaVM's on 6 of 8 benchmarks, equal on 1 (Digits), and 8% slower on Mandelbrot alone. Size 166 KB, under the 170 KB limit; see [the plan](milestone-1.md) |
| 12 Review | done: the independent reviewer's 5 serious and 7 smaller findings were reproduced and fixed, each with a recorded test: boolean switch flow (`tests/flow/SwitchBoolExpr`, `BadSwitchBoolUnassigned`, `SwitchBoolYield`), mixed switch typing (`tests/numbers/SwitchMixedContext`), `long >>> long` folding (`LongUshrLong`, `BadLongUshrCase`), constant locals (`BadConstLocalUnassigned`, `BadConstLocalRead`, `BadConstCaseLabel`), WebAssembly compiler recovery (`tests/host/compiler-reuse.mjs`), 1024-frame traces (`tests/lines/DeepTrace`, `DeepInitTrace`), package names (`PackageTrace`), `?:` lines (`Line51`-`Line54`), negative literal positions (`BadNegative*TooLarge`), error keys (`tests/snippets.txt`), limits (`Bad*TooLarge`/`BadCodeTooLarge`), surrogate printing (`PrintSurrogates`), abstract instance main (`AbstractMain`), control-Z (`CtrlZ`) and long constant chains (`ForwardConstants`) |

## Milestone 2

The [plan](milestone-2.md) is written.

| Step | State |
|---|---|
| 1 Tests first | done: 46 programs in `tests/objects`, `tests/arrays` and `tests/strings`, 167 error cases in `tests/snippets.txt`, and [a table of rules and gaps](../tests/objects/RULES.md) |
| 2 Types, 3 Declarations, 4 Calls, 5 Flow for fields | the checker is done: `tools/snippets check` gives `javac`'s first error on 1,105 of 1,152 small programs, and the other 47 use later features. `tools/fuzz/calls.py` compares random class families with overloads: 24,000 programs (8 seeds) gave no difference, after checking replaced methods in `javac`'s order. `tools/compare/packages` checks what a class may use of a class in another package: 943 programs, no difference. Names that only the JDK has come from `compiler/src/jdk.bin`, written by `tools/jdk-names` |
| 6 Objects, 7 Reachability and calls, 8 Arrays | done: all 36 programs of `tests/objects` and `tests/arrays` pass in Node 22, 24 and 26 with `--liftoff-only`. `tests/host/unused.py` shows that five kinds of unused code add no byte |
| 9 Strings | done: all 12 programs of `tests/strings` pass. `tools/compare/methods Strings` sends random strings through every method of `String` and `StringBuilder` that we have: one million strings from 5 seeds gave the same results as the JDK. `methods Library` does it for the static methods of `Integer`, `Long`, `Double`, `Boolean`, `Character` (all 1,114,112 code points) and `Math`, and for `System.arraycopy`: 1.2 million rounds, no difference. `tools/compare/failures` compares 164 calls that fail: the message and the program's own lines are always the same |
| Size after step 9 | Abdullah set 400 KB for the finished compiler. The plain estimate is about 515 KB, so each part has a tighter budget and step 10 also shrank other parts; see [the plan](milestone-2.md) |
| 10 Stored library | done: `tools/compare/stored` compiles all 398 programs of `tests/` and `tools/compare` with the stored library and with its sources; the 225 modules are the same byte for byte. The compiler went from 379 to 271 KB. The first compilation of a small program takes 0.41 ms instead of 2.3, later ones 0.10 instead of 0.69 (native build) |
| 11 Random programs | `tools/fuzz/objects.py` writes random programs with class families, arrays and strings and compares output, traces and first errors with the JDK. The differences it found are fixed. The run of an hour on the reviewed code (seed 101) did not pass: it found another order of errors for a `void` argument, a builder of nearly 2^31 characters that the JDK allows, and two programs so slow that they ended the run and its counts were lost. These are fixed (143 more small programs), and the fuzzer now goes on after such a program. **Still open:** a full hour without a difference on the final code. Abdullah put it off on 2026-12-24. The final code has had 4,500 random programs without a difference (seed 402). To do it: `tools/fuzz/objects.py 3600 SEED 0`. With a mistake put into 30% of the programs, about 3 of 5,000 give another first error than `javac`, all for unusual broken syntax |
| 12 Speed | done: [speed.md](speed.md). Of 18 benchmarks we are faster than TeaVM on 14, level on Digits and Sieve, 8% slower on Mandelbrot, and slower on PrintDoubles, where TeaVM's output is wrong. First compilation of 4.8 KB: 5.1 ms (target 9). Compiler 290 KB |
| 13 Review | the two reviews are answered: one reviewer for the checker (24 findings), one for the generated code and the library (23 findings). All are fixed, each with a test in `tests/snippets.txt` (546 new small programs), `tools/compare/Failures.java` or `tests/`, except the ones listed under "Known problems" (names of classes, two error positions and similar rare cases). Among the serious ones: a constant read through a value started its class; `++` on the length of a counting loop left out a needed check; constructors with any number of arguments in a superclass gave a broken module; types inherited from two interfaces depended on the order of the file; imports accepted missing and private members. The first repair of each group was tried on about 520 variations of the reported programs. |
| 13 Second look | a third reviewer looked at the repairs. Its provider stopped it after six minutes, without a report, but its 13,000 small programs and its logs were kept, and the work went on from them. They and some more tests showed about 25 more kinds of differences, among them valid programs that were refused: `private static abstract class` inside a class, two imports of the same inherited type, three interfaces whose results a common subtype fits, and `super.x` for a protected field of another package. All are fixed with tests (253 more small programs, 6 failures, longer tests for strings and arrays), except the rare ones under "Known problems". Of its programs, 32 with `super.x = 1` before `super()` and 117 with cycles and imports still differ, both listed there. |
| 13 Third look | a fourth reviewer looked at those repairs with about 66,000 programs and found 11 kinds of differences. The worst was old: calling a method on a `final` local string that is a constant (`final String k = "ab"; k.length()`) gave a module that did not load, or a wrong result. The random programs never wrote such a variable; now they do, and they find that bug at once in the old compiler. The others were a valid static import that was refused, `StringBuilder.repeat(text, 1)` when the text changes the builder, and the order or kind of errors. All that could be reproduced are fixed, with 107 more small programs, 139 more with several packages and one more test for strings. One did not show with plain `javac` (when a constant local variable is interned). Of 6,000 random class families of that reviewer, 4 still give another first error. Nobody else has reviewed these last fixes |

## Milestone 3

The [plan](milestone-3.md) is written, with new measurements of lists and inner classes ([F10](research/f10-lists-and-inner-classes.md)) and a search for newer work (2026-12-24, nothing that changes the design).

| Step | State |
|---|---|
| 1 Tests first | done: 70 programs in `tests/boxes`, `tests/generics`, `tests/inner` and `tests/lists`, 454 more small programs in `tests/snippets.txt`, and [a table of rules and gaps](../tests/generics/RULES.md) |
| 2 Boxes | done: `Integer`, `Long`, `Double`, `Character`, `Boolean`, `Byte`, `Short` and `Float` are classes with objects under `Number`, with the JDK's shared small values, and values go into boxes and come out of them everywhere. 13 of the 16 programs in `tests/boxes` pass; Conversions, Overloads and OwnNumber use `Comparable<...>` and wait for step 5. `tools/snippets check`: 3,792 small programs, no difference, 448 use later features. `tools/compare/failures` has 191 new failures with boxes (what is null, and on which line): no difference. `tools/compare/methods Library` sends random values through the methods of the boxes. `tools/fuzz/calls.py` has overloads with boxes: 26,000 programs, no difference. The random programs use boxes, and found eight kinds of mistakes, all fixed; the last 8,850 gave no difference. The compiler has 309 KB, and the limit is now 312 |
| 3 Types | next |

## Done before

- Research: one note for every question in the original research list, plus the ones we added. Start at the [index](research/README.md).
- [Design](design.md), corrected after four reviews. The cases are kept in [reviews](reviews/) and become tests.
- [Decisions](decisions.md).

## Known problems

- Lines of the JDK's own code in a stack trace are only printed for `charAt`, `substring`, `subSequence`, `StringBuilder`'s `charAt`, `setCharAt` and `deleteCharAt`, `parseInt`, `parseLong`, `parseDouble` and the same for the other boxes, `valueOf` of a text, and `arraycopy`. For other methods of the library the trace starts with the program's own line.
- `split` understands the common part of regular expressions. Back references, flags such as `(?i)`, `\p{..}`, possessive loops and `&&` in classes stop the program with an `UnsupportedOperationException` that says so, and so do patterns that are wrong, where Java has a `PatternSyntaxException`. `\b` does not know the marks that stand on top of a letter.
- `toLowerCase` of a capital sigma decides about the end of a word by a simple rule. Next to Asian or rare scripts the JDK sometimes decides otherwise.
- `StringBuilder.capacity()` differs once a character above 255 was added.
- `Math.sin`, `cos` and the like give the results of `StrictMath`. The JDK's `Math` differs from it in the last bit for about 5% of all `sin` and `cos` on this Mac.
- `System.arraycopy` between two unrelated types of objects has the message for one wrong element.
- `getBytes`, `String.format`, `new String(bytes, charset)`, `System.nanoTime`, `currentTimeMillis` and `exit` are "not supported yet".

- A value whose type is a mix of several, such as `x ? a : b` for two classes with a common interface, is "not supported yet" where that mix matters.
- An array above about 1 GB, or a text above 536 million characters, ends with `OutOfMemoryError: Java heap space`. The JDK may still have room.
- Which strings are the same object can differ in rare cases: the names of classes (`getName() == "Main"`), texts of special numbers (`Double.toString(0) == "0.0"`), a dynamic string with the text of a constant in a static field that is interned before anything uses that field, and strings that the JDK has interned for itself, such as `"java"` and some texts of one character (we take all of one ASCII character).
- `getSimpleName` of a class whose own name has a `$` in it, such as `A$B`, gives only the part behind it.
- A class with more than 9,998 fields, a method with more than 50,000 variables, or a class with more than 60 superclasses is "not supported yet": the engines allow no more.
- `split` with a pattern that needs a table of more than 2 billion entries (text length times choices in the pattern) stops with an `UnsupportedOperationException`. A pattern that starts with half of a surrogate pair and goes on with other characters is never found in the middle of a pair; the JDK sometimes finds it.
- `super.x = 1` before `super()`, in a class that has its own field `x`: `javac` accepts it by mistake and the JVM then refuses the class. We report `cant.ref.before.ctor.called`.
- The message about null for a static field read through `T.super.x` names a method that `javac` adds (`T.access$001()`); we name the field.
- Looking back over several characters in `split`, as in `(?<=..)`, can end in the middle of a surrogate pair in other places than in the JDK.
- A `CharSequence` that appends more than 14 characters to the same `StringBuilder` it is being inserted into leaves other characters behind the inserted ones than in the JDK.
- `import java.util.*; import p.A.*;` with a class `A.List`: `javac` calls `List` ambiguous; we take `A.List`, because the JDK's class is not in our library yet. The error about a cycle such as `class T extends A.B {} class A extends T { static class B {} }` names the other class. An error in the members of a class whose types are imported with `import p.U.*` can come after the one for a missing static import. `"\uD83D\\u..."`, a backslash right behind an escaped first half of a pair, is an error in `javac` only.
- The JVM throws an `AbstractMethodError` when a superclass has a private method like an interface's default method. We call the default method.
- `javac` rejects a method with more than 64 KB of bytecode. We do not notice it.
- Where the JDK has an overload that our library lacks, the key of an error can differ (`cant.apply.symbols` instead of `cant.apply.symbol`).
- The first error can differ from `javac`'s for broken syntax such as `args.this`, `(p ? A A() : 5)`, `for (int.class : x)`, `(void) no`, `int 0e` or a stray `abstract` inside a method. Modifiers in the header of a record are not checked, because records come later. Neither are the initializers of a field that is declared twice.
- A call with a `void` argument, the wrong number of arguments and an error inside another argument: `javac` reports the inner error first, we report the `void` one. `int m = super();` gives another first error, too.
- In a class with a wrong method of its own and inherited methods whose results do not fit, the first error can be the other one of the two (4 of 6,000 random class families).
- A file that ends inside `int f(`, `(int`, `{ 1,` or `int f(int a,` with a space after it: `javac` reports the end of the file, we report the end of the last word.
- A `CharSequence` that adds a character above 255 to the builder it is being added to: the JDK leaves broken characters, we do not.
- A program that makes many texts of about 100 million characters can be much slower than with the JDK (one random program took 10 seconds instead of 0.8), because every character takes two bytes here and one there.
- When a broken variable declaration sits inside a `switch` expression that is itself a method argument, `javac` reports another position (sometimes 1:1) or another error first. We do not copy that.
- Output is collected in a buffer of 8 KB. If the host kills a program, what is still in the buffer is lost.
- The time to check and link a program, and the size of the whole library's code, are targets or estimates, not measurements.
- Nothing was tested on Linux or on a slow server.
- Timings come from one Mac that was running other work. Repeat the ones a decision depends on when the machine is quiet.
- The Eclipse compiler used for comparisons is only in `/tmp`; `experiments/javac-behavior/README.md` says how to get it again.
- `"a".value`: the JDK has a private field there, so `javac` says it is private; we say it does not exist.
- Plain error sentences are in `host/compiler.mjs`, not in the WebAssembly compiler module, to keep the module small; the module gives keys and the loader adds the sentences. The library Java sources are trimmed of indentation and comments when built; the comments are in `lib/README.md`.
