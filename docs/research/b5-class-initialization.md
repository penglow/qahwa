# B5. Class initialization

Researched and measured 2026-12-23. JDK: Temurin 25.0.5.1+2-LTS. Engine: Node 22.24.0, V8 12.4.254.21-node.57, `--liftoff-only`, Apple M6. [Experiment](../../experiments/initialization/README.md).

## Question

When must a class be initialized, what does a lazy check cost, and which classes need no check at all?

## Short answer

Sort classes at compile time into three groups: nothing to run, safe to run once at program start, and lazy. Only the lazy group gets a guard. A guard may skip work only when an earlier one already ran on the same path; it must never be moved in front of code that may not execute. Speed does not decide where the guard goes: the timing difference was inside the noise. Correctness does.

## Evidence

**What Java requires**

- [read] A class is initialized just before the first instance creation, static method call, static field assignment, or use of a static field that is not a constant variable. Superclasses come first, and so do superinterfaces that declare a default method. [JLS 25 §12.4.1](https://docs.oracle.com/javase/specs/jls/se25/html/jls-12.html#jls-12.4.1).
- [read] A recursive request during initialization returns at once, so code can see default values. A failed initializer leaves the class unusable: later uses throw `NoClassDefFoundError`. [JLS 25 §12.4.2](https://docs.oracle.com/javase/specs/jls/se25/html/jls-12.html#jls-12.4.2).
- [read] A constant variable (a `final` primitive or `String` with a constant initializer) is inlined and triggers nothing. [§4.12.4](https://docs.oracle.com/javase/specs/jls/se25/html/jls-4.html#jls-4.12.4).

**Observed on the real JDK** [measured] (`bash experiments/initialization/check-java.sh`, [expected output](../../experiments/initialization/expected.txt))

- A loop that runs zero times does not initialize the class it reads. Initializing before that loop would print `loop initialized` where Java prints nothing.
- `C.f = rhs()` runs `rhs()` before initializing `C`. `C.f += rhs()` initializes `C` first.
- `Child.inheritedField` initializes only the parent. Using a class initializes a superinterface only if it has a default method.
- A cycle between two classes shows `0` and `null`. A failing initializer runs once and gives `ExceptionInInitializerError`, then `NoClassDefFoundError`.

**Cost** [measured] (`tools/bench mise x node@22 -- node --liftoff-only experiments/initialization/bench.mjs`; 21 samples of 20,000,000 reads, hand-written Wasm, busy machine)

| Guard | Median ns/read | Min ns/read |
|---|---:|---:|
| On every read | 0.894 | 0.701 |
| Once, after the loop's zero-trip test | 0.809 | 0.777 |
| None, class already initialized | 0.827 | 0.643 |

Median and minimum rank the three differently. A guard is one global load and a predicted branch, so its cost is somewhere below about 0.1 ns per read here, and these numbers cannot place it more exactly. The per-read figure also pays for a counter the other two do not have.

## Which classes need no check

All [guessed]: rules derived from §12.4, not yet implemented or differentially tested. Qahwa sees the whole program, so it can apply them.

**Group 1, nothing to run.** The class has no static initializer work (no static blocks; every static field is a constant variable or left at its default), and neither does any superclass or default-method superinterface that it would trigger. No guard, no initializer function.

**Group 2, run at program start.** Initialization cannot be observed, so its time does not matter. Require all of:

- it writes only its own static fields;
- it builds values from constants and its own earlier fields: arithmetic that cannot throw, array creation with constant non-negative sizes under a total budget, array initializers, constructors and static methods that themselves satisfy these rules;
- no output, no input, no clock or random source, no read of another class's mutable static, no possible exception, no unbounded loop or recursion;
- everything it triggers (superclasses, default-method interfaces, classes it touches) is in group 1 or 2.

Run group 2 in dependency order. A cycle goes to group 3. This covers the usual student tables such as `static final int[][] DIRS = {...}`. The one difference left is where an out-of-memory error would appear, which the size budget keeps theoretical.

**Group 3, lazy.** Everything else. Each class gets an i32 state (not started, running, done, failed) and an init function.

**Guards that can be dropped inside group 3**

- Code inside a method or constructor of `C` needs no guard for `C` or its superclasses: reaching it already started their initialization. (An object that escapes a failed initializer is the exception; keep guards in classes whose initializer can fail and publishes `this`.)
- The main class is initialized before `main` runs ([§12.1](https://docs.oracle.com/javase/specs/jls/se25/html/jls-12.html#jls-12.1)).
- A guard dominated by another guard or use of the same class needs none.
- A loop may check once only when the first iteration is known to run and nothing observable precedes the access in it, or by peeling the first iteration.

## Where the frontier is

[read] GraalVM Native Image initializes classes at build time when it can prove that safe, and keeps run-time checks for the rest ([class initialization in Native Image](https://www.graalvm.org/latest/reference-manual/native-image/optimizations-and-performance/ClassInitialization/)). Qahwa compiles just before the run, so it should use the cheap syntactic rules above and not interpret initializers in the compiler.

## Who chose differently

[read] J2CL calls a `$clinit` function at the start of each static method and before outside reads of static fields, gives calls from inside the class an unchecked private copy, and marks the function so that `wasm-opt` can remove repeated calls ([J2CL notes](h1-j2cl.md#class-initialization)). Qahwa has no optimizer after it, so it has to avoid emitting the guard itself.

## What it means for Qahwa

1. Implement groups 1 and 3 first; group 3 alone is always correct.
2. Add the self-class and dominating-guard rules. They remove most guards and are cheap.
3. Add group 2 only if profiles show guards or lazy functions that matter.
4. Guard at the exact point Java would initialize, including the `=` against `+=` order.
5. Add the fixture in `experiments/initialization/` to the differential tests.

## Still unknown

- How many Leet70 programs have any group 3 class. Not counted.
- Compile time and code size of guards in real programs.
- Whether `ExceptionInInitializerError` and its retry behaviour matter to any student program; they are needed for correctness anyway and cost nothing until used.
