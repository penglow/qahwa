# Student-style programs

50 programs that run and 15 that javac rejects. Each was checked with Temurin 25. The recorded results are in the `.expected` files.

## Features

| Feature | Files |
|---|---|
| Class inheritance, abstract classes | BankAccounts, ExceptionChain, FieldHiding, GenericPair, Shapes, StaticCounters, UncaughtCustom, VendingMachine |
| Interfaces | AnimalInterface, InterfaceGeneric, LambdaOps, SealedExpr |
| Generics | GenericPair, GenericStack |
| ArrayList | BankAccounts, DivideByZero, InterfaceGeneric, LambdaOps, LibrarySystem, ListRemoval, MinHeapByHand, Recursion, TreeMapLeaderboard |
| LinkedList | LinkedListDeque, Simulation |
| HashMap | LibrarySystem, Recursion, UncaughtCustom, UncaughtNull, WordCount |
| TreeMap | StreamGrouping, TreeMapLeaderboard, WordCount |
| HashSet | RecordPoints, SetOps |
| PriorityQueue | TaskQueue |
| ArrayDeque | BfsGrid, BracketMatcher |
| Iterators | InterfaceGeneric, LinkedListDeque, ListRemoval, MyLinkedList |
| StringBuilder | BinaryTree, CaesarCipher, MyLinkedList |
| String methods | BfsGrid, BinaryTree, BracketMatcher, CaesarCipher, EnumStateMachine, GenericStack, HashTableByHand, InterfaceGeneric, LinkedListDeque, ListRemoval, MazeSolver, Recursion, ShoppingCart, StringMethods, UncaughtNull, WordCount |
| String.format / printf | BankAccounts, FormatTable, MatrixMultiply, MatrixRotate, Shapes, ShoppingCart, StudentGrades |
| 2D arrays | BfsGrid, MatrixMultiply, MatrixRotate, MazeSolver, NQueens |
| Hand-written list/tree/table | BinaryTree, HashTableByHand, MyLinkedList |
| Enums | EnumDays, EnumStateMachine |
| Records | GenericPair, RecordPoints, SealedExpr, ShoppingCart, Simulation, StreamGrouping, TaskQueue |
| Switch expressions | EnumDays, SealedExpr, VendingMachine |
| Sealed + pattern matching | SealedExpr |
| Lambdas | BracketMatcher, DivideByZero, EnumStateMachine, InterfaceGeneric, LambdaOps, SealedExpr, ShoppingCart, StreamBasics, StreamGrouping, StudentGrades, TreeMapLeaderboard, VendingMachine |
| Streams / Collectors | ShoppingCart, StreamBasics, StreamGrouping, StudentGrades |
| Exceptions | BankAccounts, ExceptionChain, FieldHiding, FinallyOrder, GenericStack, InterfaceGeneric, ListRemoval, RecordPoints, UncaughtCustom, VendingMachine |
| finally | BankAccounts, ExceptionChain, FinallyOrder, UncaughtCustom, VendingMachine |
| Uncaught exception ends the program | DivideByZero, UncaughtCustom, UncaughtIndex, UncaughtNull |

## Compile errors

| File | Mistake |
|---|---|
| BadArgumentCount | wrong argument count to constructor |
| BadDuplicateVariable | variable already defined |
| BadFinalAssign | assign to final field |
| BadImport | missing import |
| BadMissingCast | lossy double to int |
| BadMissingMethod | interface method not implemented |
| BadMissingReturn | missing return |
| BadNonStatic | instance method from static context |
| BadOverride | override with different return type |
| BadSemicolon | missing semicolon |
| BadUncheckedRule | checked exception not caught or declared |
| BadUndefinedName | undefined variable |
| BadUninitialized | variable might not be initialized |
| BadUnreachable | unreachable statement |
| BadWrongType | String assigned to int |
