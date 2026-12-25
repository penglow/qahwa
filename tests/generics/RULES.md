# Rules for generics, boxes, inner classes and lists

By section of JLS 25, for milestone 3. "Snippets" are lines of `tests/snippets.txt`, which compare the first error with `javac`. "Traces" are the programs in `experiments/inference/traces`, whose types are compared with `javac`'s. A gap is a rule without a test; it gets one in the step that builds it. The steps are those of [the plan](../../docs/milestone-3.md).

| Section | Tests | Gaps |
|---|---|---|
| 4.4 type variables, bounds | generics/Bounds, snippets | |
| 4.5 parameterized types, 4.5.1 arguments and wildcards, containment | generics/Wildcards, snippets | |
| 4.5.2 members of parameterized types | generics/Box, generics/Inherited, inner/Generic | |
| 4.6 erasure | generics/Erased, generics/GenericArrays | erasure of a bound that is itself a parameter with several bounds |
| 4.7 types known at run time | generics/Erased, snippets | |
| 4.8 raw types | generics/Raw, snippets | an inner class of a raw type (step 8) |
| 4.9 intersections | generics/Mixed, generics/Intersected, snippets | members that clash in an intersection |
| 4.10.2, 4.10.3 subtypes of classes and arrays | snippets | arrays of generic types as arguments (step 3) |
| 4.10.4 common supertype | traces T4, T6, T7, generics/Mixed | arrays; raw types beside generic ones (step 3) |
| 4.10.5 projection for `var` | traces T5 | wildcards inside wildcards (step 3) |
| 5.1.5, 5.1.6 widening and narrowing of references | snippets, generics/Erased | casts between two generic interfaces (step 4) |
| 5.1.7, 5.1.8 boxing, unboxing | boxes/SharedValues, boxes/Conversions, boxes/Null*, snippets | |
| 5.1.9 unchecked conversion | generics/Raw, snippets | |
| 5.1.10 capture | traces T5, generics/Wildcards, snippets | several parameters whose bounds name each other (step 3) |
| 5.2, 5.3 assignment and calls | boxes/Conversions, boxes/Overloads, generics/WrongValue*, snippets | |
| 5.5 casts | boxes/WrongBox, generics/WrongBound, generics/MixedCast, snippets | |
| 5.6 numeric contexts | boxes/Operators, boxes/OrderOfWork | |
| 8.1.2 generic classes | generics/Box, generics/StaticsAndNames, snippets | |
| 8.1.3 inner classes, outer objects | inner/Members, inner/Private, inner/Hiding, snippets | |
| 8.1.5 the same interface with two types | snippets | |
| 8.4.2 signatures, 8.4.4 generic methods | generics/Methods, snippets | methods whose type parameters only differ in their bounds' order |
| 8.4.8 overriding, 8.4.8.3 equal erasures | generics/Inherited, generics/Bridges, snippets | clashes that only two interfaces make together (step 4) |
| 8.8.4 generic constructors, 8.8.7.1 `outer.super(...)` | generics/Methods, inner/OuterSuper, inner/BeforeSuper, snippets | |
| 9.4.1.3 inherited defaults | snippets | |
| 12.5 order of creation | inner/CreationOrder | |
| 14.3 local classes | inner/Local, inner/Names, snippets | local interfaces, enums and records belong to milestone 6 |
| 14.11 `switch` on boxes | boxes/Conditionals, boxes/NullSwitch, snippets | |
| 14.14.2 `for` over an `Iterable` | lists/OwnIterable, lists/NullLoop, lists/NullElement, lists/WrongElement, snippets | |
| 15.8.3, 15.8.4 `this`, `Outer.this` | inner/Members, inner/Hiding, snippets | |
| 15.9.1, 15.9.2 which class, which outer object | inner/Members, inner/NullOuter, snippets | an inherited inner class that another class around it has too |
| 15.9.3 constructors, the diamond | generics/Inference, snippets | |
| 15.9.5 anonymous classes | inner/Anonymous, inner/Names, snippets | |
| 15.12.1 where to look for a method | inner/Hiding, snippets | |
| 15.12.2.1 to 15.12.2.4 the three rounds | boxes/Overloads, generics/Methods, snippets | |
| 15.12.2.5 most specific method | boxes/Overloads, generics/Inherited, snippets | generic against generic methods with wildcards (step 6) |
| 15.12.2.6 type of the call | generics/Raw, snippets | |
| 15.12.4.2 arrays for `T...` | generics/GenericArrays | |
| 15.12.4.5 checks of a bridge | generics/Bridges, generics/BridgeTrace, generics/BridgeWrongArgument | a bridge in a class that inherits the real method (step 5) |
| 15.13, 15.10 generic arrays | generics/GenericArrays, generics/WrongArrayLength, snippets | |
| 15.14, 15.15, 15.26 on boxes | boxes/Operators, boxes/NullIncrement, snippets | |
| 15.21 `==` with boxes | boxes/SharedValues, boxes/Operators, snippets | |
| 15.25 `? :` | boxes/Conditionals, generics/Conditionals, trace T3 | |
| 16 variables captured by inner classes | inner/Captures, snippets | |
| 18.1 to 18.4 bounds, reduction, resolution | generics/Inference, traces T1 to T5, snippets | bounds with `throws` belong to milestone 4 |
| 18.5.1, 18.5.2 calls | generics/Inference, generics/Conditionals, snippets | an unchecked conversion in a call inside a call (step 6) |
| 18.5.4 most specific generic method | snippets | |
| wrong values in generic types | generics/WrongValue*, generics/NullProof, generics/WrongArrayLength; `tools/compare/failures` (step 5) | the rest of `Pollution.java` (step 5) |

The library's part is in `tests/lists`: one program for each group of methods, and one for each kind of failure. Step 9 compares every method with the JDK on random input.
