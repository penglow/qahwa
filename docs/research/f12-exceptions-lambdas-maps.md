# F12: what milestone 4 needs to know

Step 1 of [milestone 4](../milestone-4.md). Measured and searched on 2026-12-27 with Temurin 25.0.5 and Node 22.24, 24.23 and 26.14.

## 1. Newer work

Searched on 2026-12-27. Nothing found that changes the design.

- **Exceptions:** `try_table` is the form of the standard. The proposal still says that a stack overflow is not caught by `catch_all` ([proposal](https://github.com/WebAssembly/exception-handling)). TeaVM uses `try_table` since 0.15 ([notes](https://github.com/konsoletyper/teavm/releases/tag/0.15.0)).
- **Inference with lambdas:** no newer result than the specification and the notes in [A1](a1-method-calls-and-inference.md). A paper from 2024 infers types for whole programs in an extension of Java, which is another problem ([Java-TX](https://arxiv.org/abs/2412.03126)).
- **Lambdas in WasmGC:** [dart2wasm](https://dart.googlesource.com/sdk/+/refs/heads/main/pkg/dart2wasm/lib/closures.dart) gives each closure a context and a table of functions, because Dart can call a function with an unknown signature. Java cannot, so one class for each lambda, called like any other class, is smaller.

## 2. `HashMap` with many equal hashes

`experiments/algorithms/CrowdedProbe.java` is a model of the whole map: 22 million random operations gave the JDK's order each time. New, next to [F6](f6-library-algorithms.md) and [F9](f9-more-library-behaviour.md):

- **A tree becomes a list again** when a key is removed while the tree is small. What counts is its shape before the removal: the root has no left child, no right child, or its left child has no left child. The list keeps its order. Removing through an iterator never does this, and does not move the root to the front.
- **`computeIfAbsent`, `compute` and `merge`** put a new key at the front of a bucket that is a list, `put` and `putIfAbsent` at the end. They make the bucket a tree when it has 8 keys, `put` when it has 9. They let the table grow before they add, if the size is already above the limit; `put` does it after adding.
- **When the table grows,** the two halves of a tree keep the list's order. A half with 6 keys or fewer becomes a list. A half that lost keys gets a new tree, whose root goes to the front.
- Not repeatable in Java itself, and so left out of the comparisons: `Set.of` and `Map.of`; crowded buckets whose keys are not comparable.

Where the rules come from: no source was opened. As in F9, they were proposed by an AI model that may have learned from OpenJDK, and confirmed only by the comparison.

## 3. The order of errors

`experiments/lambdas/errors.py order.txt` prints all errors of 170 small programs; `order.out` has them. The rules seen:

1. The arguments come first, in their order, but only what needs no target: ordinary arguments, and of a method reference its left side and whether a method with that name exists (`invalid.mref`). Lambdas wait. This happens even if the method itself does not exist.
2. Then the method is chosen. A lambda counts by its number of parameters and by whether its body can return a value; one with typed parameters (or none) also by its results, and an exact reference by its types. If nothing fits, the error is at the name of the method (`cant.apply.symbol`), and then the bodies of the lambdas follow with their own errors, whose parameters have unknown types.
3. An error inside the body of a typed lambda does not make a method unsuitable. It is reported after the choice.
4. After the choice the waiting lambdas are checked in their order. A result that does not fit is reported as an error of the call, at its opening bracket: `cant.apply.symbol`, or `prob.found.req` if the method is generic. Such an error stops the call, but the errors in the other bodies come before or after it by their place.
5. Outside of calls, a result that does not fit is `prob.found.req` at the result.
6. A body that ends in the wrong way (a missing `return`, code that is never reached) is found while types are checked, not later: `lambda.body.neither.value.nor.void.compatible`, `unreachable.stmt`. The other flow errors in a body (variables without a value, checked exceptions) wait for the flow analysis of the whole class, like everywhere.
7. A captured variable that is changed: for a changed variable declared outside of the lambda, the error comes with the types if the lambda changes it, else with flow.

## 4. Names of lambdas in stack traces

- `lambda$<method>$<n>`; `new` for constructors and fields, `static` for static ones. JDK 25 counts for each class **and method name**: two methods `m` share a counter, `main` has its own.
- An outer lambda gets its number before the ones inside it. Code that `javac` removes (`if (false)`) gets none.
- Lambdas inside a local or anonymous class belong to that class.
- Some references become lambdas and take a number: those with a variable number of arguments, `int[]::new`, `super::m`, constructors of inner and local classes. Only these add a line `lambda$...` to a trace. The others add none.
- A lambda whose type is `Serializable` has another name (`lambda$main$d6367cd$1`). We do not copy that.
- A null receiver of `x::m` fails in `Objects.requireNonNull (Objects.java:220)`; one of `String::length`, called with null, has no message.

## 5. How deep a program can go

`experiments/failures/c3-frames.mjs`: a frame takes 48 bytes and 8 more for each parameter, local variable and value that waits on the stack during a call, rounded up to 16. From about 8 parameters on, each takes twice as much, because it is passed on the stack. The types do not matter, and Node 22, 24 and 26 agree to 0.1%. A worker has about 3.8 MB for this, the main thread about 0.9.

So the counter can count bytes: each function adds `48 + 8 * (parameters + variables + waiting values)`. The limit is found at the start by the program itself: a small function calls itself until the engine stops it, and the host reads how far it came. This needs no setting and works with any stack. What is left of the stack at our limit has to be enough for the host's own functions.
