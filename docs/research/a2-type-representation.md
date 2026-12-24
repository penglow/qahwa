# A2. Holding Java's types in Rust

Searched 2026-12-23. Measured with Temurin 25.0.5.1+2 and rustc 1.100.1 on an Apple M6 running macOS, while other work ran on the machine. Sketch: [experiments/inference/types](../../experiments/inference/types/src/lib.rs). Repeat commands: [README](../../experiments/inference/README.md).

## Question

How should a Rust checker store types, inference variables, captured wildcards, intersections, recursive bounds and cyclic class graphs without `unsafe`? How does it undo a failed overload attempt? Which limits does it need?

## Short answer

Use interned type ids: a type is a `u32` into one append-only table, and equal types have equal ids. Never put a bound inside a type. Bounds of type parameters, captures and inference variables live in side tables indexed by number, so everything cyclic becomes a cycle of numbers. Undo failed attempts with a log. Cut a recursive `lub` where javac cuts it, treat a subtype question that needs itself as "no", and put a depth cap and a work cap on both. javac has no working cap: two programs of about five lines crash it, and a third takes over 10 s.

## Evidence

### What Java forces on the representation

- [read] A capture's bound can mention the capture itself, because the declared bound is substituted with the new variables. [JLS 5.1.10](https://docs.oracle.com/javase/specs/jls/se25/html/jls-5.html#jls-5.1.10). [measured] For `Self<T extends Comparable<T>>`, `self.get()` on a `Self<?>` has type `capture#10` with upper bound `Comparable<capture#10>` (T5, line 23). Inferred type arguments with recursive bounds do the same (T4).
- [read] Each use of a wildcard-typed expression is captured afresh. [measured] `same(x, x)` on a `List<?>` fails with two different captures (T5bad, line 8). So a capture needs an identity, not a structure.
- [read] `lub` may produce an infinite type, and the spec tells compilers to use cyclic data structures. Upward projection has the same problem. [JLS 4.10.4, 4.10.5](https://docs.oracle.com/javase/specs/jls/se25/html/jls-4.html#jls-4.10.4).
- [read] Incorporation reaches a fixed point only under two assumptions the spec says it does not guarantee, and it says plain Java subtyping may not terminate either. [JLS 18.3](https://docs.oracle.com/javase/specs/jls/se25/html/jls-18.html#jls-18.3).

### What javac does with infinite types

[measured] javac does not print the cyclic type. It writes `?` when the same pair of type arguments comes back while it is still being joined. From [T6Lub.java](../../experiments/inference/traces/T6Lub.java):

| Classes | Type of `var x = b ? new A() : new B()` |
|---|---|
| each is `C<itself>` | `C<? extends C<?>>` |
| two classes that name each other, on each side | `C<? extends C<? extends C<?>>>` |
| a chain of 5 different pairs | all 5 levels, ending in `? extends Object` |

So the rule is re-entry, not a fixed depth. `Arrays.asList(1, 2.0)` follows the same pattern: `Number & Comparable<? extends Number & Comparable<?> & ...> & ...` (T4, line 20).

### Where javac breaks

- [measured] `lub` blowup. `Arrays.asList(new A<String>(), new B<Integer, String>())`, where both classes implement N interfaces `I<X, W extends I<?, W>>`:

| N | Earlier run, ms | New run, ms | `repeat.py`, median (min) |
|---|---|---|---|
| 4 | 11 | | 26 (24) |
| 5 | 62 | 125 | 85 (76) |
| 6 | 553 | 595 | 536 (529) |
| 7 | 6,735 | 6,159 | stopped at 2 s |
| 8 | stopped at 10 s | stopped at 10 s | |

  The new run is one sample per size ([lub.txt](../../experiments/inference/results/lub.txt)). The earlier numbers come from a saved scratch file whose sample count was not recorded. Each extra interface costs roughly 10 times more. The stack samples at the 2 s stop are inside subtype and supertype search, so the cost is not only in building the `lub`.
- [measured] `class P<T> implements C<P<P<T>>>` and a matching `Q`: joining them ends javac with a `StackOverflowError` ([T7](../../experiments/inference/traces/T7Expansive.java)).
- [measured] Kennedy and Pierce's two examples. The subtype question that needs itself is rejected with an ordinary error ([T8Cycle](../../experiments/inference/traces/T8Cycle.java)). The one that grows crashes javac with the same "out of resources" report ([T8Growing](../../experiments/inference/traces/T8Growing.java)).

### What the sketch shows

[measured] 453 lines with tests, `unsafe_code = "forbid"`, 7 tests pass:

- equal types get equal ids, and `Self<?>` captures twice into two different variables whose bounds name themselves;
- nested rollback restores the bounds exactly while interned types stay;
- `lub` gives all three javac results in the table above, and ends on T7 after about 200 types;
- on the blowup family, the result at N = 7 is 46 new table entries and at N = 100 is 604. Written out as a tree, N = 100 is 30,401 nodes;
- asking whether each argument is a subtype of that join takes 64 steps at N = 7, 81 at N = 8 and 10,201 at N = 100, which is (N + 1)², with no cache. Each step captures afresh, so N = 100 creates 10,000 captures;
- the cyclic subtype question is cut as a cycle, the growing one at depth 100.

Not shown: the sketch leaves out the check of the inferred type against `W`'s bound, raw types, arrays, inner classes and full incorporation. So the join and the subtype check against it are cheap, but the whole call is not proven cheap. The steps are counts, not timings.

## Where the frontier is

- [read] Interning plus an undo log is the established design in Rust: rustc keeps inference tables outside the types and reverses them from one shared log ([type_variable.rs](https://github.com/rust-lang/rust/blob/ad3c41613fe81ea034a84baeeb84bfc3276aa5a8/compiler/rustc_infer/src/infer/type_variable.rs), [snapshot](https://github.com/rust-lang/rust/blob/ad3c41613fe81ea034a84baeeb84bfc3276aa5a8/compiler/rustc_infer/src/infer/snapshot/mod.rs)). Match it; nothing better is needed.
- Kennedy and Pierce, "On Decidability of Nominal Subtyping with Variance" (2007), is the paper the JLS cites for termination: forbidding expansive inheritance makes it decidable. [guessed] Java never adopted that rule, so a compiler has to use caps. I did not reread the paper today.
- Beat javac on robustness: always answer, never crash. This is cheap to do.

## Who chose differently

- [read] Eclipse's compiler also gives types ids so that identity checks are cheap, but it copies the whole bound set (`BoundSet.copy`) before a trial resolution ([TypeSystem](https://github.com/eclipse-jdt/eclipse.jdt.core/blob/36af9fdda4aad01dc1d89fb498b3827c43cc303b/org.eclipse.jdt.core.compiler.batch/src/org/eclipse/jdt/internal/compiler/lookup/TypeSystem.java), [InferenceContext18](https://github.com/eclipse-jdt/eclipse.jdt.core/blob/36af9fdda4aad01dc1d89fb498b3827c43cc303b/org.eclipse.jdt.core.compiler.batch/src/org/eclipse/jdt/internal/compiler/lookup/InferenceContext18.java)). Copying is simpler, and costs the size of the set at every attempt.
- [read] Pyrefly (Python, in Rust) snapshots only the variables a check touches, cuts types at depth 20, and keeps at most 64 overload solutions apart ([solver.rs](https://github.com/facebook/pyrefly/blob/939de48c843e63950863d1bfc1770682023d2c22/pyrefly/lib/solver/solver.rs)). Fixed caps are normal practice in fast checkers.

## What it means for Qahwa

1. **Interned ids, not a tree.** `Ty(u32)`, a `Vec` of kinds and one hash map. No lifetimes, no `Rc`, no `RefCell`. Equality is an integer compare, and each type stores one bit saying whether it mentions an inference variable. Fix the ids of common types (`Object`, `String`, boxes) at build time.
2. **Classes, type parameters and captures are numbers.** Create the number first and fill its supertypes or bounds afterwards. That handles `Enum<E extends Enum<E>>`, classes that name each other, and self-bounded captures the same way. Check `extends` cycles once, after headers are read.
3. **Inference variables** are `Kind::Infer(n)`, with bounds in `Infer.bounds[n]`. Substitute them away before a type is stored on an expression.
4. **Captures** get a new number at every use and are never reused, even after a rollback. Any cache keyed by type is then safe. Do not cache answers about types that mention inference variables.
5. **Intersections** are an interned list in the order the spec produces, class first. Erasure needs the order. A second, sorted key can serve for "same type".
6. **Rollback** is a log of "new variable" and "new bound". An attempt takes a snapshot, runs, and is undone. The type table is not rolled back, so a failed attempt only leaves unused entries. Diagnostics and types recorded on expressions during an attempt must go through the same log, or be written only for the winner. Prefer the second.
7. **`lub`**: `?` on re-entry of an argument pair, as javac does. Memoize on the pair together with the set of active pairs, so that the answer does not depend on the order of questions.
8. **Subtyping**: a repeated question is "no", as in javac. Cache "yes" freely; cache "no" only if no cycle was cut below it.

Limits to start with. The values are chosen by judgment, so check them against the corpus in G2:

| Limit | Value | When reached |
|---|---|---|
| `lub` nesting | 32 pairs | use `?`; this is a valid supertype |
| subtype depth | 100 | error "type is too complex", at the expression |
| steps per outermost call (`lub`, subtype and bound steps) | 100,000 | same error |
| type table | 1,000,000 entries | same error |

A program that hits a limit is rejected. It is never accepted by guesswork, so limits cannot make a wrong type pass. For T7 Qahwa will accept what crashes javac, which is worth one line in the A5 list.

## Still unknown

- Which of javac's steps blows up on the interface family. The sketch does the join and the subtype check in quadratic steps, but leaves out the check against `W`'s bound. Find out by adding that check and counting steps for N = 4 to 8. Until then the step cap is what protects us.
- Fresh captures inside a subtype search never repeat, so a cache on type pairs misses them. Numbering captures within one question could fix that. It is untested.
- Undo log against copying the bound set was not timed. Bound sets are small, so either may be fast enough. The log was chosen because nested attempts are cheap by construction.
- The order in which javac lists an intersection's members when neither side is a class. T4 and T6 show only simple cases.
- How `var` with a captured type prints and projects when the projection itself is infinite. T5 covers finite ones only.
