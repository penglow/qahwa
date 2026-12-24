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

## Second review

The same evening, on the corrected design. All Java results were run on JDK 25 except where marked.

| # | Program | Java | Milestone |
|---|---|---|---|
| 11 | `q.f += say();` with `q` null, and `one[9] += say();` out of bounds | throws without running `say()` | 2 |
| 12 | `q.new In(say())` and `q::hashCode` with `q` null | throws first; `say()` does not run | 3 |
| 13 | `interface N { Object getMessage(); } class X extends RuntimeException implements N {}`, called through `N` | works | 4 |
| 14 | `catch (Throwable t) { System.out.println("failed"); throw t; }` around a stack overflow | prints `failed` | 4 |
| 15 | a superclass initializer reads `Sub.y`, then throws; afterwards `Sub.y` and `Sup.x` are read | `Sub.y` works, `Sup.x` gives `NoClassDefFoundError` | 4 |
| 16 | `e.printStackTrace(System.out)`, and an exception class that overrides `printStackTrace(PrintStream)` and is never caught | uses the chosen stream; uses the override | 4 |
| 17 | `new P() { void m() { print(cap); } }`, where the constructor of `P` calls `m()` | prints the captured value | 3 |
| 18 | a static `main()` next to an instance or static `main(String[])`; an inherited `main` | `main(String[])` wins; inherited works | 1, 2 |
| 19 | an interface call on a class without the method | arguments run, then it throws | 3 |
| 20 | a cause that shares frames with its exception (not run) | `... n more`, counted over up to 1,024 frames | 4 |

Held up: order in simple assignment, reading a class while it is still being initialized, `switch` on a null string, diamonds of default methods, private and static interface methods, null for varargs, numeric conversions, shifts, concatenation, `continue` in `finally`. Not tested: flushing output, local records and enums, enum constants with bodies, order of instance initializers, chained calls, estimates of frame size.
