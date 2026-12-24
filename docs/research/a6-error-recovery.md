# A6: stopping one mistake from causing many errors

Searched: 23 Dec 2026. Versions: Temurin 25.0.5.1+2, ECJ 3.47.0, TypeScript 5.9.3 source, rustc development guide (main branch).

## Question

How do good compilers stop one mistake from producing many errors? How do `javac`'s stages hide each other's errors? What should Qahwa print?

## Short answer

Use one special "error type" that is compatible with everything and that can only be created by reporting an error. Then copy `javac`'s stages: syntax errors stop everything else, and any error stops flow analysis from then on.

`javac` is already good at this: 195 of 227 typical student mistakes give exactly one error. Qahwa can beat it in three places: a missing superclass (7 errors), a mistake inside a lambda in a stream chain (3), and the same unknown name repeated (5).

## Evidence

Repeat with the command in [experiments/javac-behavior/README.md](../../experiments/javac-behavior/README.md). Raw results are in its `results/` folder.

### How javac's stages gate each other **[measured]**, `phases.out`

| First problem | Still reported | Hidden |
|---|---|---|
| Syntax error, in any file | other syntax errors | every type and flow error, in all files |
| Bad import, unknown superclass, duplicate class or method, inheritance cycle | type errors in method bodies | flow errors |
| Type error | other type errors, in all classes | flow errors in that top-level class and all later ones |
| Flow error | other flow errors in that class, type errors in later classes | flow errors in later classes |

- **Order.** Each top-level class is type checked and then flow checked before the next one starts. With classes ordered flow error, type error, flow error, type error, `javac` prints errors 1, 2 and 4.
- **Nested classes** count as part of their top-level class.
- **Flow errors** are: missing return, unreachable code, uninitialized variables, unreported exceptions, captured variables that change, and switches that are not exhaustive. All of these can appear together.
- **Not flow errors, though they look like it:** a missing return inside a lambda, a dominated `case`, a duplicate `case`, and assigning to a `final` variable that has an initializer.
- **Hidden option.** `-XDshould-stop.ifError=FLOW` makes flow analysis run after type errors. The default is what students and tests see.
- **Limit.** `javac` prints at most 100 errors and then says how many there were (150 in our test).
- **Position.** Errors do not always come out in source order. In `g(h(), k(), "a" - 1)` the error at column 19 is printed before those at columns 5 and 10.

### How many errors one mistake gives **[measured]**

`students.txt` has 228 programs. One compiles; the other 227 each contain one typical mistake.

| Errors printed | 1 | 2 | 3 | 4 | 5 | 6 |
|---|---:|---:|---:|---:|---:|---:|
| javac, programs | 195 | 22 | 8 | 1 | 1 | 0 |
| ECJ, programs | 199 | 20 | 3 | 3 | 1 | 1 |

Of the 32 programs where `javac` prints more than one error, 18 are syntax errors. The most common first errors are a type mismatch (36), an unknown method (17) and a missing token (16).

`cascades.txt` puts one mistake where many later lines depend on it:

| Mistake | javac | ECJ |
|---|---:|---:|
| `var v = foo();` with `foo` unknown, then 6 uses of `v` | 1 | 8 |
| Local of unknown type, then 5 uses of it | 1 | 2 |
| Unknown type argument, `List<Foo>`, then 3 uses | 1 | 1 |
| Unknown method in a lambda passed to `map`, then `toList()` | 2 | 2 |
| Misspelled method in the first lambda of a longer stream chain | 3 | 2 |
| Uninitialized variable read 3 times | 1 | 3 |
| Three unreachable statements | 1 | 1 |
| Unreported exception on 3 calls | 3 | 3 |
| One unknown variable used 5 times | 5 | 5 |
| Unknown superclass, then inherited members and `@Override` | 7 | 7 |

What the table shows about `javac`:

- An unresolved name gets an error type, and nothing that touches it is reported.
- A variable of a known type keeps that type when its initializer is wrong. In `int x = "a"; String s = x;` both lines are reported, and both are real mistakes.
- A variable counts as assigned after the first "might not have been initialized" error.
- The error type gets lost in inference. When a lambda body fails, `map` returns `Stream<Object>`, and later calls then complain about `Object`.
- A class with an unknown superclass is treated as if it had no superclass.

### What other compilers do

- **rustc [read].** `TyKind::Error` spreads through types and suppresses later errors. It may exist only if an error has already been reported. If not, the compiler could suppress everything and wrongly succeed. The type system enforces this with a zero-sized token, `ErrorGuaranteed`, returned by the call that reports an error. If the error was expected from elsewhere, a "delayed bug" crashes the compiler when no error ever appears. [Type errors](https://rustc-dev-guide.rust-lang.org/ty.html#type-errors), [ErrorGuaranteed](https://rustc-dev-guide.rust-lang.org/diagnostics/error-guaranteed.html).
- **TypeScript [read].** Its `errorType` is a special `any`, compatible with everything ([checker.ts line 2067](https://github.com/microsoft/TypeScript/blob/v5.9.3/src/compiler/checker.ts#L2067)). The parser drops an error that starts where the last one did ([parser.ts line 2154](https://github.com/microsoft/TypeScript/blob/v5.9.3/src/compiler/parser.ts#L2154)). The command line tool prints type errors only if there were no syntax errors ([watch.ts line 583](https://github.com/microsoft/TypeScript/blob/v5.9.3/src/compiler/watch.ts#L583)).
- **ECJ [measured].** It gates by method instead of by class. A type error hides flow errors in the same method only, and a syntax error does not hide type errors elsewhere.

## Where the frontier is

Research parsers can repair syntax with minimal edits, but we did not study them here. The practical state of the art is rustc: one error type, plus proof that an error was reported. Match rustc on the mechanism and `javac` on the stages, and beat `javac` on the three weak spots.

## Who chose differently, and why

ECJ reports more at once because it serves an editor, where the code is usually broken and every method should get feedback. Qahwa runs a finished program once, so fewer and more certain errors are better.

## What it means for Qahwa

**Mechanism**

1. Have one `Error` type. Creating it needs a token that only the reporting function returns. Assignment, calls, operators, member access and overload resolution all accept it silently.
2. In overload resolution, an `Error` argument matches any parameter. If several methods then fit, the result is `Error`, with no "ambiguous" message.
3. In inference, a lambda body or argument with an error makes every inference variable that depends on it `Error`, never `Object`. This removes the extra errors in stream chains.
4. A class with an unresolved supertype is marked incomplete. Failed member lookups, `@Override` checks and conversions on it are silent. This should turn 7 errors into 1.
5. After reporting an uninitialized variable, treat it as assigned. Report only the first statement of an unreachable run.

**Stages**

6. If any file has a syntax error, print only syntax errors. Otherwise resolve imports, class headers and members, then for each top-level class in order: check types, and check flow only if no error has been reported so far. This reproduces the table above with one counter.

**What to print**

7. For each error give a stable code (reuse `javac`'s keys, such as `prob.found.req`), the file, line, column, end position, and one plain sentence. Sort by position when showing them.
8. Group repeats of the same unknown name into one entry: "cannot find `cnt` (used 5 times)". Keep the full list internally, so comparison tests can still match `javac` line by line.
9. For syntax errors, print one per line of source, and none that starts where the last one did.
10. Keep at most 100 errors. In Leet70, show the first few and a count of the rest.

**Tests.** Compare the first error's code and line exactly. Compare the whole list after applying the exceptions from points 3, 4, 8 and 9. `students.txt`, `phases.txt` and `cascades.txt` can become the first fixtures.

## Still unknown

- How often real student programs contain several independent mistakes. Our programs have one each, and we wrote them ourselves. Real failed submissions would answer it.
- Whether hiding type errors after a syntax error is best for students. We copy `javac` because its results are the reference.
- How good Qahwa's syntax recovery will be. Most of our student programs are written on one line, so they cannot test the rule of one error per line. Reformat them, then count again. The parser note (A7) should cover where to resume after an error.
- The best number of errors to show in Leet70. "The first few" is **[guessed]**.
