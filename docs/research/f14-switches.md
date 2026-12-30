# F14. Sealed types and switches with patterns

Measured on 2026-12-30 with Temurin 25.0.5.1+2 (`javac -XDrawDiagnostics`, `javac -g` and `java`). Commands: `experiments/sealed/casts.py`, `experiments/sealed/families.py`, `java experiments/sealed/SwitchProbe.java`; tests: `tests/sealed`, `tests/switches`, `tests/new-sealed.txt`, `tests/new-switches.txt`. No JDK source was read.

## Surprises first

- A concrete (not abstract) `sealed class S permits A, B` is **not** exhausted by cases `A` and `B`: JLS 14.11.1.1 applies the sealed cover rule only to an abstract sealed class or a sealed interface, and javac follows it (`not.exhaustive`; `tests/switches/SealedFamilyExhaustive`, `BadNotExhaustive`). `case S s` is needed.
- `default` never catches null: `switch (o) { case String s -> ...; default -> ...; }` throws NPE for null, with message `null` and a `java.util.Objects.requireNonNull(Objects.java:220)` frame (`tests/switches/NullUncaught`). Only `case null` or `case null, default` catches it.
- `switch (null) { case null -> 1; }` is **not** exhaustive; `case null, default` is (`snippets new-switches`).
- A sealed interface is not a functional interface: lambda, method reference and `@FunctionalInterface` all fail (`prob.found.req` / `bad.functional.intf.anno.1`), even though a non-sealed subinterface can be functional (`tests/sealed/BadSealedLambda`, `new-sealed.txt`).
- javac rejects assignments in guards to fields too (`this.k = 1`, `k++`) with `cannot.assign.not.declared.guard`, stricter than JLS 14.11.1 (which only names locals, parameters and exception parameters); array element assignment `(a[0] = 1)` is allowed (`tests/switches/Guards`, `new-switches.txt`).
- `permits T` in a generic class gives `illegal.forward.ref` at `T`, not a "not a class" error; a type name in another package gives `class.in.unnamed.module.cant.extend.sealed.in.diff.package` at the dotted name (`new-sealed.txt`).
- `case null` after an unconditional pattern is allowed (null does not match a type pattern); `case null, default` after it is not (`unconditional.pattern.and.default`).
- `case _ when cond` is accepted at top level; `case _ ->` without a guard is rejected (`use.of.underscore.not.allowed.non.variable`).
- `yield` in a switch statement is `no.switch.expression`; `break` in a switch expression is `break.outside.switch.expression`; a switch statement over an enum with only patterns is still legacy and need not be exhaustive.

## 1. Sealed types

Rules and keys (all in `tests/new-sealed.txt`; positions are the token named):
- `sealed.class.must.have.subclasses` — sealed class/interface with no permits and no canonical subclass in the same file; at `class`/`interface` keyword (`sealed class X {}`, nested/generic, abstract).
- `invalid.permits.clause` — permits without sealed (at `permits` keyword); permitted type not a direct subclass/subinterface or does not extend/implement; duplicate (`is.duplicated` at second name); itself (`must.not.be.same.class` at name). An inaccessible private permitted type is `report.access` at the name. Unknown permitted type is `cant.resolve` (top level) or `cant.resolve.location` (nested/qualified).
- `non.sealed.sealed.or.final.expected` — direct class subclass of a sealed class/interface has no final/sealed/non-sealed; at `class` keyword.
- `non.sealed.or.sealed.expected` — plain subinterface of a sealed interface; at `interface` keyword.
- `non.sealed.with.no.sealed.supertype` — non-sealed without a sealed direct parent; at `class`/`interface`/`@interface` keyword (`non-sealed @interface` also parses and fails here).
- `illegal.combination.of.modifiers: final, sealed` (and `interface, final` for `final sealed interface`); at `class`/`interface` keyword after modifiers.
- `local.classes.cant.extend.sealed` — local class/record/interface or anonymous class extending/implementing a sealed type; at local `class`/`record`/`interface` keyword or `new S`. `sealed.or.non.sealed.local.classes.not.allowed` — sealed/non-sealed local class/interface; at `sealed`/`non-sealed`.
- `cant.inherit.from.sealed` — unpermitted subclass/subinterface/enum/record extending a sealed type; at the extending `class`/`interface`/`enum`/`record` keyword.
- `mod.not.allowed.here` — `sealed`/`non-sealed` on an `enum`, private top-level/static top-level, etc.
- `restricted.type.not.allowed` / `.here` — `sealed` and `permits` as type names/type parameters/type uses; at the identifier. As variables, fields, methods, labels and `when` they are accepted.
- `bad.functional.intf.anno.1` — at `@FunctionalInterface`; lambda/method reference to sealed interface: `prob.found.req` with `not.a.functional.intf` at lambda/`::`.
- `intf.expected.here` / `no.intf.expected.here` — `final class B implements S` where `S` is a class, or `extends S` where `S` is an interface; at `implements`/`extends` keyword.
- `class.method.or.field.expected` — `sealed record`, `non-sealed record`, `sealed @interface` syntax; at `sealed`/start of file.
- `class.in.unnamed.module.cant.extend.sealed.in.diff.package` — a named permitted type in another package of the unnamed module; at that name (e.g. `java.lang.String`). Same-package named permitted type is accepted; without permits a subclass in another file triggers both `sealed.class.must.have.subclasses` and `cant.inherit.from.sealed`.
- Records are implicitly final and enums implicitly final/sealed, so both can be permitted (enum with constant bodies is accepted; `new-sealed.txt`). Generic sealed families (`sealed interface S<T> permits B`, `B implements S<String>`, `B<X> implements S<X>`) work. Duplicate type named `Inner, A.Inner` is rejected.
- Order: `invalid.permits.clause` / `cant.inherit.from.sealed` / `report.access` can appear together; e.g. `final sealed class S` gives `illegal.combination.of.modifiers` then any `cant.inherit.from.final` in subclasses; `sealed interface S permits B {} final class B extends S {}` gives `no.intf.expected.here` before `invalid.permits.clause`.

## 2. Casts and instanceof with sealed/final types

`experiments/sealed/casts.py` generates 4 random families (classes, interfaces, records, enums, non-sealed chains) and both `(T) s` and `s instanceof T` for every ordered pair: 648 pairs, 120 ok and 528 rejected, **all 528 with `prob.found.req`** (message `inconvertible.types: S, T`), at the cast `(` or the left operand `s` of `instanceof`. `--compiler COMMAND` reruns any compiler and prints differences. Rule from experiments: a class unrelated to an interface is disjoint when the class is final, or sealed with all permitted subclasses disjoint, or freely extensible against a sealed interface all whose permitted subtypes are disjoint; two unrelated classes are always disjoint. `null instanceof T` is false and `(T) null` succeeds (`tests/sealed/SealedCasts`).

## 3. Runtime: null, MatchException, guards, accessors, traces

- Null: pattern switch (`Object`/sealed selector without null label) throws `java.lang.NullPointerException` with `getMessage() == null`, trace `java.util.Objects.requireNonNull(Objects.java:220)` then the switch method's line (`NullUncaught.expected`). Boxed `Integer`/`Character` constants unbox in the selector: `Cannot invoke "java.lang.Integer.intValue()" because "box" is null` (local/parameter name as compiled with `-g`). Enum switch calls `ordinal()`: `Cannot invoke "UncaughtEnumNull$Day.ordinal()" because "day" is null` (`UncaughtEnumNull.expected`). String switch calls `hashCode()`: message names a compiler temporary, e.g. `because "<local1>" is null` in a method and `because "s0$" is null` in a lambda (`SwitchProbe.java`). `case null` and `case null, default` handle null normally.
- No matching label: exhaustive switch throws `java.lang.MatchException` with no message and no cause (`getMessage() == null`), top frame at the switch line (`UncaughtMatchGeneric.expected`, generated generic sealed family).
- Accessor throws: matching wraps the exception in `MatchException` whose message is the cause's `toString()` (`java.lang.IllegalStateException: broken accessor`), `getCause()` is the original, top frame is the switch line, cause trace includes the accessor line and the switch line (`UncaughtAccessor.expected`; `instanceof` does the same).
- Guard throws: the original exception escapes unwrapped (`IllegalArgumentException: guard`); a guard returning `null` `Boolean` throws NPE `Cannot invoke "java.lang.Boolean.booleanValue()" because the return value of "SwitchProbe.noBoolean()" is null` at the guard line.
- Order in one label: selector once, pattern accessors/type tests, then guard, then body (`tests/switches/OrderOfTests`, `GuardSideEffects`). Each guard runs only after its pattern matched.
- Accessor calls and merging: cases sharing a record class with testable type/record component patterns are merged into one extraction per component in source order: `case P(A a, B b)` + `case P(A a, C c)` on `P(A,C)` calls `P.first` and `P.second` once each (`AccessorOrder`). A `_` or unconditional `Object` component pattern breaks that sharing: `case P(A a, B b)` + `case P(_, C c)` calls both accessors twice (`AccessorOrder`, `AccessorChanges`). With an accessor returning alternating `A`/`C`, merged cases use the one value (result `C`, one call; wildcard calls twice and matches the wildcard). Nested record tests are breadth-first per level: `P(N(A), B)` on `P(N(A), C)` calls `P.first, P.second` and not `N.inner`; on `P(N(A), B)` it then calls `N.inner` (`AccessorOrder`, `SwitchProbe`).

## 4. Dominance

`pattern.dominated` is at the dominated label's pattern type/constant (`case Integer i`, `case 42`, enum constant, `null` after default, record pattern). Preceding unguarded patterns dominate later patterns by erasure/unconditional rules, records component-wise; `when true` and constant-true variables count as unguarded; guarded cases do not dominate later ones. `unconditional.pattern.and.default` is at `default` (or `case null, default`); `duplicate.unconditional.pattern` at the second pattern; two unconditional patterns are errors even without default. `default` before constants is allowed; before pattern/null it is `pattern.dominated` at that label. `case null` after an unconditional pattern is allowed. Record patterns dominate by same record class and component dominance (`tests/switches/BadDominated*.java`; snippets). Order: `unconditional.pattern.and.default` is reported before `pattern.dominated` when both occur (e.g. `Integer` selector with `case Integer i`, `case 42`, `default`: errors at `default` first, then at `42`); guard type errors are reported before dominance for the same label.

## 5. Exhaustiveness

`experiments/sealed/families.py` generates random sealed families (interfaces, abstract/concrete sealed classes, generic records, nested records, pairs, enums, diamonds, intersections, type variables) and 400 seeded switches: 113 ok, 90 pattern.dominated, 51 not.exhaustive, 42 duplicate.unconditional.pattern, 35 not.exhaustive.statement, 29 guard.has.constant.expression.false, 21 prob.found.req, 19 unconditional.pattern.and.default. `not.exhaustive` is at `switch` keyword; `not.exhaustive.statement` at `switch` for enhanced statements.
- javac accepts sealed interface/abstract sealed class cases by permitted direct subclasses, generics by impossible type arguments (`G<Integer>` needs only `GB`/`GC`, not `GA implements G<String>`), wildcards (`G<? extends Number>` accepts `GB`+`GC`; `G<? super String>` needs `GA`), type variables (`<T extends S>` covered by `A,B`; `<T>` covered by `case Object o`), intersections if one bound is covered (`<T extends S1 & S2>`, `case A` where A implements both; `case S2 s`), diamond shared sealed subtypes and enums by constants (`E.A`, `E.B`) or type pattern (`E e`). Concrete sealed classes are the exception above. Record patterns nested 2 and 3 deep work; pair cross products need all combinations unless components are rewritten (`Pair(A,I)`+`Pair(B,I)`), and `Test<?>(Object,String)` is *not* exhaustive while `Test<String>(...)`, raw `Test(...)` and `Test(var,var)` are. Guards with constant true count as unguarded; `when Boolean.TRUE`/variables are guarded and do not contribute. Abstract sealed intermediate classes may be covered transitively (case `G` covers `AS` and `S` when `S permits AS`, `AS permits G`).

## 6. Old-style statements, definite assignment and reachability

A switch statement is enhanced and must be exhaustive when its selector is not one of char/byte/short/int/Character/Byte/Short/Integer/String/enum, or it has a pattern or null label; otherwise legacy statements need not be exhaustive (`tests/switches/EnumSwitch`, snippets `int x = 1; switch (x) { ... }`). After an exhaustive switch without default, locals assigned in every arrow rule or colon group are definitely assigned; missing assignment gives `var.might.not.have.been.initialized` at use (`FlowExhaustive`, snippets). A rule/group missing assignment or a switch expression branch missing assignment gives the same key. Guard blank finals must be assigned before the guard (`var.might.not.have.been.initialized`). If every rule/group returns or throws, the switch statement cannot complete normally: following statement is `unreachable.stmt`, and a method with no trailing `return` is accepted; if any rule breaks or completes normally, method without return is `missing.ret.stmt` and following code is reachable (`FlowExhaustive`, `YieldAndBreak`). `yield` only in switch expressions (`no.switch.expression`), `break` cannot exit a switch expression (`break.outside.switch.expression`), `continue` in a loop may cross a switch.

## 7. Scope of pattern variables

Case pattern variables are in scope in the guard, rule expression/block, or colon group; same names in different cases/groups are allowed, field shadowing is allowed with `this.field` (`ScopeAndShadow`). A pattern variable cannot shadow an enclosing local/parameter (`already.defined`), cannot be declared twice in a record pattern (`match.binding.exists` for direct duplicate; nested duplicates report `already.defined`), and has no scope after the switch or in another group (`cant.resolve.location`). In colon groups, a pattern declaring variables cannot be reached by fallthrough (`flows.through.to.pattern` at next pattern type) and cannot share a statement with multiple labels (`flows.through.from.pattern` at first pattern type; also reported for `case A a, B _`). A non-final pattern variable may be reassigned; a `final` one gives `cant.assign.val.to.var` at assignment.

## Error keys, positions, order and phases

| Key | When | Position token | Order example |
|---|---|---|---|
| `sealed.class.must.have.subclasses` | sealed type no permits/subclass | `class`/`interface` keyword | before later flow errors (stops flow) |
| `invalid.permits.clause` | bad permits clause | `permits` keyword or wrong name | after `intf.expected.here` in `class B implements S` |
| `non.sealed.sealed.or.final.expected` | missing modifier on permitted type | `class` keyword | with permits error? reported at permitted declaration |
| `non.sealed.with.no.sealed.supertype` | non-sealed without sealed parent | `class`/`interface` | suppresses flow errors in file |
| `pattern.dominated` | dominated label | pattern type/constant/label element | after `unconditional.pattern.and.default`; after guard type errors; suppresses flow errors |
| `unconditional.pattern.and.default` | unconditional pattern + default/null-default | `default` keyword | before `pattern.dominated` (default at later line printed first) |
| `duplicate.unconditional.pattern` | two unconditional patterns | second pattern type | before following errors; suppresses flow |
| `duplicate.case.label` | duplicate constants/null | second constant/label element | all duplicates in source order |
| `duplicate.default.label` | second default | second `default` keyword | with null duplicate in source order |
| `not.exhaustive` / `.statement` | switch expression/statement not exhaustive | `switch` keyword | before flow errors (e.g. before `var.might...` even if later/earlier line) |
| `guard.has.constant.expression.false` | guard constant false | first token of constant (`false`, `!`, `>`) | before guard dominance on same label |
| `guard.not.allowed` | guard on null/null-default | `when` keyword | suppresses later? reported in attr |
| `cannot.assign.not.declared.guard` | assignment in guard | assigned name | after `cant.ref.non.effectively.final.var` when both |
| `flows.through.to.pattern` | fallthrough into pattern with variables | next pattern type | with use of variable: `cant.resolve.location` first, then from/to |
| `flows.through.from.pattern` | multi-label/multi-pattern with variable | first pattern type/variable | all flow errors in source order |
| `incorrect.number.of.nested.patterns` | record arity wrong | record pattern type | before unresolved variable errors caused by it |
| `deconstruction.pattern.only.records` | parentheses on non-record | type name | single error |
| `use.of.underscore.not.allowed.non.variable` | top-level `case _` unguarded | `_` | single error |
| `restricted.type.not.allowed[.here]` | sealed/permits/var as type | identifier | enter-phase, suppresses all later flow/type errors |
| `switch.expression.completes.normally` | colon expr last group completes | end of switch/`}` | single error |
| `rule.completes.normally` | arrow block completes | closing `}` of block | single error |
| `break.outside.switch.expression` | break in switch expression | `break` | single error |
| `no.switch.expression` | yield outside switch echo | `yield` | single error |
| `unreachable.stmt` / `missing.ret.stmt` | flow after exhaustive switch | statement/`}` of method | flow-phase, reported with other flow errors |

**Phases observed:** syntax errors (e.g. `sealed record`, missing `;`, guard `when ->`) stop all semantic analysis: no other error of the file appears. Enter/declaration errors (`restricted.type.not.allowed`, invalid permits, non-sealed without parent, `final sealed`, missing modifiers) stop attribution and all flow checks in the whole file: e.g. `sealed class P05 permits Q05 {} class R05 { int f() {} }` reports only `invalid.permits.clause`, and a file with a type error (`int y = "s"`) reports no `missing.ret.stmt` or unassigned-variable error from other methods. Dominance and guard-type errors are attribution errors and suppress flow errors too. `not.exhaustive` is found during flow analysis and **does not** suppress other flow errors (`not.exhaustive` and `var.might.not.have.been.initialized` both appear); within a file flow errors can be printed in class/method processing order, not line order. Several errors in one switch are printed in check order: unconditional+default before dominance, guard-type before dominance; duplicates in source order. The error-key/position map is covered by `new-sealed.txt` and `new-switches.txt` (200 and 503 recorded lines). 40 lines (22 sealed, 18 switches) combine two independent mistakes to show which key comes first; in all, 79 lines have exactly two javac errors and 9 have more.
