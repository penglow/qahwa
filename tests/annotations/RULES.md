# Rules for annotation interfaces, annotations and receiver parameters

By JLS 25 sections, for milestone 6 step 2. Tests are the programs in `tests/annotations` (`Bad*` must be rejected); snippets are lines of `tests/new-annotations.txt` (300 lines, 230 wrong). A gap is a rule with no test or snippet. The second-round implementation meets the size limit by omitting the rare checks listed in `docs/research/f14-annotations.md`; those snippet lines remain recorded.

### 9.6 Annotation interfaces

| Section | Rule | Tests / snippets | Gap |
|---|---|---|---|
| 9.6 | `@interface` declares an annotation interface; `@` and `interface` are two tokens; ordinary interface rules apply | `Basics`, `Implements`, accepted `@interface Ann {}` | whitespace between `@` and `interface` not tested |
| 9.6 | `sealed` / `non-sealed` not allowed | | `sealed @interface` is a syntax error in javac; not tested |
| 9.6 | Top level or member interface, not local, and not in the body of a local or anonymous class | `BadElementType`; snippets `annotation.decl.not.allowed.here` x5 (method, nested local, static method, nested class, if block) | anonymous-class body not tested |
| 9.6 | Never generic; no type variables | snippets `intf.annotation.cant.have.type.params` x5 | |
| 9.6 | Direct superinterface is always `java.lang.annotation.Annotation`; no `extends` clause | snippets `cant.extend.intf.annotation` x4, `intf.expected.here` x2; `Implements`, `Targets` | |
| 9.6 | A subinterface of an annotation interface is not itself an annotation interface | | gap: normal interface extending an annotation interface not tested |
| 9.6 | Inherited `Object` / `Annotation` methods do not define elements | snippets `intf.annotation.member.clash` x5; `Basics` uses defaults | |

### 9.6.1 Annotation interface elements

| Section | Rule | Tests / snippets | Gap |
|---|---|---|---|
| 9.6.1 | Body holds element declarations, constants, nested classes/interfaces, `;` | `Targets` (`F`), accepted nested enum/class/interface/annotation, constant snippets | empty `;` in annotation body not in snippet |
| 9.6.1 | Element modifiers: only `public abstract` (implicit); no `private`, `static`, `default`, `final`, `native`, `strictfp`, `synchronized` | snippets `mod.not.allowed.here` x10 | `protected` method modifier not tested |
| 9.6.1 | Element has no formal parameters | snippets `intf.annotation.members.cant.have.params` x5 | |
| 9.6.1 | Element has no type parameters | snippets `intf.annotation.members.cant.have.type.params` x5 | |
| 9.6.1 | Element has no `throws` clause | snippets `throws.not.allowed.in.intf.annotation` x5 | |
| 9.6.1 | Element has no body | snippets `intf.meth.cant.have.body` x5 | |
| 9.6.1 | Return type: primitive, `String`, `Class` or invocation of `Class`, enum class, annotation interface, or array of one of these | accepted element snippets x12; `invalid.annotation.member.type` x6 (`Object`, `Integer`, `void`, `int[][]`, `Object[]`, `Annotation`); `Values` | array of enum/annotation accepted in `Basics`/`Targets`/snippets; generic `Class<String>` accepted |
| 9.6.1 | Brackets after the empty parameter list allowed (`int value()[]`) | snippet accepted `@interface Ann { int value()[]; }`; `BadElementType` | |
| 9.6.1 | Signature override-equivalent to public/protected `Object`/`Annotation` method is an error | snippets `intf.annotation.member.clash` x5 (`hashCode`, `toString`, `annotationType`); `mod.not.allowed.here`/`prob.found.req` snippets and research experiments cover final `Object` methods (`getClass`, `wait`) and `clone`/`finalize` | `clone`/`finalize`/`getClass`/`wait` clash order not in `new-annotations.txt` |
| 9.6.1 | Element type containing the annotation type directly or indirectly is an error | snippets `cyclic.annotation.element` x5; `BadCycle`; `@interface Ann { Ann[] value() default {}; }` accepted | nested annotation indirect cycle not tested |
| 9.6.1 | Marker and single-element conventions (`value`) | `Basics`, `Implements`, accepted marker/single snippets | |

### 9.6.2 Defaults

| Section | Rule | Tests / snippets | Gap |
|---|---|---|---|
| 9.6.2 | `default ElementValue` is not a default method; annotation body cannot declare default methods | snippets `mod.not.allowed.here` (`default int value();`); `Basics`, `Values`, accepted defaults | |
| 9.6.2 | Default value must be commensurate with the element type; same value rules as annotations | `Values`; snippets `prob.found.req` x8 (defaults and uses), `annotation.value.not.allowable.type`, `annotation.value.must.be.annotation`, `annotation.not.valid.for.type` | |
| 9.6.2 | Defaults are not stored at run time; changing them applies dynamically | | gap: reflection not in scope; compilation of defaults covered by `Basics`/`Values` |

### 9.6.3 Repeatable annotation interfaces

| Section | Rule | Tests / snippets | Gap |
|---|---|---|---|
| 9.6.3 | Container `AC` declares `value()` returning `A[]` | snippets `invalid.repeatable.annotation.value.return` x5, `invalid.repeatable.annotation.no.value` x5; `RepeatableUse` | |
| 9.6.3 | Other methods of `AC` need defaults | snippets `invalid.repeatable.annotation.elem.nondefault` x5 | |
| 9.6.3 | Retention of `AC` >= retention of `A` | snippets `invalid.repeatable.annotation.retention` x4 | |
| 9.6.3 | Targets of `AC` must be allowed by `A`, with the three special TYPE/ANNOTATION_TYPE/TYPE_PARAMETER/TYPE_USE cases | snippets `invalid.repeatable.annotation.incompatible.target` x5; accepted `Target(FIELD)` pair | |
| 9.6.3 | `Documented` / `Inherited` on `A` requires them on `AC` | snippets `invalid.repeatable.annotation.not.documented` x5, `...not.inherited` x5 | |
| 9.6.3 | `@Repeatable` value must name a valid container; self and cycles rejected | snippets `invalid.repeatable.annotation.value.return`, `cyclic.annotation.element` (self); accepted repeatable snippets | |
| 9.6.3 | At most one container; container itself may be repeatable | `RepeatableUse` (one container); | nested repeatable container accepted/rejected forms not tested |
| 9.6.3 | Repeating `Foo` is allowed on the contexts where `FooContainer` can appear | snippets `invalid.repeatable.annotation.not.applicable` x5; accepted `RepeatableUse` | |

### 9.6.4 Predefined annotation interfaces

| Section | Rule | Tests / snippets | Gap |
|---|---|---|---|
| 9.6.4.1 | `@Target` has `value` of `ElementType[]`; ten declaration contexts plus 17 type contexts (`TYPE_USE`); absent = all declaration contexts and no type contexts | `Targets`, `TypeAnnotations`, accepted Target snippets; snippets `annotation.type.not.applicable` x10, `annotation.type.not.applicable.to.type` x6 | MODULE and PACKAGE contexts not checked (parser has no module; package annotations ignored) |
| 9.6.4.1 | Same `ElementType` constant twice in `@Target` is an error | snippets `repeated.annotation.target` x6 | |
| 9.6.4.2 | `@Retention` values `SOURCE`/`CLASS`/`RUNTIME`; absent means `CLASS`; local/lambda parameter annotations never stored | accepted `@Retention` snippets, `RepeatableUse`, `Basics`; wrong-type value via `prob.found.req` snippets | binary retention/reflection out of scope |
| 9.6.4.3 | `@Inherited` marks class annotations inherited | accepted `@Inherited` snippets; no runtime reflection | inheritance at run time not observable |
| 9.6.4.4 | `@Override` requires overriding a supertype method, being override-equivalent to a public `Object` method, or being a record accessor | accepted `@Override` snippets (`toString`, `hashCode`, `equals`, interface impl, record accessor); `@Override` on static/private/wrong method and class/field/annotation element in existing snippets and `new-annotations` target cases; `BadTarget` | |
| 9.6.4.5 | `@SuppressWarnings` has `String[] value`; suppresses compiler warnings only | accepted `@SuppressWarnings` snippets (`Basics`, `Targets`, x5); missing/wrong values in `annotation.missing.default.value`, `prob.found.req`, `annotation.value.must.be.name.value` | no warning checker, so suppression has no effect |
| 9.6.4.6 | `@Deprecated` has `since`/`forRemoval` defaults; warnings on use optional | `Basics`, `Targets`, accepted `@Deprecated` snippets; target and value errors in snippets | deprecation warnings not produced (lint off) |
| 9.6.4.7 | `@SafeVarargs` only on static/final/private varargs methods and constructors; fixed arity and non-qualifying instance methods error | `Targets`, accepted `@SafeVarargs` snippets x3; existing snippets for bad arity/instance; target errors in `annotation.type.not.applicable` | |
| 9.6.4.8 | `@Repeatable` value indicates containing annotation interface; well-formedness rules above | repeatable snippets and `RepeatableUse` | |
| 9.6.4.9 | `@FunctionalInterface` requires a functional interface | accepted `@FunctionalInterface` snippets x3; existing snippets for bad cases (all in `tests/snippets.txt`) | |

### 9.7 Annotations

| Section | Rule | Tests / snippets | Gap |
|---|---|---|---|
| 9.7.1 | Type name must name an accessible annotation interface | `annotation.type.not.applicable`? no: non-annotation type `prob.found.req`; unknown names `cant.resolve*` in existing snippets and `new-annotations`; `Implements`, target tests | private nested annotation access not tested here |
| 9.7.1 | Element-value pair identifier must be a simple name of an element of the interface | snippets `cant.resolve.location.args` x5 | |
| 9.7.1 | Array element accepts braces or a single value without braces | accepted snippets x4 (`@Ann(1)`, `{1,2}`, `{"x"}`, `@Inner`); `Values` | |
| 9.7.1 | Commensurate values: arrays recursively; primitives/String constant expressions; `Class` class literals; enum constants; annotation instances; not `null` | `Values`, accepted value snippets x18; wrong values in `prob.found.req` x8, `attribute.value.must.be.constant` x6, `expression.not.allowable...` x5, `annotation.not.valid.for.type` x5, `annotation.value.must.be.annotation` x5, `annotation.value.not.allowable.type` x6, `enum.annotation.must.be.enum.constant` x5 | constant expressions with casts/other types partly covered; `null` as annotation value; unchecked class literal forms |
| 9.7.1 | Normal annotation must give every element without default, once | snippets `annotation.missing.default.value` x6, `...value.1` x5, `duplicate.annotation.member.value` x6; `BadMissingValue`, `BadValueType` | |
| 9.7.1 | Meta-annotations and circularities in annotates relation permitted | accepted `@interface Ann { @A? }`? not tested; meta cycles in `Target`/`Documented` library build only | gap: explicit meta-annotation cycle snippets not included |
| 9.7.2 | Marker annotation `@A` is `@A()`; legal for annotation with all defaults | accepted marker snippets x4; `Basics`; missing-value cases | |
| 9.7.3 | Single-element `@A(v)` is `@A(value = v)` | accepted single-element snippets (`@Ann(1)`, `@Ann("x")`, `@Ann(@Inner)`) | |
| 9.7.4 | Declaration contexts and `@Target` applicability for module/package/type/annotation/method/constructor/type parameter/field/enum constant/parameter/local/record component/annotation element | `Targets`, `TypeAnnotations`, accepted context snippets x11; snippets `annotation.type.not.applicable` x10, `...to.type` x6 | MODULE/PACKAGE not checked; resource variable tested only in research, not snippet |
| 9.7.4 | Type contexts (`TYPE_USE`) on types, arrays, type arguments, casts, `new`, type parameters, receiver, class/interface declarations | `TypeAnnotations` (type argument, array, field/return/parameter, cast, `new`, type parameter); `Targets` (type param, receiver?); accepted snippets; invalid target errors above | annotated qualified nested inner class admissibility only partly checked |
| 9.7.4 | Annotation before declaration with both declaration and type targets; closest type rules (`void`, `var`, constructor, array element) | accepted Target-USE snippets; `annotation.type.not.applicable` for `void` type-use snippet; `var` not in snippet (gap) | |
| 9.7.4 | A type annotation in type context must be admissible: closest simple name must be a TypeName, not a PackageName; `T.U` requires inner class | snippets `type.annotation.inadmissible` x5 (field, return, parameter, record component, parameter) | `@Ann A.B` static nested class illegal case not tested |
| 9.7.4 | Annotation applicable neither to declaration nor type context is an error in declaration contexts | snippets `annotation.type.not.applicable` x10; `BadTarget` | |
| 9.7.5 | Multiple annotations of same interface forbidden unless repeatable and container applicable | snippets `duplicate.annotation.missing.container` x6; `BadRepeat` | |
| 9.7.5 | Multiple repeatable annotations allowed; single base + explicit container allowed; multiple base + container forbidden; multiple containers with single base forbidden | `RepeatableUse`; accepted repeatable snippets x6; snippets `invalid.repeatable.annotation.repeated.and.container.present` x5, `duplicate.annotation.missing.container` (containers) x? | |

### 8.4 Receiver parameters

| Section | Rule | Tests / snippets | Gap |
|---|---|---|---|
| 8.4 | Grammar `{Annotation} UnannType [Identifier .] this`, only in an instance method or non-static inner class constructor; not in a static method, top-level constructor or other context | `Receivers`, `BadReceiver`; accepted receiver snippets (lines ~289-300) x12; `incorrect.receiver.type` x5, `incorrect.constructor.receiver.type` x5, `incorrect.constructor.receiver.name` x4, `receiver.parameter.not.applicable.constructor.toplevel.class` x4, `varargs.and.receiver` x5, `this.as.identifier` x1, `not.encl.class` x1 | module/package context not tested |
| 8.4 | Instance method receiver type must be the class/interface declaring the method, with its own type arguments; name must be `this` (or accepted qualified `A.this` by javac) | `Receivers` (plain and `A.this`); `BadReceiver`; research variants wrong type/raw/wildcard/array | qualified method receiver wrong class not in tests |
| 8.4 | Inner class constructor receiver type must be immediately enclosing class (with its type arguments), name `Outer.this` | `Receivers` inner constructor; research valid generic inner; no `Bad*` for wrong inner ctor name/type | javac accepts plain `this` only to reject `incorrect.constructor.receiver.name`; not in `new-annotations` |
| 8.4 | Receiver is not a formal parameter or variable, has no run-time existence; cannot be referenced by name, no value passed | `Receivers` prints `r.plus(2)`, `new Inner(2)`; `Recv` experiments run; compile excludes receiver from method descriptors/emission | |
| 8.4 | Receiver appears only first in parameter list; duplicate/after parameter error (`this.as.identifier`) | new-annotations snippets `this.as.identifier` | duplicate receiver snippet not in file (research only) |
| 8.4 | Receiver annotations are type annotations only (`TYPE_USE`); `final` and `...` not allowed | `varargs.and.receiver` x5 in new-annotations; `TypeAnnotations` field/method type annotations; research `@Ann` receiver target and `final` experiments | invalid receiver annotation target/final not in new-annotations |
| 8.4.1 | Annotation modifiers on formal parameters and receiver follow 9.7.4/9.7.5; `final` once; parameter names unique | `BadReceiver`, snippets/ tests in `new-annotations` rule cases; existing suite covers parameter `final`/duplicates | |
