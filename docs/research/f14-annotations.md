# F14. Annotation interfaces and receiver parameters

Measured on 2026-12-30 with Temurin 25.0.5.1+2.0.LTS (`javac -XDrawDiagnostics`, `-proc:none -Xlint:none`). Tests are the 14 programs in `tests/annotations`; snippets are the 300 lines of `tests/new-annotations.txt` (230 wrong, 70 accepted). No JDK source was read; the library metadata was checked through reflection and compiler experiments.

## What the compiler does

- Library: `java.lang.annotation` has real `Annotation`, `ElementType`, `RetentionPolicy` (both real enums), `Target`, `Retention`, `Documented`, `Inherited`, `Repeatable` and `Native`; `java.lang` has `Override`, `Deprecated`, `SuppressWarnings`, `SafeVarargs` and `FunctionalInterface`. The stored library grew by 522 bytes over the base (the two enums' synthetic `values`/`valueOf` members are not stored).
- `@interface`: an interface with `Sort IS_ANNOT`, direct superinterface `java.lang.annotation.Annotation`, no type parameters; local annotation declarations are rejected. Elements share the ordinary interface-method checks, report `invalid.annotation.member.type` for a return type that is not a primitive, `String`, `Class`, enum, annotation interface or a one-dimensional array of those, and reject `@FunctionalInterface`, `@SafeVarargs`, `@Override` and target violations in the usual places.
- Annotation classes carry target, retention, documented/inherited, ready and container bits in `Class.anno`; the library's 11 annotation classes take their metadata from the 33-byte `META` table in `lib/files` order. User annotation metadata is read from its `@Target`/`@Repeatable` annotations. `ElementType`/`RetentionPolicy` ordinals come from the constants' field positions, never from their names.
- Annotation use checks resolve the annotation type, check element names, duplicate members, missing required elements, arrays, nested annotations, constant expressions, class literals, enum constants and applicability to the declaration or closest type. Type annotations inside type arguments, arrays and casts are parsed, resolved and accepted; receiver parameters are parsed as type-only annotations, excluded from parameters/locals, and checked for the basic receiver type and static-method rule.
- Repeated annotations are accepted when a `@Repeatable` container exists. Receiver parameters do not exist at run time (`tests/annotations/Receivers` runs).

## Size and skipped checks

**Later:** the savings elsewhere made room, so all the checks in this table were added on 2026-12-30, for about 5 KB. All 409 lines of `tests/new-annotations.txt` give `javac`'s first error. What follows is the state after the first version.

The compiler wasm is **647,698 bytes** (base 641,714; **+5,984**, limit +6,000). An earlier full implementation was 653,776 bytes (+12,062). To meet the limit, checks whose key cost more than about 150 bytes were left out; the lines remain in `tests/new-annotations.txt`. They are:

| Rule | Snippet lines | Key |
|---|---|---|
| `@Repeatable` container well-formedness (`value()` return, other elements defaulted, retention, targets, Documented/Inherited) | 161-194, 205 | `invalid.repeatable.annotation.{value.return,no.value,elem.nondefault,retention,incompatible.target,not.documented,not.inherited}` |
| repeated base plus explicit container / repeated not applicable | 195, 197, 198, 200-204 | `invalid.repeatable.annotation.{repeated.and.container.present,not.applicable}` |
| duplicate annotation member value | 94-99 | `duplicate.annotation.member.value` |
| repeated `@Target` constant | 155-160 | `repeated.annotation.target` |
| annotation expression not allowable as a value | 110-114, 146 | `expression.not.allowable.as.annotation.value` |
| annotation element clashes with `Object`/`Annotation` methods | 42-46 | `intf.annotation.member.clash` |
| annotation element `throws` | 17-21 | `throws.not.allowed.in.intf.annotation` |
| annotation type uses in nested type positions, receiver target and type inadmissibility | 73-76, 78-82 | `annotation.type.not.applicable.to.type`, `type.annotation.inadmissible` |
| non-constant enum value | 145, 147-149 | `enum.annotation.must.be.enum.constant` |
| constructor receiver type/name and top-level constructor receiver | 216, 218-224 | `incorrect.constructor.receiver.name`, `receiver.parameter.not.applicable.constructor.toplevel.class`, `not.encl.class` |

`annotations` has **14/14** tests passing; `new-records.txt` **0 different**; `new-small.txt` **0 different** (2 not supported, as on the base); `docs/api.md` regenerated and `tools/api check` reports **0 different** (232 classes, 2430 members). `new-enums.txt` has 8 pre-existing switch/sealed differences and `snippets.txt` 3 pre-existing sealed/switch differences unrelated to annotations; `tests/enums` still has the base branch's missing `Enum.valueOf` failures.

## Known gaps besides the skipped keys

- Package/module annotation targets and runtime reflection of annotations are not implemented.
- `ElementType`/`RetentionPolicy` are stored without synthetic `values()`/`valueOf()` members (the base had no library enums).
- `@Deprecated`/`@SuppressWarnings` produce no lint warnings.
- Receiver annotations are checked only at the receiver type-use position; annotation targets on nested type arguments/array dimensions are accepted without the full type-annotation admissibility pass.
- Duplicate-annotation ordering vs target applicability is source order, not javac's separate annotation pass.
