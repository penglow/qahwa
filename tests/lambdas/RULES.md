# Rules for lambdas and method references

By section of JLS 25, for milestone 4. Tests are the programs in `tests/lambdas`, named as `lambdas/Name`; `Bad*` programs must be rejected with one error. A gap is a rule of the section that no program here tests, or the part of the rule that is missing.

| Section | Rule | Tests | Gap |
|---|---|---|---|
| 9.8 | A functional interface is an interface (not sealed) with one abstract method besides public `Object` methods | lambdas/OwnInterfaces, lambdas/BadNotFunctional, lambdas/BadFunctionalAnnotation | no test for a sealed interface |
| 9.8 | Public `Object` methods redeclared in the interface do not count as abstract methods | lambdas/OwnInterfaces | |
| 9.8 | Several inherited abstract methods count as one when their signatures are override-equivalent and return-type-substitutable | lambdas/OwnInterfaces | no test for inherited methods with covariant return types |
| 9.8 | An interface with only `Object` methods, or with `clone` redeclared public, is not functional | | no test |
| 9.8 | Default and static methods do not count; defaults can call the abstract method and be used through a lambda | lambdas/OwnInterfaces | |
| 9.8 | Instances come from classes, lambdas or method references | lambdas/Basics, lambdas/StaticRefs, lambdas/BoundRefs | |
| 9.8 | Functional interface types: non-generic, parameterized and wildcard-parameterized | lambdas/OwnInterfaces, lambdas/Inference | |
| 9.8 | Raw type of a generic functional interface | lambdas/Bridges | no test creates a lambda or method reference with a raw functional interface target |
| 9.8 | Intersection type as a functional interface type | lambdas/Inference | |
| 9.9 | Function type takes parameter and return types from the method whose signature is a subsignature of all and whose return type fits all | lambdas/OwnInterfaces | no test for choosing among inherited methods with covariant return types |
| 9.9 | Function type throws clause is derived from all abstract methods | lambdas/Checked | no test for combining inherited throws clauses |
| 9.9 | Parameterized functional interface substitutes its type arguments into the function type | lambdas/OwnInterfaces, lambdas/Primitives, lambdas/Inference | |
| 9.9 | Wildcard-parameterized functional interface uses the non-wildcard parameterization | lambdas/Inference | no test for unbounded wildcards or interdependent type parameter bounds |
| 9.9 | Raw functional interface has the erasure as its function type | lambdas/Bridges | |
| 9.9 | Intersection type has the function type of its notional functional interface | lambdas/Inference | |
| 9.9 | Nondeterministic choices between equivalent methods/returns do not matter | | no test |
| 15.13 | Forms of method reference: expression name, primary, reference type, `super`, `TypeName.super`, `ClassType::new`, `ArrayType::new` | lambdas/BoundRefs, lambdas/UnboundRefs, lambdas/StaticRefs, lambdas/SuperRefs, lambdas/ConstructorRefs, lambdas/ArrayRefs | |
| 15.13 | Type arguments after `::` and on generic types; wildcards forbidden there | lambdas/StaticRefs, lambdas/UnboundRefs, lambdas/ConstructorRefs | no test for explicit constructor type arguments (`T::<A>new`) or rejecting wildcard type arguments |
| 15.13 | `super::` and `TypeName.super::` restrictions: enclosing class/interface, direct superinterface, not `Object`, not static or early construction context, declaration not abstract | lambdas/SuperRefs | no test for the invalid forms |
| 15.13 | `ClassType::new`: accessible, non-abstract, non-enum; no wildcard type arguments; raw with type arguments error | lambdas/ConstructorRefs | no test for abstract class, enum, wildcard parameterized class or raw type with type arguments |
| 15.13 | `ArrayType::new` requires a reifiable array type | lambdas/ArrayRefs | no test for a non-reifiable array type |
| 15.13 | Inner class constructor reference takes its enclosing instance from lexical context | lambdas/ConstructorRefs | |
| 15.13 | Method reference is a poly expression; target type selects overloaded method and infers or accepts type arguments | lambdas/StaticRefs, lambdas/Overloads, lambdas/BoundRefs, lambdas/UnboundRefs, lambdas/ConstructorRefs, lambdas/FunctionalSubtypes | |
| 15.13 | Method reference only in assignment, invocation or casting context | | no test of invalid contexts or of a method reference cast |
| 15.13 | Evaluation produces a functional interface instance without executing the method | lambdas/InitOrder, lambdas/BoundRefs, lambdas/StaticRefs | |
| 15.13.1 | Search type: expression type, captured reference type, superclass for `super`, named class or interface for `TypeName.super`; `::new` is notional | lambdas/BoundRefs, lambdas/UnboundRefs, lambdas/SuperRefs, lambdas/ConstructorRefs, lambdas/ArrayRefs | |
| 15.13.1 | `ReferenceType::name` searches arities n and n-1 for static or instance methods | lambdas/StaticRefs, lambdas/UnboundRefs, lambdas/Overloads | no test for ambiguity between a static and an instance candidate of the same name |
| 15.13.1 | Constructors of a class type: overloads, generic/diamond types, inner classes, local and static nested classes; single notional array constructor | lambdas/ConstructorRefs, lambdas/ArrayRefs | no test for varargs constructors or generic constructor type arguments |
| 15.13.1 | Most specific method for exact and inexact references; static/instance choice; static declaration requires a simple or qualified name | lambdas/StaticRefs, lambdas/Overloads, lambdas/BadRefStaticness, lambdas/BadRefAmbiguous, lambdas/BadRefNotFound | no test for a static method named through a non-name reference type |
| 15.13.1 | Generic type name as receiver infers its type arguments; `ClassType::new` behaves like diamond | lambdas/ConstructorRefs, lambdas/UnboundRefs | |
| 15.13.1 | Exact reference has one declaration and no adaptation; inexact needs boxing, widening or varargs | lambdas/StaticRefs, lambdas/BoundRefs, lambdas/UnboundRefs, lambdas/Overloads | |
| 15.13.1 | `super`/`TypeName.super` declaration rules: abstract declaration, early construction context, shadowing by another superinterface | lambdas/SuperRefs | no test for the invalid cases |
| 15.13.1 | Inner class constructor reference fails without an accessible enclosing instance | lambdas/ConstructorRefs | no test for the missing enclosing instance error |
| 15.13.2 | Compatibility with a functional interface type through congruence with the function type of the ground target type; expression type is that ground target type | lambdas/BoundRefs, lambdas/UnboundRefs, lambdas/StaticRefs, lambdas/ConstructorRefs, lambdas/FunctionalSubtypes, lambdas/Inference | |
| 15.13.2 | Wildcard-parameterized target uses its non-wildcard parameterization as ground target | lambdas/Inference | |
| 15.13.2 | Congruence checks the single declaration and the result (void, subtype or assignment-compatible with adaptation) | lambdas/StaticRefs, lambdas/ConstructorRefs, lambdas/ArrayRefs, lambdas/BoundRefs, lambdas/UnboundRefs | |
| 15.13.2 | Method reference may be congruent with a generic function type | lambdas/ConstructorRefs | |
| 15.13.2 | Unchecked conversion in a reference produces an unchecked warning | | no test |
| 15.13.2 | Classes mentioned by target or function type must be accessible | | no test |
| 15.13.2 | Notional override and bridge checks for the functional interface methods | | no test for method reference bridges |
| 15.13.2 | Checked exceptions of the chosen method must be allowed by the function type throws clause | lambdas/Checked, lambdas/BadRefThrows | |
| 15.13.3 | Expression or primary receiver is evaluated immediately, once; null raises `NullPointerException` at creation; abrupt receiver propagates | lambdas/BoundRefs | no test for a receiver expression that throws |
| 15.13.3 | Bodies of the produced class: bound receiver, unbound first parameter as receiver, super target, constructor creation, array creation `new Type[size][]...` | lambdas/BoundRefs, lambdas/UnboundRefs, lambdas/SuperRefs, lambdas/ConstructorRefs, lambdas/ArrayRefs, lambdas/StaticRefs | no test for method reference targeting an intersection type |
| 15.13.3 | Erased parameter types are checked before invocation, throwing `ClassCastException` | lambdas/Bridges | no test for the method reference form of this check |
| 15.13.3 | Produced class overrides no other functional interface or `Object` methods | lambdas/OwnInterfaces | no test for method reference `Object` methods |
| 15.13.3 | `super` target is bound when the reference is evaluated; constructor enclosing instance comes from the site | lambdas/SuperRefs, lambdas/BoundRefs, lambdas/ConstructorRefs | |
| 15.13.3 | Receiver is evaluated when the reference is evaluated, not on later invocations; null primary always fails at creation | lambdas/BoundRefs, lambdas/BadRefStaticness | |
| 15.27 | Lambda syntax has formal parameters and an expression or block body | lambdas/Basics, lambdas/UnnamedParams, lambdas/LambdaStatements | |
| 15.27 | Lambda expressions are poly expressions, allowed only in assignment, invocation or casting contexts | lambdas/Contexts, lambdas/BadLambdaNoTarget, lambdas/BadLambdaVar | no test for a lambda in another disallowed context, such as a statement |
| 15.27 | Evaluation produces a functional interface instance without executing the body | lambdas/Evaluation, lambdas/InitOrder | |
| 15.27 | A lambda cannot declare type parameters | | no test |
| 15.27.1 | Parameter lists: empty parentheses, single parameter with or without parentheses, typed, `final`, annotated, `var` or concise inferred parameters | lambdas/Basics, lambdas/UnnamedParams | no test for a variable arity lambda parameter or annotations on `var`/varargs |
| 15.27.1 | Unnamed lambda parameter `_` may appear alone, typed, with `var` or several times, and cannot be referred to by name | lambdas/UnnamedParams | no test for rejecting a reference to `_` |
| 15.27.1 | Inferred and declared parameter types; all parameters explicitly typed makes the lambda explicit, all inferred makes it implicit; types are inferred before the body is checked | lambdas/Basics, lambdas/Primitives, lambdas/Inference, lambdas/Overloads, lambdas/BadAmbiguousLambda | |
| 15.27.1 | A lambda cannot mix declared and inferred parameter types, nor identifiers and `var` | | no test |
| 15.27.1 | `var` cannot carry brackets; `final` at most once; annotations and `final` only on normal parameter specifiers | lambdas/Basics | no test for the invalid forms |
| 15.27.1 | At most one variable arity parameter, in last position; a varargs parameter is an array parameter; `int...` and `int[]` are equivalent | | no test |
| 15.27.1 | Duplicate parameter names are an error; several unnamed parameters are allowed | lambdas/UnnamedParams | no test for duplicate named parameters |
| 15.27.1 | A `final` lambda parameter cannot be assigned in the body | | no test |
| 15.27.1 | Parameters are initialized from arguments at invocation and named in the body; a parameter may hide a field but not an enclosing local variable | lambdas/Basics, lambdas/Captures, lambdas/UnnamedParams, lambdas/BadLambdaShadow | no test for restrictions on a parameter name used from a nested class or lambda |
| 15.27.2 | Expression or block body is executed at invocation like a method body | lambdas/Basics, lambdas/LambdaStatements, lambdas/Evaluation | |
| 15.27.2 | Names, `this`, `super` and accessibility are those of the surrounding context; lambda parameters may introduce names | lambdas/ThisInLambda, lambdas/Captures, lambdas/SuperRefs | |
| 15.27.2 | A block is void-compatible if every return has no expression | lambdas/LambdaStatements, lambdas/BadLambdaVoidReturnsValue | |
| 15.27.2 | A block is value-compatible if it cannot complete normally and every return has an expression | lambdas/LambdaStatements, lambdas/Basics, lambdas/BadLambdaMissingReturn | |
| 15.27.2 | A block that is neither void-compatible nor value-compatible is an error | | no test |
| 15.27.2 | Result expressions of a value-compatible block are its return expressions | lambdas/Basics, lambdas/LambdaStatements | |
| 15.27.2 | Captured locals, parameters and exception parameters must be final or effectively final | lambdas/Captures, lambdas/Primitives, lambdas/BadNotEffectivelyFinal, lambdas/BadNotEffectivelyFinalLoop | |
| 15.27.2 | A captured local must be definitely assigned before the lambda body | lambdas/Captures, lambdas/BadLambdaUninitialized | |
| 15.27.2 | Basic loop variables are not effectively final; enhanced-for variables are distinct each iteration | lambdas/Captures, lambdas/BadNotEffectivelyFinalLoop | |
| 15.27.2 | Similar capture rules apply inside an inner class | lambdas/Nested | |
| 15.27.3 | Lambda compatible with a functional interface target when congruent with the function type of the ground target type; explicit lambda on a wildcard target uses 18.5.3, implicit lambda uses non-wildcard parameterization | lambdas/Inference, lambdas/FunctionalSubtypes, lambdas/Contexts | no test for rejecting an invalid wildcard parameterization |
| 15.27.3 | The function type must have no type parameters | lambdas/ConstructorRefs | no test for a lambda targeting a generic function type (only the method reference case is tested) |
| 15.27.3 | Congruence requires equal parameter count; explicit parameter types must equal the function type's parameter types | lambdas/Basics, lambdas/Primitives, lambdas/Overloads, lambdas/BadParameterCount | no test for mismatched explicit parameter types (boxing, widening or contravariance) |
| 15.27.3 | Void result: the body is a statement expression or a void-compatible block | lambdas/Basics, lambdas/LambdaStatements, lambdas/BadLambdaVoidReturnsValue | |
| 15.27.3 | Non-void result: expression or block result expressions are assignment-compatible with the return type, including boxing and widening | lambdas/Primitives, lambdas/Basics, lambdas/LambdaStatements, lambdas/BadLambdaResult | |
| 15.27.3 | Lambda type is the ground target type; mentioned classes must be accessible | lambdas/Contexts | no test for inaccessible classes |
| 15.27.3 | Notional override and bridge checks of the functional interface methods | | no test |
| 15.27.3 | Checked exceptions thrown by the body must be allowed by the function type | lambdas/Checked, lambdas/BadLambdaChecked | |
| 15.27.3 | A statement expression body returns its value for a value target and discards it for a void target | lambdas/LambdaStatements, lambdas/Basics | |
| 15.27.3 | An explicitly typed lambda argument makes overload resolution prefer the method avoiding boxing or unboxing of the result | lambdas/Overloads | |
| 15.27.4 | Evaluation produces an instance implementing the target functional interface and any intersection interfaces | lambdas/Inference | no test for lambda identity or `identityHashCode` |
| 15.27.4 | Evaluation of the lambda is distinct from execution of its body | lambdas/Evaluation, lambdas/InitOrder | |
| 15.27.4 | The class overrides the function type methods only; other interface methods are not overridden, `Object` methods are not implemented from the interface | lambdas/OwnInterfaces | |
| 15.27.4 | Before the body runs, erased parameter types are checked and a wrong argument throws `ClassCastException` | lambdas/Bridges | no test for the method reference form |
| 15.27.4 | A lambda whose target is `Serializable` (or an intersection including it) produces a serializable object | lambdas/Inference | no test for a custom functional interface extending `Serializable` |
| 15.27.4 | Insufficient memory during allocation throws `OutOfMemoryError` | | no test |
| 15.12.2.1 | A lambda is potentially compatible when arity matches and its body shape fits the void or value result of the function type | lambdas/Overloads, lambdas/BadParameterCount, lambdas/BadAmbiguousLambda | |
| 15.12.2.1 | A method reference is potentially compatible when arity n has a potentially applicable method (static arity n or instance arity n-1) | lambdas/StaticRefs, lambdas/UnboundRefs, lambdas/BoundRefs, lambdas/Overloads, lambdas/BadRefNotFound, lambdas/BadRefStaticness | |
| 15.12.2.1 | A lambda or method reference is potentially compatible with a type variable of the candidate method | lambdas/Inference | |
| 15.12.2.1 | Potential compatibility of parenthesized, conditional and switch expressions follows their operands | lambdas/Contexts | |
| 15.12.2.1 | Class instance creation, method invocation and standalone expressions are potentially compatible with any type | | no test mixing a lambda and a standalone argument in overload choice |
| 15.12.2.2 | Implicitly typed lambdas are not pertinent to applicability | lambdas/Overloads, lambdas/BadAmbiguousLambda, lambdas/Inference | no test where an implicit lambda selects an overload only by its body type |
| 15.12.2.2 | Inexact method references are not pertinent to applicability | lambdas/Overloads, lambdas/StaticRefs | |
| 15.12.2.2 | Explicit lambdas and exact references targeting a type variable of a generic method are not pertinent | lambdas/Inference | no test of this pertinence during overload choice |
| 15.12.2.2 | An explicitly typed lambda whose body or result expression is not pertinent is not pertinent | lambdas/Inference | no test of a poly result expression in overload choice |
| 15.12.2.2 | Parenthesized or conditional arguments with a non-pertinent operand are not pertinent | | no test |
| 15.12.2.2 | Phase 1 strict invocation accepts only strictly compatible pertinent arguments; unboxing is tried only in a later phase | lambdas/Overloads, lambdas/StaticRefs | |
| 15.12.2.2 | Generic method applicability is inferred during phase 1; explicit type arguments are checked against bounds | lambdas/Inference, lambdas/StaticRefs | |
| 15.12.2.2 | If strict methods are applicable, the most specific is chosen; otherwise loose or variable arity phases follow | lambdas/Overloads, lambdas/StaticRefs | no test for a tie between a fixed arity and a varargs overload |
| 15.12.2.5 | More specific method: parameter subtyping, variable arity, generic method comparison | lambdas/Overloads, lambdas/FunctionalSubtypes, lambdas/StaticRefs | no test for a varargs versus fixed arity overload choice |
| 15.12.2.5 | Functional interface S is more specific than unrelated T with the same parameter types by return type rules for an explicitly typed lambda | lambdas/Overloads | no test for nested functional interface return types or reference-to-primitive result rules |
| 15.12.2.5 | Same return type rules for an exact method reference | | no test |
| 15.12.2.5 | Specificity recurses into parenthesized, conditional and switch operands | | no test |
| 15.12.2.5 | No most specific method means ambiguity | lambdas/BadAmbiguousLambda, lambdas/BadRefAmbiguous | |
| 15.12.2.5 | Throws clause of the most specific method is derived from the maximally specific methods | | no test |
| 16.1.10 | After a lambda expression a variable has the same assignment state as before; assignments inside the body do not count after it | lambdas/Captures, lambdas/BadLambdaUninitialized | no positive test of a variable assigned after the lambda expression |
| 16.1.10 | Before the lambda body a variable is definitely assigned iff it was before the lambda expression; it is never definitely unassigned there | lambdas/Captures, lambdas/BadLambdaUninitialized | no test for assigning a blank outer local inside a lambda |
| 16.1.10 | Definite assignment inside a lambda body follows block rules | lambdas/LambdaStatements | no test for an uninitialized local inside a lambda body |
| 16.1.10 | Definite assignment flows through immediate subexpressions from left to right | | no test for assignment state through arguments of a call containing a lambda |
| 4.12.4 | A final variable is assigned once; the state of an object it refers to may still change | lambdas/Captures | |
| 4.12.4 | Constant variable: final primitive or `String` initialized by a constant expression | lambdas/InitOrder | |
| 4.12.4 | A local with initializer is effectively final if never reassigned and never incremented or decremented | lambdas/Captures, lambdas/Primitives, lambdas/BadNotEffectivelyFinal, lambdas/BadNotEffectivelyFinalLoop | |
| 4.12.4 | A local without initializer is effectively final if assigned only while definitely unassigned and never incremented or decremented | lambdas/Captures | no test where a blank local is assigned twice |
| 4.12.4 | Method, constructor, lambda and exception parameters count as effectively final locals when captured | lambdas/Captures, lambdas/Primitives | no test for a reassigned parameter captured by a lambda |
| 4.12.4 | Interface fields, try-with-resources resources and multi-catch parameters are implicitly final | | no test |
| 4.12.4 | Adding or removing `final` does not change whether a variable is effectively final | lambdas/Captures, lambdas/Primitives | |
| 18.2.1 | Constraint `Expression -> T` for a proper type reduces to loose invocation compatibility | lambdas/Primitives, lambdas/Inference | |
| 18.2.1 | Poly expressions reduce through parentheses, nested generic invocations/creations, conditional branches and switch result expressions | lambdas/Contexts, lambdas/Inference | |
| 18.2.1 | Constraint `LambdaExpression -> T` where T mentions inference variables: functional interface, ground target type, arity, explicit parameter equality, void/value shape, result expressions to inference variables | lambdas/Inference, lambdas/Overloads, lambdas/BadLambdaNoTarget, lambdas/BadNotFunctional, lambdas/BadParameterCount, lambdas/BadAmbiguousLambda | no test for the special case of an implicitly typed lambda with a non-proper parameter type |
| 18.2.1 | Exceptions do not produce bounds during applicability; they are constraints only in 18.2.5 | lambdas/Checked | no test of overload choice where only thrown exceptions differ |
| 18.2.1 | Result expressions of a lambda produce constraints on the target return type (expression body, or each return expression of a block) | lambdas/Inference, lambdas/Primitives | |
| 18.2.5 | Constraint `LambdaExpression -> throws T`: T functional interface, implicit parameters and return proper, checked exceptions of the body fitted to proper throws types or new subtype and throws bounds | lambdas/Checked, lambdas/BadLambdaChecked | no test for several inferred throws variables or several distinct checked exception types |
| 18.2.5 | Constraint `MethodReference -> throws T`: checked exceptions of the chosen declaration fitted to the function type throws clause, with proper types required for inexact references | lambdas/Checked, lambdas/BadRefThrows | no test for an inexact method reference in generic throws inference |
| 18.2.5 | Exception containment is checked after overload resolution and does not affect applicability | | no test |
| 18.2.5 | Only top-level lambdas generate throws constraints; nested returned lambdas do not | | no test |
| 18.5.2.2 | After the method is chosen, non-pertinent arguments (implicit lambdas, inexact method references) produce target constraints | lambdas/Inference, lambdas/Overloads | |
| 18.5.2.2 | Lambda arguments add throws constraints and constraints from their result expressions recursively through blocks, nested lambdas, conditional expressions and poly invocations | lambdas/Inference, lambdas/Checked | no test for conditional, switch or poly result expressions inside a lambda argument |
| 18.5.2.2 | Method reference arguments add throws constraints; poly expressions inside arguments add their own constraints | lambdas/Checked, lambdas/Inference | no test for poly expressions nested inside a method reference argument |
| 18.5.2.2 | Input and output variables of constraints and their resolution order; cycles and failed resolution | lambdas/Inference | no test for cyclic constraint ordering or a resolution failure |
| 18.5.3 | Explicitly typed lambda targeting a wildcard-parameterized functional interface infers that parameterization from its parameter types | lambdas/Inference | no test for invalid parameterization or several type parameters/wildcards |
| 18.5.3 | Implicitly typed lambda targeting a wildcard-parameterized functional interface uses the non-wildcard parameterization | lambdas/Inference | |
| 12.4.1 | A class or interface initializes before instance creation, static method invocation, or use/assignment of a non-constant static field declared by it | lambdas/InitOrder | no test for static field assignment or access through a subclass name initializing only the declaring class |
| 12.4.1 | Class initialization initializes superclasses and superinterfaces that declare default methods | lambdas/InitOrder | no test for a superclass chain or several default-method interfaces |
| 12.4.1 | Interface initialization does not initialize its superinterfaces | | no test |
| 12.4.1 | Static field reference initializes only the class or interface that declares the field, even through a subtype name | | no test |
| 12.4.1 | Reflective methods cause initialization | | no test (reflection is not used in tests) |
| 12.4.1 | A class or interface is not initialized under any other circumstance; creating a lambda or method reference, creating an array, or reading a constant variable does not initialize it | lambdas/InitOrder, lambdas/Evaluation | no test for class literals or other non-triggering forms |
| 12.4.1 | Static initializers and class variable initializers run in textual order and cannot forward-reference later class variables | lambdas/InitOrder | no test for textual order or the forward-reference restriction |
| 12.4.1 | Synthetic default methods can trigger interface initialization | | no test |
