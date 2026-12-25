# F10. Lists and inner classes, as programs see them

Searched and measured: 2026-12-24. Version: Eclipse Temurin 25.0.5.1+2. Repeat: `sh experiments/library/lists/run.sh` ([output](../../experiments/library/lists/results/jdk25.txt)). Written before the plan of [milestone 3](../milestone-3.md).

## Question

What do `ArrayList`, `LinkedList`, `List.of` and inner classes do that a program can notice, and how large is their API? Is there newer work on generics that changes the design?

## Short answer

- The messages of the two lists differ from each other, and one list has two forms. They must be copied case by case.
- Captured variables and the outer object are set before the superclass constructor runs. A constructor that calls an overridden method shows it.
- The lists and what they need are about 420 members without streams, function types and `Spliterator`.
- Nothing found today changes the design.

## Evidence

**Wrong indexes and empty lists** [measured]

| Case | `ArrayList` | `LinkedList` |
|---|---|---|
| `get`, `set`, `remove` of index 3 of 3 | `IndexOutOfBoundsException: Index 3 out of bounds for length 3` | `IndexOutOfBoundsException: Index: 3, Size: 3` |
| `add(4, x)` with 3 elements | `Index: 4, Size: 3` | `Index: 4, Size: 3` |
| `getFirst`, `removeLast`, `next` with nothing there | `NoSuchElementException`, no message | the same |
| `new ArrayList<>(-1)` | `IllegalArgumentException: Illegal Capacity: -1` | |
| `subList(2, 1)`, `(0, 4)`, `(-1, 2)` | `fromIndex(2) > toIndex(1)` (illegal argument), `toIndex = 4`, `fromIndex = -1` (index) | not measured |

**Changing a list inside a loop over it** [measured]

- Both lists throw `ConcurrentModificationException` at the next round, from `next`.
- Removing the last but one element throws nothing and the last element is skipped. `hasNext` must compare the position with the size, nothing more.
- A `subList` throws it, too, when the list behind it has changed.

**Lists that cannot change** [measured]

- `List.of(...)` throws `UnsupportedOperationException` without a message on `add`, and `NullPointerException` for a null element and also for `contains(null)`.
- `Arrays.asList` has a fixed size: `add` and `remove` throw `UnsupportedOperationException`.
- `getClass()` tells them apart: `ImmutableCollections$List12`, `ImmutableCollections$ListN`, `Arrays$ArrayList`, `ArrayList$SubList`.

**Other results** [measured]

- A list that contains itself prints `[(this Collection)]`. Lists of different classes are equal when their elements are.
- `Integer` 127 is the same object twice, 128 is not.
- Sorting a list that holds a `null` names a variable of the JDK's own code in the message: `because "a[runHi]" is null`.

**Inner classes** [measured]

- An inner, a local and an anonymous class whose superclass constructor calls an overridden method: the method sees the captured variables and the outer object, but its own fields are still 0.
- Names: `Inner$In`, `Inner$1Loc`, `Inner$1`, `Inner$1Loc$Deep`, `Inner$2$1Loc`. Anonymous classes are numbered through the outermost class, in the order of the source here. `getSimpleName()` of an anonymous class is empty.
- `n.new In()` with `n` null throws a `NullPointerException` without a message, from `Objects.requireNonNull`, on the line of the `new`.
- `var x = new Object() { int hidden; }` lets the program use `x.hidden`.

**Errors for wrong generics** [measured]. `Wrong.java` gives eight, in `javac`'s order and with its keys. Name clashes and a type parameter in a static place come before `List<int>`.

**Size of the API** [measured, by reflection]. Declared public and protected methods, in brackets those with function types, streams or `Spliterator`: `List` 48 (2), `Collection` 20 (5), `ArrayList` 39 (4), `LinkedList` 41 (1), `Deque` 29, `Collections` 71, `Arrays` 214 (26), `Comparator` 18 (10), `Objects` 21 (2).

**Programs that wait for this milestone** [measured]. Of the 65 programs in `tests/student` and the 26 in `experiments/baseline/bench`, 53 are "not supported yet". Eleven of them need nothing from a later milestone: `BinarySearch`, `DivideByZero`, `LinkedListDeque`, `MinHeapByHand`, `MyLinkedList`, `NQueens`, `SortingAlgos`, `StringMethods` and `UncaughtIndex`, and the benchmarks `ArrayListSum` and `LinkedLists`. Five of these need only a few methods of `Arrays`, which makes `Arrays` more urgent than its place in the list of classes suggests.

## Where the frontier is

- [read, abstract and search results only] Stadelmeier, Plümicke and Thiemann, [A Variation on Java Wildcards](https://drops.dagstuhl.de/entities/document/10.4230/LIPIcs.ECOOP.2026.26), ECOOP 2026: a language close to Java without capture conversion, where the types of a whole program can be inferred. It refuses some calls that Java accepts, so it does not help a compiler for Java.
- [read] The best way known to test inference is still the one in [G1](g1-testing-java-compilers.md): take a valid program, leave out types that can be inferred, and exchange types for wrong ones ([Hephaestus](https://www.doc.ic.ac.uk/~livshits/papers/pdf/pldi22.pdf), PLDI 2022). A search for newer work on this found none.

## Who chose differently

J2CL and TeaVM use library code derived from existing sources, so most of these details come with it. We write our own and have to check each one.

## What it means for Qahwa

1. The two lists get their own failure messages. `tools/compare/failures` compares each one, with the JDK's lines in the trace.
2. Iterators count changes and compare positions as above.
3. Outer object and captured variables are stored before `super(...)`, as [the design](../design.md) says.
4. The first methods of `Arrays` belong to this milestone.
5. The random programs also leave out type arguments and exchange types, from the first step that has generics.

## Still unknown

- Failures inside `ListIterator`, `subList` of `LinkedList`, and `Collections`' methods. Probe them when they are written.
- The numbers of anonymous classes in field initializers, constructor arguments and lambdas, where `javac` may not follow the order of the source.
- What a sort says when the comparison itself is wrong, for `LinkedList`; [F9](f9-more-library-behaviour.md) measured `ArrayList`.
