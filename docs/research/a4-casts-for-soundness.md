# A4. Casts that keep the output sound

Searched: 2026-12-23. Versions: Eclipse Temurin 25.0.5.1, ECJ 3.47.0, JLS 25. Repeat commands: [casts/README.md](../../experiments/javac-behavior/casts/README.md#casts-a4).

## Question

Java's types can be wrong at run time, through unchecked casts, raw types and a hole involving `null`. Where must Qahwa insert run-time casts so that the module is always valid and fails with the exception Java would throw?

## Short answer

- Decide every cast from **erased types**, never from the checker's proof that one type is a subtype of another. That proof can be wrong even in code with no warnings.
- One function in the compiler converts a value from the type it is stored as to the type its use needs. Every use of a value goes through it. If the stored type is not a subclass of the needed one, it emits a check that throws `ClassCastException`.
- That alone gives valid WebAssembly. To fail exactly where Java fails, follow the table of 26 places below, which copies `javac`.
- "The program has no unchecked warnings" is not a reason to remove a cast.

## Evidence

**The hole with null**

- [read] Amin and Tate give short programs that turn any type into any other without a cast. The JVM stays safe because it does not trust generics. [Artifact](https://github.com/namin/unsound), [paper](https://infoscience.epfl.ch/record/227019/files/unsound-oopsla.pdf) (only the artifact page was read here).
- [measured] It still works. `NullWitness.java` compiles with `-Xlint:all -Werror`, so with no warning at all, in both `javac` 25 and ECJ. `Object o = pass(7)` prints 7. `String s = pass(7)` throws `ClassCastException` in the caller.
- [measured] The earlier version of that file was rejected because it inferred the unknown type from the proof and the value in one call. Inferring it from the proof first, then passing the value, compiles.
- [measured] With a bound (`R extends Number`), the value is stored as `Object` but the next method takes `Number`. `javac` emits a cast **at the argument**, and the exception comes before the method runs. The checker had "proved" this argument needs no conversion.
- So the remark in [JLS 5.2](https://docs.oracle.com/javase/specs/jls/se25/html/jls-5.html#jls-5.2), that casts are only needed when reading a field or calling a method of a parameterized type, is not enough for valid output.

**What the specification requires**

- [read] An assignment throws `ClassCastException` if the value is not an instance of the erasure of the variable's type. JLS 5.2.
- [read] If an overriding method's erased parameter types differ from those of the method that was called, the arguments are checked before the body runs. [JLS 15.12.4.5](https://docs.oracle.com/javase/specs/jls/se25/html/jls-15.html#jls-15.12.4.5).
- [read] Lambdas and method references check every argument the same way, before the body. [JLS 15.27.4](https://docs.oracle.com/javase/specs/jls/se25/html/jls-15.html#jls-15.27.4), [15.13.3](https://docs.oracle.com/javase/specs/jls/se25/html/jls-15.html#jls-15.13.3).

**What the compilers do**

- [measured] `Casts.java` holds one method per situation, and `casts.py` lists each `checkcast` in the class file ([casts.txt](../../experiments/javac-behavior/casts/results/casts.txt)).
- [measured] `Pollution.java` runs 65 situations, most with a wrong object inside. `javac` and ECJ give the same result in 63. They differ in a `switch` expression assigned to `Object` (`javac` checks, ECJ does not) and in which interface a failed three-way intersection cast names. The place of the exception is therefore stable enough to copy and to test against.

## The complete list

"Stored type" is the erased declared type of the field, method result, variable or parameter. "Own type" is the erasure of the expression's type after generics are filled in. A cast is left out when the stored type is already a subclass of the target. Unless marked otherwise, every row is [measured] on `javac` 25.

| # | Place | Cast to |
|---|---|---|
| | **A generic result or field is used** (`box.get()`, `box.v`) | |
| 1 | Assigned, returned, or used as an initializer | the variable's or return type, not the own type: `A a = boxOfB.get()` checks `A`. Nothing for `Object` |
| 2 | `var x = ...` | own type, even if `x` is never used |
| 3 | Passed as an argument | the parameter type with generics filled in: `id(box.get())` checks `String` although `id` takes `Object`. Nothing if that type is `Object` |
| 4 | Receiver of a call or field access | own type, also for `hashCode()`, `toString()`, `equals()` and `getClass()` |
| 5 | Unboxed: arithmetic, conditions, `++`, `+=`, `assert`, comparison with a number | own box type, then unbox |
| 6 | String `+` | `String` if the own type is `String`; otherwise nothing. The left side of `box.v += "x"` is not checked |
| 7 | `switch` selector, `throw`, `synchronized`, `try` resource, receiver of `x::m` | own type |
| 8 | Branch of `?:` | same as if the branch stood in the place of the whole expression |
| 9 | Branch of a `switch` expression | own type, also when the target is `Object` |
| 10 | Result of `box.v = x`, used as a value | as for row 1; the stored value itself is not checked |
| 11 | Discarded, or compared with `==` to a reference or `null`, or left of `instanceof` | nothing |
| | **Arrays** | |
| 12 | Generic array (`T[]`) indexed, stored into, looped over, or asked for `length` | array of the own type, before the index is evaluated |
| 13 | Generic array or `clone()` result assigned | the target array type; nothing for `Object`, or for `Object[]` when stored as `Object[]` |
| 14 | Element stored in an array | the static element type, by row 1. Then the separate `ArrayStoreException` check on the array's real element type |
| | **Loops and patterns** | |
| 15 | `for (X x : iterable)` | type of `x`; nothing for `Object`. For `int x`, the box type, then unbox |
| 16 | Type pattern, after the test succeeded | the pattern's type; it cannot fail |
| 17 | Component of a record pattern | the component's own type, even for `Object o` and `var _` |
| | **Casts in the source** | |
| 18 | `(C) x`, `(List<String>) x` | the erased type; nothing if the operand's type already guarantees it |
| 19 | `(T) x`, `(T[]) x` | the erased bound: nothing for a plain `T`, `Number` for `T extends Number`, `Object[]` for `T[]` |
| 20 | `(A & I & J) x` | the later types left to right, then the first: `I`, `J`, `A` |
| | **Type variables and intersections** | |
| 21 | Value of `T extends A & I` used as an `I` | `I`, at each use. The value is stored as `A` |
| 22 | Value whose type is a captured wildcard or a type variable, used where the stored type does not fit | the needed erased type. This is the row that closes the null hole |
| | **Methods called through an erased signature** | |
| 23 | Overriding with more precise parameters (`set(String)` for `set(T)`) | the bridge checks each parameter, then calls the real method |
| 24 | Lambda | every parameter, at entry, even unused ones; the result as for `return` |
| 25 | Method reference | every parameter, including the receiver of `String::length`. A result is only checked if it is unboxed, and then the message names `Number` |
| 26 | Generic array created for `T...` | nothing, but the element type is the erased inferred type: `mk("a","b")` makes `String[]`, `mk(1,"b")` makes `Serializable[]`, and inside a generic method it is an array of the erased bound, `Object[]` for a plain `T` |

Rows 24 and 25 come from running `Pollution.java`, because the JVM makes those checks and no `checkcast` shows in the class file.

**Order.** A cast happens as soon as its value is computed, before the next argument. [measured] In `two(box.get(), noisy())` the exception comes first and `noisy()` never runs. For `a[i] = v`, both `i` and `v` are evaluated before the null check, then the bounds check, then the store check.

**Null.** Every cast accepts `null`.

## Where the frontier is

`javac` and ECJ are the reference, and matching them is enough. No proof was found here that a list like this is complete for Java 25, so Qahwa needs the generic rule plus a validity check.

## Who chose differently

- A checker without null would close the Amin and Tate hole, but not unchecked casts or raw types.
- [guessed] Keeping generics at run time would remove most casts and cost more everywhere else. It would also change behavior, since Java lets a wrong value pass through unnoticed.

## What it means for Qahwa

1. **The checker records two types** for each expression: the own type and the stored type. The code generator sees only erased types.
2. **One `convert(value, stored, needed)` function** is the only way to use a value. It emits nothing, an upcast, or a check. The table above only decides which `needed` type is passed.
3. **A failed check throws a Java exception.** Use a testing branch such as `br_on_cast_fail`, then throw. A plain `ref.cast` traps, and Java code cannot catch a trap (see [C2](c2-explicit-checks.md)). A plain `ref.cast` is right only where failure is impossible, as in row 16.
4. **Interfaces need the check even if WebAssembly does not.** If interface values are stored as plain objects, a missing check would still validate, but the program would fail later or not at all. So the table is about behavior, not only validity.
5. **Remove a cast only with a proof about the value,** such as a `new` or an earlier check on the same local. Neither generic types nor missing warnings are proof.
6. **Lambdas:** checks at entry may be dropped when every caller is known and passes a proven type.
7. **Follow `javac` where compilers differ** (row 9 and the order in row 20).
8. **Tests.** Use `Pollution.java` as an expected-output test against the JDK, comparing the exception class, the printed side effects and the two class names in the message. Validate every generated module in the test suite.

## Still unknown

- What the casts cost in real collection code. C2 measured 0.22 ns for one checked class cast. The number of casts per program needs the first code generator.
- How much of the exception text to copy. The JDK adds module and loader names after the class names. C4 should decide.
- Nested record patterns, generic varargs in constructors, and inner classes of generic classes were not tested one by one. The generic rule covers their validity. Their exact place of failure should be added to `Casts.java`.
- The table was checked for one level of generics per case. Fuzzing against the JDK with random unchecked casts would find missed rows.
