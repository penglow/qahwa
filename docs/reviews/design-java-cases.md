# Java programs the first design got wrong

From a review on 23 December 2026. Every Java result was run on JDK 25. The design has been changed for each. **Each row becomes a test** when its feature is built.

| # | Program | Java | Milestone |
|---|---|---|---|
| 1 | `T o = null; o.m(say());`, `o.f = say();`, `arr[i()] = say();` with a null `arr` | runs `say()`, then `NullPointerException` | 2 |
| 2 | `interface A { Object f(); } interface B { Number f(); } class C implements A, B { public Integer f() {..} }`, called through both | both calls work | 2 |
| 3 | `try { p(B.x); } catch (Throwable e) {} p(B.x);`, where the initializer of `B` throws | the second read gives `NoClassDefFoundError`; so does running a lambda or object that escaped the failed initializer | 4 |
| 4 | recursion in a method with 200 `long` variables, with `catch (StackOverflowError e)` | the catch runs | 4 |
| 5 | `try (Res r = new Res()) { rec(0); }` | `close()` runs on overflow | 4 |
| 6 | `Object[] z = new Integer[1]; z[0] = "x";` | `ArrayStoreException` | 2 |
| 7 | `((Consumer) new RunC()).accept("s")`, where `RunC implements Consumer<Runnable>` | `ClassCastException` at the call | 3 |
| 8 | `q instanceof R(int v)`, where the accessor throws | `MatchException` with the original as its cause | 6 |
| 9 | an initializer that throws `AssertionError` | the `AssertionError` itself, not wrapped | 4 |
| 10 | `I i = () -> {};`, where `I` has a default method and a static initializer | initializes `I` | 4 |

Held up: `switch` on a null enum, an inherited method that implements an interface, `System.exit` past `finally`, nested `finally` exits, branches with operands on the stack, `assert`, identity of boxes. Not examined: compact source files, local records and enums, private and static interface methods.
