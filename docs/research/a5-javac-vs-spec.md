# A5: where javac differs from the specification

Searched: 23 Dec 2026. Versions: Temurin 25.0.5.1+2, Eclipse compiler (ECJ) 3.47.0, JLS SE 25 (`.tools/jls25/`).

## Question

Where does `javac` differ from the Java Language Specification, and which side should Qahwa follow?

## Short answer

Follow `javac` whenever it accepts a program or changes what a program prints. Where `javac` wrongly rejects a valid program, do not write code to copy the bug: accept the program and list it as a known difference.

We ran 73 small programs, most reduced from public bug reports. For 15 differences we also read the rule in the specification and it does contradict `javac`. Another 22 rest only on a bug report. None of them is a common student pattern. The likeliest to appear are a generic call used as an `if` condition and a pattern variable used after a `for` loop.

**Switch guards:** the previous agent was right. The exception rules in JLS 11.2 do not mention guards, so `javac` follows the letter of the text and lets a checked exception escape unreported.

## Evidence

Repeat with the command in [experiments/javac-behavior/README.md](../../experiments/javac-behavior/README.md). Raw results: `results/spec-diffs.out` and `results/follow-ups.out`. Numbers such as 8391610 are OpenJDK bug numbers.

### The gap for switch guards

- **[read]** JLS 11.2.1 and 11.2.2 say a `switch` can throw E if its selector can, or if a rule expression, rule block, rule `throw` or labeled statement group in its block can. Guards are not listed. For a labeled group the text is arguable, because the group's label contains the guard.
- **[measured]** `case String s when g() ->`, where `g()` throws a checked exception, compiles without a `throws` clause. This holds for arrow rules, colon groups, switch expressions, lambda bodies and static initializers. The exception escapes at run time.
- **[measured]** Wrapping that switch in `try ... catch (IOException e)` is an error in `javac` (`except.never.thrown.in.try`). Catching `Exception` is fine.
- **[measured]** The same call in the selector or in an `if` is reported as usual. ECJ rejects the guard cases and accepts the `catch`.

So `spec-diffs.txt` labels these two cases the wrong way round: by the letter, `javac` is right.

### Differences confirmed against the text

"Accepts" means `javac` accepts what the JLS forbids. Behavior is **[measured]** and the rule is **[read]** in every row.

| Case | JLS | javac | ECJ | Qahwa |
|---|---|---|---|---|
| Generic call as a condition, `if (get())` with `<A> A get()`. Also `while`, `do`, `for`, `?:`, `assert`, guards | 14.9 needs `boolean`; 15.12 gives no target type here, so A is `Object` | accepts; rejects `!get()`, `get() && b` and `get() \|\| b` | rejects | javac |
| `b ? p : r` with `List<String> p` and raw `List r` | 15.25.3: `lub`, the same in either order | order matters: `List<String>` here, raw `List` for `b ? r : p` | raw both ways | javac |
| `case _ when c ->` at the top level | 14.30.1: `_` only inside a record pattern | accepts; rejects `case _ ->` without a guard | rejects | javac |
| `abstract static class C` declared in a method | 14.3 forbids `static` | accepts; rejects when `static` comes first | rejects | reject |
| Text after a control-Z character | 3.5: ignored only as the last character | ignores the rest of the file | rejects | reject |
| `(@A var x) -> x` with a type-only annotation | 9.7.4: error | accepts | rejects | javac (annotations are ignored) |
| Two single static imports of different classes with one name | 7.5.3: error | accepts | accepts | javac |
| `T.<Comparable>f()` where `A extends Comparable<String>` (2 cases) | 15.12.2.2 to 15.12.2.4 need a subtype, not an unchecked conversion | accepts | accepts | javac |
| Result of a call that needed an unchecked conversion | 15.12.2.6: the erased return type | keeps a more precise type | accepts | javac |
| `F<? extends String, String>` as a lambda target when a bound mentions another parameter | 9.9: no function type | accepts | rejects | javac |
| Class method `m(List<String>)` and inherited default `m(List<Integer>)` | 8.4.8.3: same erasure, error | accepts | rejects | reject if cheap |
| Abstract class inherits `m(Class<String>)` and an interface's `m(Class)` | 8.4.8.4: error | accepts | accepts | javac |
| Pattern variable used after `for (; !(o instanceof String s); o = "x") { }` | 6.3.2.5: in scope and assigned | **rejects** in some forms | accepts | JLS |
| Private method in a superclass, same name as an interface default | 8.4.8: private methods are not inherited | **rejects** | accepts | JLS |
| `new In()` in a class nested in a subclass, where `In` is private in the outer class | 15.9.2: the outer instance, prints `outer` | prints `sub` | prints `sub` | javac |

The `for` case is erratic **[measured]**. It fails for `String t = s.trim();` after the loop when the update assigns `o`. It passes for `return s.trim();`, for `i++` as the update, and for the same loop written with `while`. That looks like a bug, not a rule.

### Reported differences, not derived from the text

`javac`'s behavior is **[measured]**. The claim about the JLS is **[guessed]**: it comes from the bug report, and ECJ siding with the report is only a hint.

- **javac accepts, report says reject.** ECJ rejects: 8369518 (method reference result not captured), 8366848 (`A.s()` through a type variable), 8365849 (`int r = f()` with an incompatible type variable; throws `ClassCastException`), 8081318, 8265255, 8016207. ECJ also accepts: 8153748, 8042508, ecj4774.
- **javac rejects, report says accept.** ECJ accepts: 8399801, 8394570 (2 cases), 8383563, 8387487, 8364144, 8145978, 8073129, 8028682, 8214700, 6893625. ECJ also rejects: 8218194.
- **Order of type parameters.** 8048526: `javac` accepts or rejects the same wildcard bounds depending on the order they are declared in.

### Agreement worth keeping as tests

- **[measured]** `javac` matches the expected result on all the flow cases: `while (false)`, `for (; false; )`, `if (false)`, definite assignment through constants, effectively final variables assigned once, `T.this.x` before assignment, and overloads chosen by lambda body.
- **[measured]** A sealed switch can compile and still throw `MatchException` (8398315). Qahwa must emit that failure path even when the switch is exhaustive.
- **[measured]** `javac` 25 crashes in its code generator (`NullPointerException` in `Gen.doHandleSwitchExpression`) when a `switch` expression with a `try` inside is part of a larger expression whose left side is a string being joined. Qahwa compiles such programs.

## Where the frontier is

Fuzzers keep finding disagreements between `javac` and ECJ, almost all in inference and capture. We found 35 in 73 programs chosen for being contentious, so that is not a rate. On 228 programs with typical student mistakes the two agreed on acceptance every time **[measured]**. Matching `javac` on student code and tolerating the rest is enough. There is nothing to beat here.

## Who chose differently, and why

ECJ is a separate implementation and often follows the text more closely, for example on guards, conditions and `case _`. It cannot settle a dispute: it also departs from the text in 5 of the 15 rows above.

## What it means for Qahwa

1. **Check guards the way `javac` does.** Leave guards out of exception analysis, and still report a `catch` that only a guard could reach.
2. **Give conditions the target type `boolean`,** except for operands of `!`, `&&` and `||`. This is simpler than the JLS rule and matches `javac`.
3. **For `b ? x : y` with one raw operand,** use the type of the first operand when the second converts to it unchecked. Test both orders.
4. **Do not copy wrong rejections.** Accepting a valid program harms no student, and copying a bug costs code.
5. **Reject control-Z in the middle of a file and `static` local classes.** These are deliberate departures: silently ignoring source text would confuse a student.
6. **Keep an exceptions file for the comparison tests.** One line per case above, with its bug number, so a new `javac` release shows up as a change. Any difference not on the list is a Qahwa bug.

## Still unknown

- Whether the reported inference cases really contradict chapter 18. Deriving each by hand is slow. Do it only if Qahwa's inference disagrees with `javac` on that program.
- What rule `javac` uses for the raw conditional. Point 3 fits our two cases only. Try arrays, nested generics and wildcards.
- Whether OpenJDK will fix the guard gap in the text or in `javac`. Check 8391610 when moving to a newer JDK.
- Differences nobody has reported. The comparison tests (G1) are the way to find them.
