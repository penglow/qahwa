# Rules for type patterns in `instanceof`

By section of JLS 25, for type patterns. Tests are the programs in `tests/patterns`, named as `patterns/Name`; `Bad*` programs must be rejected with one error. Snippets are the lines of `tests/new-patterns.txt`; the Snippets column names the kind of line that tests the rule. Record patterns, patterns in switch case labels, and `when` guards are out of scope; they are named gaps where these sections mention them.

| Section | Rule | Tests | Snippets | Gap |
|---|---|---|---|---|
| 6.3.1 | Only `&&`, `||`, `!`, `?:`, `instanceof`, switch expressions and parentheses introduce pattern variables | patterns/Conditions, patterns/Nested | `&`, `^`, `== true` and expression statements do not give scope | |
| 6.3.1.1 | A variable introduced by `a` when true is matched at `b` of `a && b` | patterns/Conditions, patterns/Nested, patterns/PointEquals | uses of `s` on the right of `&&` | |
| 6.3.1.1 | `a && b` introduces a variable when true iff `a` or `b` does | patterns/Nested, patterns/Conditions | chained `&&` with several variables | |
| 6.3.1.1 | No rule for `a && b` when false | patterns/Conditions | use after an `&&` whose left side is false is an error | |
| 6.3.1.1 | Same name introduced by both operands when true is an error | | same name in `a && b`, both positive | |
| 6.3.1.1 | Same name introduced by both operands when false is an error | | same name in `!(a)` and `!(b)` under `&&` | |
| 6.3.1.2 | A variable introduced by `a` when false is matched at `b` of `a || b` | patterns/Conditions, patterns/Nested | use of `s` in the right operand of `!(... ) || s.isEmpty()` | |
| 6.3.1.2 | `a || b` introduces a variable when false iff `a` or `b` does | patterns/Nested | chain of negated patterns in `||` | |
| 6.3.1.2 | No rule for `a || b` when true | patterns/Conditions | use in the right operand of a positive `||` and after the if | |
| 6.3.1.2 | Same name introduced by both operands when true is an error | | same name in `a || b` | |
| 6.3.1.2 | Same name introduced by both operands when false is an error | | same name in `!(a) || !(b)` | |
| 6.3.1.3 | `!a` introduces when true what `a` introduces when false, and the reverse | patterns/Conditions, patterns/Nested, patterns/Definite | `!!(o instanceof String s)`, negated `&&`, `||`, `?:` | |
| 6.3.1.4 | A variable introduced by `a` when true is matched at `b` of `a ? b : c` | patterns/Conditions, patterns/Nested, patterns/SideEffects | uses in the true branch of `?:` | |
| 6.3.1.4 | A variable introduced by `a` when false is matched at `c` | patterns/Conditions, patterns/Nested | `!(...) ? x : s` uses | |
| 6.3.1.4 | `a ? b : c` introduces no variable when true or false | patterns/Conditions | use after the conditional in an if condition and in a `var` initializer | |
| 6.3.1.4 | Same-name errors between `a`, `b` and `c` | | same name in `a` and `c` and in `a` and `b` | same name introduced by both `b` and `c` when the condition is unrelated |
| 6.3.1.5 | `a instanceof p` introduces a variable when true iff `p` declares it | all programs, patterns/Unnamed | every positive pattern test | record pattern declarations |
| 6.3.1.5 | No variable is introduced by `instanceof` when false | patterns/Conditions, patterns/BadElseScope | use in the else branch, on the right of `||`, and after a positive if | |
| 6.3.1.5 | A pattern variable cannot shadow another local variable | patterns/BadShadowParam, patterns/ShadowField | redeclaration snippets under 6.4 | |
| 6.3.1.6 | A variable introduced by a switch label is matched in its rule expression, block, or statement group | | arm expressions, arm blocks and colon groups with `yield` use pattern variables from their own conditions | a variable introduced by a switch label needs a pattern case or guard, out of scope |
| 6.3.1.6 | A variable introduced by a statement in a switch group is matched in the following statements of the group | patterns/SwitchFlow | `if` with `yield` or `break` followed by a `yield` or statement in the same group; use in the next group is an error | |
| 6.3.1.7 | `(a)` introduces when true and false exactly what `a` introduces | patterns/Conditions, patterns/Nested | parenthesized patterns in `if`, `&&` and `||`; `instanceof (String s)` is a syntax error | |
| 6.3.2 | Statement scope can include substatements and following statements | all programs, patterns/Exits, patterns/Loops, patterns/SwitchFlow | scope uses and errors around statements | |
| 6.3.2.1 | A variable introduced by a block statement S is matched at following statements of the block | patterns/Exits, patterns/Definite, patterns/Loops | use after an if that exits, and error after the block ends | |
| 6.3.2.2 | A variable introduced by `if (e) S` is matched at S; `if (e) S` introduces a variable when `e` is false and S cannot complete normally | patterns/Exits, patterns/Conditions, patterns/Shapes, patterns/Expr | `return`, `throw`, `break`, `continue`, `yield` as ways out; use after a complete-then if is an error | a condition whose completion depends on a constant variable |
| 6.3.2.2 | For `if (e) S else T`, variables from `e` when true are matched at S and when false at T | patterns/Exits, patterns/ShadowField, patterns/BadElseScope | uses in then and else; use in the wrong branch is an error | |
| 6.3.2.2 | `if (e) S else T` introduces a variable when one branch can complete normally and the other cannot | patterns/Exits | else `throw`/`return` with normal then; reverse is an error | |
| 6.3.2.3 | A variable introduced by a while condition when true is matched at its body | patterns/Loops, patterns/SideEffects | uses inside the body of `while (o instanceof String s)` | |
| 6.3.2.3 | `while (e) S` introduces a variable when `e` is false and S has no reachable `break` targeting it | patterns/Loops, patterns/SideEffects | use after a loop with and without `break` or `continue` | labeled break from an inner loop targeting a while |
| 6.3.2.4 | `do S while (e)` introduces a variable when `e` is false and S has no reachable `break` targeting it | patterns/Loops | use after do; use in the body and after a reachable break are errors | |
| 6.3.2.5 | In a basic `for`, a variable introduced by the condition when true is matched at the incrementation and the body | patterns/Loops | uses in the condition, body and incrementation part | |
| 6.3.2.5 | A basic `for` introduces a variable when the condition is false and S has no reachable `break` targeting it | patterns/Loops, patterns/Definite | use after a false-condition for; use after break is an error | |
| 6.3.2.5 | An enhanced `for` follows the basic `for` rules by translation | patterns/Loops | patterns inside enhanced-for bodies, `continue` and labels | no labeled break from an inner loop targeting an outer while or do |
| 6.3.2.6 | A variable introduced by a switch label is matched in its rule or group | | switch rule blocks and colon groups use pattern variables from their own conditions | a variable introduced by a switch label needs a pattern case or guard, out of scope |
| 6.3.2.6 | A variable introduced by a statement S in a switch group is matched at following statements in that group | patterns/SwitchFlow | if with `break`/`return`/`throw` then use in the same group; use in the next group is an error | |
| 6.3.2.7 | `L: S` introduces a variable iff S introduces it and has no reachable break targeting L | patterns/Exits | labeled if or block with break; labeled loops with break and continue; use after a labeled break is an error | |
| 6.4 | A local, parameter, exception parameter, local class or interface can only be referred to by a simple name | patterns/ShadowField, patterns/ReuseNames, patterns/LambdasAndClasses | shadowing and reuse snippets | local interfaces with duplicate names |
| 6.4 | A formal parameter name cannot be declared again in the method, constructor or lambda body unless in a nested class or interface | patterns/BadShadowParam, patterns/LambdasAndClasses | pattern, local, lambda parameter and nested class combinations | |
| 6.4 | A local variable name cannot be declared again in its scope unless in a nested class or interface | patterns/ReuseNames, patterns/Definite, patterns/ShadowField | local, pattern, loop, catch, try-resource and switch-block declarations; reuse after the scope ends | local class names in the scope of another local class |
| 6.4 | Lambda parameters use the local strategy and cannot shadow enclosing locals, parameters or pattern variables | patterns/LambdasAndClasses | lambda parameter with the same name as a pattern, local or parameter is an error | lambda parameter shadowing a field |
| 6.4 | Nested class, interface and anonymous class declarations may reuse names from the enclosing scope | patterns/LambdasAndClasses | local class fields and parameters, anonymous class fields with the same name as a pattern variable | local interface nested in a pattern variable's scope |
| 6.4.1 | A pattern variable shadows a field of the same name throughout its scope | patterns/ShadowField | field same name in then and field used in else; `this.s` and static field access | |
| 6.4.1 | A local variable shadows a type or package name according to the type rules | | | no test of a pattern variable or local class shadowing a type name |
| 6.4.2 | Obscuring of a type or package by a variable | | | no test |
| 14.30.1 | A pattern is a type pattern or a record pattern; type patterns are a local variable declaration | all programs | type pattern declarations | record patterns and match-all patterns, out of scope |
| 14.30.1 | A type pattern declares one pattern variable, named or unnamed `_` | patterns/Unnamed | `_` in if, `&&`, `||`, `?:`, loops and switch; use of `_` and `_ =` are errors | unnamed variables in record components, out of scope |
| 14.30.1 | A top-level type pattern has a reference type and not `var` | patterns/Generics, patterns/ArraysAndBoxes, patterns/Interfaces | primitive targets and left sides give preview errors; `var` is restricted; reference arrays, wildcards and raw types work | |
| 14.30.1 | The declarator list is a single declarator with no initializer and no brackets | | `s[]`, `s = null`, `s, t`, `String... s` syntax snippets | no single Bad program for declaration syntax |
| 14.30.1 | The pattern variable has the reference type named by the declaration | patterns/Generics, patterns/ArraysAndBoxes | `var` and primitive target errors; generic, array and interface types | nested `var` in record patterns, out of scope |
| 14.30.1 | Record pattern type, component list, duplicate names, nested `var` and match-all rules | | | record patterns, out of scope |
| 14.30.2 | Null never matches a top-level type pattern, so the pattern variable is not initialized | patterns/NullChecks, patterns/Conditions | null left side, typed null left side and null values in if, `&&`, `?:` and loops | null-matching nested patterns in record patterns, out of scope |
| 14.30.2 | A non-null value matches a type pattern of type T when a testing conversion to T succeeds, and the variable becomes the value | patterns/ArraysAndBoxes, patterns/Generics, patterns/Shapes, patterns/Expr | wrong-type false branches, boxes, arrays, interfaces, generics and type variables | no runtime test of a failed generic test hidden by erasure |
| 14.30.2 | Abrupt completion of pattern matching and record accessor failures throw `MatchException` | | | record patterns, out of scope |
| 14.30.2 | Every value matches a match-all pattern | | | match-all patterns in record patterns, out of scope |
| 5.7 | A testing context permits identity, widening and checked narrowing reference conversions, but not unchecked narrowing | patterns/Generics, patterns/BadLeftType | `List<String>` from `Object` is `instanceof.reifiable.not.safe`; `ArrayList<String>` from `List<String>` is ok; incompatible types are `prob.found.req`; `instanceof T` from `Object` fails | |
| 14.30.3 | A type pattern is applicable when there is a testing conversion to its type | patterns/Generics, patterns/BadLeftType | `prob.found.req` and `instanceof.reifiable.not.safe` snippets for types and bounds | record pattern applicability, out of scope |
| 15.20.2 | `instanceof ReferenceType` is type comparison; `instanceof Pattern` is pattern matching | patterns/NullChecks, patterns/ArraysAndBoxes | both forms in snippets; syntax errors for misplaced pattern declarations | |
| 15.20.2 | The type comparison left side must be a reference type or the null type | patterns/NullChecks | primitive and void left sides; `null instanceof String` is ok | |
| 15.20.2 | Type comparison requires checked cast compatibility and is false for null | patterns/ArraysAndBoxes, patterns/NullChecks | `prob.found.req` for final classes, unrelated arrays and interfaces; null comparisons | |
| 15.20.2 | The pattern match left side must be a reference type or the null type | patterns/NullChecks | primitive and void left sides; null left side | |
| 15.20.2 | The pattern must be applicable at the left type | patterns/Generics, patterns/BadTypeVariable | type variable targets, parameterized targets and wildcard snippets | record pattern applicability, out of scope |
| 15.20.2 | Pattern matching is false for null; on a true result the pattern variables are initialized | all positive programs, patterns/NullChecks, patterns/SideEffects | null checks and uses of the variable only in matched branches | |
| 15.20.2 | The left operand is evaluated once for `instanceof` | patterns/SideEffects | `next() instanceof String s` in if, `&&`, `||`, `?:`, while, for and call arguments | no side effect in the unchosen branch of `?:` |
| 15.20.2 | Testing a parameterized type from a compatible left type is allowed; an unchecked narrowing from `Object` is not | patterns/Generics | `ArrayList<String>` from `List<String>` ok; `List<String>` from `Object` and same-erasure type mismatch errors | |
| 15.25 | The first operand of `?:` must be boolean or `Boolean`; void invocations are not allowed in branches | patterns/Conditions, patterns/Nested, patterns/Definite | boolean conditions from comparisons and patterns; `?:` with wrong branch scope is an error | void invocation as a branch and non-boolean condition |
| 15.25 | Conditionals are boolean, numeric or reference conditionals by their branches | patterns/Conditions, patterns/Definite | numeric and reference conditionals with pattern variables; mixed int/String errors | result type of a conditional with both branches `Boolean` |
| 15.25 | Only the chosen branch is evaluated | patterns/SideEffects | `next()` is called once in a pattern ternary | side effect in the unchosen branch |
| 15.25.1 | A boolean conditional has type `Boolean` if both branches are `Boolean`, otherwise `boolean` | patterns/Conditions, patterns/Nested | boolean-valued pattern conditionals | no test of the `Boolean` result type |
| 15.25.2 | Numeric conditionals use same type, boxing, constant narrowing or numeric promotion | patterns/Definite | `int` pattern ternary and mixed-type errors | binary numeric promotion across `long`, `float` and `double` with a pattern variable |
| 15.25.3 | Reference conditionals are poly in assignment and invocation contexts and standalone otherwise; type uses same type, null or lub | patterns/Conditions, patterns/Nested | reference assignment and `var` initializers; wrong branch scope errors | poly conditional with lambda or method reference branches; common supertype lub |
| 16 | Locals and blank finals must be definitely assigned before access; pattern variables are not subject to definite assignment | patterns/Definite, patterns/Initializers, patterns/AssignAndFinal | `var.might.not.have.been.initialized` snippets with pattern conditions; blank final locals and fields | |
| 16.1.1 | Boolean constant expressions have definite assignment after them independent of value | | `o instanceof String s && true` and constant loops | constant false branches and constant variable conditions |
| 16.1.2 | Definite assignment through `a && b` when true and false | patterns/Definite | assignment in the right operand of `&&`; read after a false path is unassigned | |
| 16.1.3 | Definite assignment through `a || b` when true and false | | `!(...) || ...` snippets with pattern conditions | no snippet assigns a local in the right operand of `||` |
| 16.1.4 | Definite assignment through `!a` swaps true and false | patterns/Conditions, patterns/Definite | double-negated pattern conditions | no assignment through `!` |
| 16.1.5 | Definite assignment through boolean and non-boolean conditionals | patterns/Definite | `x = ...` in a ternary branch and reads after incomplete assignment | boolean-valued conditional assigning a local in both branches |
| 16.1.6 | Definite assignment through switch expression yields and rules | | switch expression snippets with pattern conditions | no test assigns a local in every yield of a switch expression |
| 16.1.7 | Other boolean expressions have the same assignment state when true and false | | `== true`, `&` and `^` snippets show no pattern scope | no definite assignment test through equality or bitwise boolean expressions |
| 16.1.8 | Simple and compound assignment make the target assigned; operands are processed left to right | patterns/Definite, patterns/AssignAndFinal | assignments in conditions and ternaries; compound assignments on pattern variables | |
| 16.1.9 | `++` and `--` assign their operand | patterns/AssignAndFinal | `n++`, `n--`, `++s` and `--s` snippets on pattern variables | no program increments a pattern variable while another local's assignment is checked |
| 16.1.10 | Other expressions pass assignment state from their rightmost subexpression; lambda bodies see state from before the lambda | patterns/SideEffects, patterns/Definite, patterns/LambdasAndClasses | uninitialized locals captured by lambdas; array index and argument snippets | qualified instance creation and array initializer order |
| 16.2.1 | An empty statement keeps assignment state | | | no test |
| 16.2.2 | Blocks and method or initializer boundaries have definite assignment rules for locals and blank finals | patterns/Definite, patterns/Initializers | property and static initializers with pattern variables | |
| 16.2.3 | A local class declaration keeps the assignment state from before it | patterns/LambdasAndClasses | local class snippets using pattern variables | no test of a local assigned after a local class declaration |
| 16.2.4 | Local variable declarations and their initializers update assignment state | patterns/Definite, patterns/Initializers | blank final locals and final locals initialized from patterns | multiple declarators with assignments |
| 16.2.5 | A labeled statement keeps assignment state across normal completion and breaks out of it | patterns/Exits | labeled block and labeled if snippets | no test of a local assigned before a labeled break and read after the label |
| 16.2.6 | An expression statement keeps the state after its expression | | expression snippets with pattern assignments | no dedicated test |
| 16.2.7 | `if` and `if-else` definite assignment rules | patterns/Definite | uninitialized local after one-branch pattern if; assigned in both branches | |
| 16.2.8 | `assert` statements have definite assignment rules | | | assertions are excluded from these tests by design |
| 16.2.9 | Switch statements combine assignment state of rules, groups, breaks and the selector | | `var.might.not.have.been.initialized` snippets for a local assigned after a pattern guard in a switch | switch rules with pattern conditions and assignment in a yield |
| 16.2.10 | `while` definite assignment rules, including breaks | | local assigned in a while body is not definitely assigned after the loop | assignment in a while condition |
| 16.2.11 | `do` definite assignment rules, including breaks | | local assigned in a do body is definitely assigned after the loop | |
| 16.2.12 | Basic `for` initialization, condition and incrementation assignment rules | patterns/Definite, patterns/Loops | pattern condition with loop variable and local assignment after a `for` | `for` with labeled break or continue and assignment |
| 16.2.13 | `break`, `yield`, `continue`, `return` and `throw` do not complete normally | patterns/Exits, patterns/SwitchFlow | unreachable snippets after both branches return, throw or yield | |
| 16.2.14 | `synchronized` statement definite assignment | | | no test |
| 16.2.15 | `try`, `catch` and `finally` definite assignment | | try-with-resources duplicate-name snippets | no test of local assignment through try, catch and finally with pattern conditions |
| 16.3 | Parameters and exception parameters are definitely assigned in their bodies | all programs with parameters | parameter and catch-parameter snippets | no dedicated test of exception parameter assignment |
| 16.4 | Array initializers process elements left to right for definite assignment | | array index snippets | no test assigns a local inside an array initializer |
| 16.5 | Enum constant definite assignment | | | enums are not used in these tests |
| 16.6 | Anonymous classes see assignment state from after their creation expression | patterns/LambdasAndClasses | anonymous class capture and non-effectively-final snippets | no test of a blank final assigned before an anonymous class body |
| 16.7 | Member classes and interfaces definite assignment | | | no test |
| 16.8 | Static initializers and static final fields definite assignment | patterns/Initializers | static field initializers and pattern conditions in static blocks | |
| 16.9 | Constructors and instance initializers definite assignment for fields and locals | patterns/Initializers | constructors assigning blank finals through pattern conditions; instance initializers | |

The library's part, only the classes and methods used by these programs, is not repeated here. `tests/new-patterns.txt` has 900 lines: 360 `ok` and 540 first errors.
