# Rules for exceptions, stack traces and resources

By section of JLS 25. Tests are the programs of this folder. A gap is a rule without a test; it gets one in the step that builds it. Names starting with `Bad` are rejected by `javac`.

| Section | Rule | Tests | Gaps |
|---|---|---|---|
| 8.4.6 | A `throws` clause names class types or type variables, each a subtype of `Throwable` | exceptions/GenericThrow, exceptions/UncheckedInOverride, exceptions/BadThrowsType | |
| 8.4.6 | Type variables are allowed in `throws` | exceptions/GenericThrow | |
| 8.4.6 | Unchecked exception classes may be named in `throws` | exceptions/UncheckedInOverride | |
| 8.4.6 | A checked exception from the body must be declared or caught | exceptions/BadUnreported | |
| 8.4.6 | An overriding method may throw fewer, narrower or unchecked exceptions only | exceptions/UncheckedInOverride, exceptions/BadOverrideThrows | |
| 8.8.5 | A constructor `throws` clause has the same structure and behavior as a method's | exceptions/ConstructorThrows, exceptions/BadSuperCtorThrows | explicit `this(...)` arguments throwing a checked exception not tested |
| 11.1.1 | `Throwable` is the root; `Exception` and `Error` are direct subclasses; `RuntimeException` is a direct subclass of `Exception` | exceptions/OwnExceptions, exceptions/TryCatch, exceptions/Causes | |
| 11.1.1 | Runtime exceptions extend `RuntimeException`; errors extend `Error`; both are unchecked; other `Throwable` classes are checked | exceptions/OwnExceptions, exceptions/BuiltIn, exceptions/HugeArray, exceptions/StackOverflow | |
| 11.1.1 | Programs may define their own checked and unchecked exception classes | exceptions/OwnExceptions, exceptions/GenericThrow | |
| 11.1.1 | A subclass of `Throwable` cannot be generic | | gap: no test |
| 11.1.2 | An exception is thrown by a `throw` statement | exceptions/ThrowConditional, exceptions/ThrowNull, exceptions/TryCatch | |
| 11.1.2 | An exception is thrown by an enabled `assert` | | gap: assertions are not used in these tests |
| 11.1.2 | The VM synchronously detects an abnormal condition: bad expression, loading/linking/initialization error, resource limit | exceptions/BuiltIn, exceptions/HugeArray, exceptions/InitFails, exceptions/StackOverflowInLibrary | |
| 11.1.2 | The exception is raised at a point specified by the expression or statement, not arbitrarily | exceptions/TryExpressions, exceptions/BuiltIn, exceptions/InitFailsUncaught | |
| 11.1.2 | An asynchronous exception occurs | | gap: no asynchronous test; only synchronous VM errors are tested |
| 11.1.3 | An asynchronous exception is a subclass of `VirtualMachineError` | | gap: no asynchronous test |
| 11.1.3 | `StackOverflowError` may be synchronous from method invocation as well as asynchronous | exceptions/StackOverflow, exceptions/StackOverflowInLibrary | |
| 11.1.3 | `OutOfMemoryError` may be synchronous in creation, class initialization or boxing | exceptions/HugeArray | gap: only array creation is tested; object creation, class initialization and boxing out-of-memory not tested |
| 11.1.3 | A bounded delay is permitted before an asynchronous exception | | gap: not observable here |
| 11.2.1 | A class instance creation can throw from its qualifier, arguments, chosen constructor or anonymous class initializers | exceptions/ConstructorThrows | gap: qualified creation and checked exceptions from anonymous initializers not tested |
| 11.2.1 | A method invocation can throw from its primary, arguments or chosen method's throws clause | exceptions/TryCatch, exceptions/TryExpressions, exceptions/LoopsAndExceptions, exceptions/UncheckedInOverride | |
| 11.2.1 | A lambda expression itself can throw no exception classes | | gap: no lambda body tested with a checked exception |
| 11.2.1 | A switch expression can throw from its selector, rule expressions, rule blocks, throw statements or labeled groups | exceptions/ThrowConditional, exceptions/NestedTry | |
| 11.2.1 | Any other expression can throw iff an immediate subexpression can throw | exceptions/TryExpressions, exceptions/ThrowConditional | |
| 11.2.1 | A method reference's primary can throw | | gap: method references are not used |
| 11.2.2 | A `throw` of static type E (not a catch parameter) can throw E or what its expression can throw | exceptions/ThrowConditional, exceptions/ThrowNull | |
| 11.2.2 | A `throw` of a final or effectively final catch parameter can throw try exceptions compatible with that catch and uncaught earlier | exceptions/Rethrow, exceptions/MultiCatch | |
| 11.2.2 | A `try` can throw from its try block, resource initialization, resource close, catches and finally under the completion rules | exceptions/TryCatch, exceptions/Resources, exceptions/ResourceFailures, exceptions/BadCloseThrows, exceptions/Rethrow | |
| 11.2.2 | A switch statement can throw from its selector, rule expressions, rule blocks, throw statements or labeled groups | exceptions/ThrowConditional, exceptions/NestedTry | |
| 11.2.2 | Any other statement can throw iff a contained expression or statement can throw | exceptions/TryExpressions, exceptions/BadUnreported, exceptions/LoopsAndExceptions | |
| 11.2.2 | A constructor invocation can throw from its arguments or the invoked constructor's throws clause | exceptions/ConstructorThrows, exceptions/BadSuperCtorThrows | gap: argument expression throwing a checked exception in a constructor invocation not tested |
| 11.2.3 | A method or constructor body cannot throw a checked exception unless its throws clause declares a supertype | exceptions/BadUnreported, exceptions/BadSuperCtorThrows, exceptions/ConstructorThrows | |
| 11.2.3 | A lambda body cannot throw a checked exception outside its function type's throws clause | | gap: no test |
| 11.2.3 | A class variable initializer or static initializer cannot throw a checked exception | exceptions/BadStaticInitThrows | gap: BadStaticInitThrows tests normal completion, not a checked exception; no test of checked throw in a static initializer |
| 11.2.3 | An instance variable initializer or instance initializer cannot throw checked unless every explicit constructor declares it | exceptions/BadFieldInitThrows | gap: instance initializer block with a checked exception not tested |
| 11.2.3 | An anonymous class initializer may throw checked exceptions; its generated constructor declares them | | gap: no test |
| 11.2.3 | A catch of checked E1 is an error unless the try can throw a subtype or supertype of E1, unless E1 is `Exception` or above | exceptions/BadNeverThrown, exceptions/TryCatch, exceptions/MultiCatch | |
| 11.2.3 | A catch is an error if a preceding catch catches E1 or a superclass of E1 | exceptions/BadCatchOrder | |
| 11.2.3 | Every multi-catch alternative must catch something the try can throw and earlier catches do not | exceptions/MultiCatch, exceptions/BadMultiCatchSubclass | gap: multi-catch alternative already caught by an earlier catch not tested |
| 11.2.3 | A compiler is encouraged to warn about a redundant narrowing catch after an earlier catch | | gap: warnings not tested |
| 11.3 | An exception goes to the nearest dynamically enclosing matching catch; matching compares the runtime class with catchable classes | exceptions/TryCatch, exceptions/MultiCatch, exceptions/NestedTry, exceptions/LoopsAndExceptions | |
| 11.3 | Callers include method invocations, instance creation, initializers and static initialization triggers | exceptions/TryCatch, exceptions/ConstructorThrows, exceptions/InitFails, exceptions/InitFailsUncaught, exceptions/MainInitFails | |
| 11.3 | Throwing abruptly completes expressions and statements until a catch; earlier effects stay, later steps never run | exceptions/TryExpressions, exceptions/TryLocals, exceptions/FinallyValues | |
| 11.3 | With no matching catch the thread ends, finally clauses run, and the default uncaught handler prints the trace | exceptions/TraceCause, exceptions/TraceSuppressed, exceptions/TraceCircular, exceptions/TraceOwnToString, exceptions/TraceNullMessage, exceptions/TraceMultiline, exceptions/ResourceTrace, exceptions/InitFailsTwice, exceptions/PrintTrace | |
| 11.3 | A custom uncaught exception handler or ThreadGroup override handles the exception | | gap: threads are not used; TraceOwnPrint shows only the default handler |
| 11.3 | A finally clause runs while an exception propagates even if no catch matches | exceptions/FinallyWays, exceptions/NestedTry, exceptions/FinallyWins | gap: finally before an uncaught top-level trace not directly tested |
| 11.3 | An abrupt finally discards the earlier abrupt reason | exceptions/FinallyWins | |
| 11.3 | Monitors are unlocked when synchronized code completes abruptly | | gap: `synchronized` is not used |
| 14.18 | The thrown expression must be assignable to `Throwable` or be null | exceptions/BadThrowType, exceptions/ThrowNull | |
| 14.18 | A thrown value must be unchecked or null, caught by the containing try, or assignable to a declared throws type | exceptions/BadUnreported, exceptions/Rethrow, exceptions/TryCatch | |
| 14.18 | The expression is evaluated first; abrupt evaluation propagates, non-null is thrown, null creates a `NullPointerException` | exceptions/ThrowNull, exceptions/ThrowConditional | gap: abrupt evaluation of the thrown expression itself not tested |
| 14.18 | A `throw` always completes abruptly; enclosing finally clauses run and may disrupt it | exceptions/FinallyWays, exceptions/FinallyWins, exceptions/NestedTry | |
| 14.18 | An uncaught throw in a method makes the invocation abrupt | exceptions/TryCatch, exceptions/Rethrow, exceptions/LoopsAndExceptions | gap: throw from a lambda body not tested |
| 14.18 | An uncaught throw in a constructor makes instance creation abrupt | exceptions/ConstructorThrows | |
| 14.18 | In a static initializer an `Error` is rethrown as is; anything else becomes `ExceptionInInitializerError` | exceptions/InitFails, exceptions/InitFailsUncaught, exceptions/InitFailsTwice, exceptions/MainInitFails | |
| 14.18 | In an instance initializer checked exceptions must be caught or declared by every constructor | exceptions/ConstructorThrows | gap: checked throw in an instance initializer not tested |
| 14.20 | A try statement is try-catch, try-finally, try-catch-finally or try-with-resources; try alone is an error | exceptions/BadTryAlone, exceptions/TryCatch, exceptions/FinallyWays, exceptions/Resources | |
| 14.20 | A catch declares one parameter of a `Throwable` subtype, no type variable; `final` rules and scope | exceptions/BadCatchType, exceptions/TryCatch, exceptions/MultiCatch | gap: double `final`, type variable in catch, parameter shadowing and capture by nested classes or lambdas not tested |
| 14.20 | Multi-catch alternatives are disjoint subtypes; parameter type is their lub; equivalent to a sequence; implicitly final; uni-catch may be reassigned | exceptions/MultiCatch, exceptions/TryCatch, exceptions/BadMultiCatchSubclass, exceptions/BadAssignMultiCatch | |
| 14.20 | Catch handlers are considered left to right; the earliest match receives the exception | exceptions/TryCatch, exceptions/MultiCatch, exceptions/NestedTry | |
| 14.20 | A finally clause is executed after try and catch no matter how control leaves them | exceptions/FinallyWays, exceptions/NestedTry | |
| 14.20 | Thrown types of a try and catch compatibility follow 11.2.2 and 11.2.3 | exceptions/MultiCatch, exceptions/BadNeverThrown, exceptions/BadCatchOrder, exceptions/Rethrow | |
| 14.20.1 | A normal try completes normally and no catch runs | exceptions/TryCatch, exceptions/TryLocals | |
| 14.20.1 | A thrown V compatible with the leftmost catch is assigned to its parameter; the catch block runs, normal or abrupt | exceptions/TryCatch, exceptions/MultiCatch, exceptions/NestedTry | |
| 14.20.1 | A thrown V matching no catch makes the try complete abruptly with V | exceptions/FinallyWays, exceptions/FinallyWins | |
| 14.20.1 | Any other abrupt completion of the try block (return, break, continue) is preserved | exceptions/TryCatch | |
| 14.20.2 | Normal try runs finally; normal finally completes normally, abrupt finally gives its own reason | exceptions/FinallyWays, exceptions/FinallyWins | |
| 14.20.2 | Caught throw runs catch then finally; normal catch with normal finally completes normally, abrupt finally wins | exceptions/FinallyWays, exceptions/NestedTry, exceptions/Resources | |
| 14.20.2 | Abrupt catch reason R runs finally; normal finally gives R, abrupt finally S discards R | exceptions/FinallyWins, exceptions/FinallyValues | |
| 14.20.2 | Uncaught throw V runs finally; normal finally rethrows V, abrupt finally S discards V | exceptions/FinallyWins, exceptions/FinallyWays | |
| 14.20.2 | Other abrupt try reason R runs finally; normal finally gives R, abrupt finally S discards R | exceptions/FinallyWins, exceptions/FinallyValues, exceptions/FinallyWays | |
| 14.20.3 | Resources are declared local variables or existing variable/field accesses; one declarator, initialized, no brackets, no duplicate names | exceptions/Resources, exceptions/OwnCloseable | gap: invalid declarator lists, brackets and duplicate resource names not tested |
| 14.20.3 | The declared or existing resource's type must be a subtype of `AutoCloseable` | exceptions/Resources, exceptions/OwnCloseable, exceptions/BadResourceType | |
| 14.20.3 | Declared resources are implicitly final; existing resources must be final or effectively final and assigned before the statement | exceptions/Resources, exceptions/OwnCloseable, exceptions/BadResourceAssigned, exceptions/BadResourceNotFinal | gap: existing variable not definitely assigned before try-with-resources not tested |
| 14.20.3 | Resources initialize left to right; init failure closes earlier ones; non-null resources close in reverse; all try to close; later failures are suppressed | exceptions/Resources, exceptions/ResourceFailures, exceptions/ResourceTrace, exceptions/ResourceExits | |
| 14.20.3 | Multiple resources are equivalent to nested single-resource try-with-resources | exceptions/Resources, exceptions/ResourceFailures, exceptions/OwnCloseable | |
| 14.20.3 | A checked exception from `close()` must be handled by the try-with-resources context | exceptions/BadCloseThrows, exceptions/OwnCloseable | |
| 14.20.3.1 | A variable access resource is translated to a local declaration of the same type | exceptions/Resources, exceptions/OwnCloseable | |
| 14.20.3.1 | Basic try-with-resources translates to try-catch-finally with a primary exception and suppression of close failures | exceptions/ResourceFailures, exceptions/ResourceTrace, exceptions/ResourceExits | |
| 14.20.3.1 | Single resource: init failure is thrown; try failure plus normal close throws it; try failure plus close failure suppresses the close failure; normal try plus close failure throws the close failure | exceptions/ResourceFailures, exceptions/OwnCloseable, exceptions/ResourceTrace | |
| 14.20.3.1 | Multiple resources: init failure closes earlier ones and suppresses their close failures | exceptions/ResourceFailures | gap: later initializer failure together with an earlier close failure not tested |
| 14.20.3.1 | Multiple resources: try failure suppresses failures of one or more closes, in order | exceptions/ResourceFailures, exceptions/ResourceTrace | |
| 14.20.3.1 | Multiple resources: normal try makes the rightmost close failure primary and suppresses the rest | exceptions/ResourceFailures | |
| 14.20.3.1 | Reachability and definite assignment of basic try-with-resources follow its translation | exceptions/BadResourceAssigned, exceptions/Resources | gap: reachability and definite assignment beyond resource finality not separately tested |
| 14.20.3.2 | Extended try-with-resources is a basic one inside try-catch-finally; catches see init and close failures; resources close before finally | exceptions/Resources, exceptions/ResourceFailures, exceptions/ResourceExits, exceptions/OwnCloseable | |
| 14.21 | A yield evaluates its expression; abrupt evaluation makes yield abrupt for the same reason; a value yields abruptly | exceptions/NestedTry, exceptions/ThrowConditional | gap: yield whose expression itself throws not tested |
| 14.21 | A yield needs an enclosing switch expression without crossing methods, initializers or lambdas; its expression is not void | | gap: invalid yield targets and void yield not tested |
| 14.22 | A throw statement cannot complete normally, so a following statement in a block is unreachable | exceptions/BadAfterThrow | gap: unreachable statement after yield not tested |
| 14.22 | A try can complete normally iff try or a catch can and finally (if present) can; code after a finally that cannot complete is unreachable | exceptions/BadUnreachableAfterFinally, exceptions/FinallyWays, exceptions/FinallyWins | |
| 14.22 | The try block is reachable iff the try statement is reachable | | gap: try block after an abrupt statement not tested |
| 14.22 | A catch block is reachable iff its type is unchecked or `Exception` or above, or the try can throw a compatible checked exception, and no earlier catch catches it | exceptions/BadCatchOrder, exceptions/BadNeverThrown, exceptions/TryCatch | |
| 14.22 | A catch body is reachable iff its catch is reachable; finally is reachable iff the try statement is reachable | | gap: unreachable catch body or finally after an abrupt statement not tested |
| 14.22 | A switch rule throw statement is reachable iff the switch block is reachable | | gap: unreachable throw in a switch rule not tested |
| 14.22 | A break or continue exits a statement through try only if enclosing finally clauses can complete normally | exceptions/FinallyWins, exceptions/FinallyWays | gap: no test of break through a finally that cannot complete normally |
| 15.6 | Expressions complete normally or abruptly with a thrown value; an abrupt subexpression aborts the whole expression and skips later steps | exceptions/TryExpressions, exceptions/ThrowConditional | |
| 15.6 | Predefined operators throw runtime exceptions for divide and remainder by zero, null access, array bounds, cast, array store, unboxing, negative array size and throw null | exceptions/BuiltIn, exceptions/ThrowNull | |
| 15.6 | Creation, concatenation, boxing and lambdas throw `OutOfMemoryError` when memory is insufficient | exceptions/HugeArray | gap: only array creation out-of-memory tested |
| 15.6 | A switch expression or enhanced switch throws `MatchException` when no label applies | | gap: not tested; needs enums or patterns |
| 15.6 | A method invocation or class instance creation is abrupt when the method body or constructor is abrupt | exceptions/TryCatch, exceptions/ConstructorThrows, exceptions/Rethrow, exceptions/LoopsAndExceptions | |
| 15.6 | Linkage errors and virtual machine errors may occur during expression evaluation | exceptions/InitFails, exceptions/InitFailsTwice, exceptions/MainInitFails, exceptions/HugeArray, exceptions/StackOverflow | |
| 15.6 | Side effects already done before an exception remain visible and no later step is performed | exceptions/TryExpressions, exceptions/TryLocals, exceptions/FinallyValues | |
| 16.2.15 | V is assigned before the try block iff it is assigned before the try statement | exceptions/TryLocals | gap: no negative test for a variable unassigned before try |
| 16.2.15 | V is definitely assigned before a catch block iff it is definitely assigned before the try block | exceptions/TryLocals | gap: no Bad test for reading in catch a variable assigned only in try |
| 16.2.15 | V is definitely unassigned before a catch block only if it is unassigned after try and before every return, throw, break, continue and assert in try | exceptions/BadFinalInTry | gap: only the unassigned-after-try condition tested; abrupt exits in try not tested |
| 16.2.15 | Without finally, V is assigned after try-catch iff assigned after try and after every catch | exceptions/TryLocals, exceptions/BadUnassignedAfterTry | |
| 16.2.15 | With finally, V is assigned after the try statement iff assigned after try and catches or assigned after finally | exceptions/TryLocals, exceptions/BadUnassignedAfterTry | |
| 16.2.15 | With finally, V is definitely unassigned after the try statement iff it is definitely unassigned after finally | | gap: no test |
| 16.2.15 | V is definitely assigned before finally iff definitely assigned before the try statement | exceptions/TryLocals | gap: no negative test for unassigned before try used in finally |
| 16.2.15 | V is definitely unassigned before finally only if unassigned after try, before abrupt exits and after every catch | | gap: no test |
