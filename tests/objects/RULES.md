# Rules for objects, arrays and strings

By section of JLS 25, for milestone 2. "Snippets" are lines of `tests/snippets.txt`, which compare the first error with `javac`. A gap is a rule without a test; it gets one in the step that builds it.

| Section | Tests | Gaps |
|---|---|---|
| 4.12.5 default values | objects/FieldDefaults, arrays/Creation | |
| 5.1.5, 5.1.6, 5.5 reference conversions, casts | objects/CastsAndTypeTests, objects/WrongCast, snippets | casts between interfaces and final classes in each direction; casts of arrays of primitives |
| 6.4 shadowing, obscuring | objects/HiddenNames | a variable that obscures a package |
| 6.6 access | snippets for `private` | `protected` and package access between packages |
| 7.3, 7.4, 7.5 several files, packages, imports | snippets for wrong imports | programs of several files; the test runner takes one file, so it needs a way to give more |
| 8.1.1, 8.1.4, 8.1.5 class modifiers, `extends`, `implements` | snippets | |
| 8.3 fields, hiding | objects/Overriding, objects/HiddenNames, snippets | ambiguous fields from two interfaces |
| 8.3.3 forward references | snippets | through a method call in an instance initializer |
| 8.4.2, 8.4.8 signatures, overriding, hiding | objects/Overriding, objects/CovariantResult, snippets | a method inherited from a class that implements an interface with a wider result |
| 8.4.3 `abstract`, `static`, `final` methods | objects/AbstractShapes, snippets | |
| 8.6, 8.7 initializer blocks | objects/CreationOrder, objects/LazyClasses, snippets | |
| 8.8 constructors, `this(...)`, `super(...)`, code before them | objects/CreationOrder, objects/StatementsBeforeSuper, snippets | reading a field before `super(...)`; `return` in a constructor |
| 9.1, 9.3, 9.4 interfaces, constants, default, static and private methods | objects/InterfaceDefaults, objects/LazyClasses, snippets | |
| 10.3, 10.4 access and index types | arrays/OrderOfWork, arrays/IndexTooLarge, arrays/IndexNegative, snippets | `char` and `byte` as an index |
| 10.5 store check | arrays/WrongElement | an interface type and an array type as the element |
| 10.6, 15.10 initializers and creation | arrays/Creation, arrays/LargeInitializer, arrays/NegativeSize, snippets | |
| 10.7, 10.8 members and class of an array | arrays/CloneAndIdentity, objects/ClassNames | |
| 12.4 when a class is initialized | objects/LazyClasses, flow and numbers tests | cycles between classes with objects; an initializer that fails |
| 12.5 order of creation | objects/CreationOrder | |
| 14.11 `switch` on strings | strings/SwitchOnString, strings/NullString, snippets | |
| 14.14.2 `for` over an array | arrays/ForEach, snippets | a null array |
| 15.8.3, 15.8.4 `this` | objects/ThisEscapes, snippets | `Outer.this` belongs to milestone 3 |
| 15.9 `new` | objects/CreationOrder, snippets | |
| 15.11 field access, `super.x`, static through a value | objects/Overriding, objects/StaticThroughNull, objects/NullFieldRead | |
| 15.12.2 choosing an overload | objects/OverloadsOnObjects, snippets | inherited overloads against more special ones in a superclass |
| 15.12.4 order and null check of a call | objects/NullReceiverRunsArguments, objects/Overriding, objects/ManyTargets | |
| 15.13 array access order | arrays/OrderOfWork, arrays/NullArrayStore, arrays/IndexCompound | |
| 15.18.1 joining strings | strings/Joining, strings/Identity | |
| 15.20.2 `instanceof` | objects/CastsAndTypeTests, snippets | |
| 15.21.3 `==` on references | strings/Identity, snippets | |
| 15.25 `? :` with references | snippets | a result type that is the common superclass; `null` with a primitive |
| 15.26 assignment to fields and elements | arrays/OrderOfWork, arrays/ElementTypes, objects/NullFieldStore, objects/NullCompoundStore | |
| 15.29 constant strings | strings/Identity, numbers/LongConstantChain | |
| 16.9 blank `final` fields | objects/CreationOrder, snippets | |
| messages of run-time errors | the tests above that end with status 1 | long chains in null pointer messages; `ArrayStoreException` for boxes |

The library's part, `String`, `StringBuilder`, `Math` and the number classes, has one test for the common methods each (`tests/strings`). Step 9 compares every method with the JDK on random input.
