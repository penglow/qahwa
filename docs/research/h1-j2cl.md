# J2CL's WebAssembly backend

Searched: 2026-12-23. Versions: J2CL at commit [`210b470f`](https://github.com/google/j2cl/tree/210b470f0f2f3277c19348ef030f9a55783eae68) (2026-12-23), latest release `v20261026`. Nothing was run: J2CL needs Bazel (see "Can it run here").

File names below are relative to `transpiler/java/com/google/j2cl/transpiler/` at that commit unless they start with `/`.

## Question

What does Google's Java-source-to-WasmGC compiler do well, what does it leave out, and what is different about Qahwa's goal?

## Short answer

J2CL is a source-to-WebAssembly-text translator with a small backend (14 files, about 5,300 lines) and a large outside helper: Google's `wasm-opt` does all the real optimization, over three separate runs. Its object layout and its list of tree-rewriting passes are a good checklist for Qahwa.

It is **not** a faithful Java. On WebAssembly it does not throw `NullPointerException`, `ClassCastException`, `ArithmeticException`, `ArrayIndexOutOfBoundsException` or `ArrayStoreException` from language operations. Those become uncatchable traps, and the production build tells the optimizer that traps never happen, so the checks may be deleted. Its own test helpers for these exceptions are empty on WebAssembly, so those tests pass without checking anything.

So J2CL is a rival for output speed with an optimizing engine, but not for correctness, compile time or size of the compiler.

## Evidence

### Front end and tree

- [read] The only Java front end today is `javac` itself, used as a library (`frontend/javac/`, 13 files, 5,931 lines). There is also a Kotlin front end. The older Eclipse (JDT) front end is gone from the tree.
- [read] It converts `javac`'s checked tree to J2CL's own mutable tree (`ast/`, 141 files, 27,023 lines). Types are immutable "descriptors", kept apart from the tree.
- [read] Every later step rewrites that same tree. There is no lower-level form, no control-flow graph and no SSA. The backend prints WebAssembly **text**, one expression at a time (`backend/wasm/ExpressionTranspiler.java`).

### The passes, in order

[read] `backend/Backend.java`, the `WASM` entry: 11 desugaring passes and then 70 normalization passes. Each group below is a problem that Qahwa also has. Passes that exist only for JavaScript interop are listed at the end.

**Desugaring**

| Pass | What it solves |
|---|---|
| `EvaluateCompileTimeConstants` | Folds constants where the language requires a constant (field initializers, `case`) |
| `RemoveReturnValuesFromVoidMethods` | Needed for Kotlin input |
| `MakeVariablesFinal` | Finds variables that are never reassigned |
| `ImplementRecordClasses` | Fields, accessors, canonical constructor, `equals`, `hashCode`, `toString` |
| `ConvertMethodReferencesToLambdas` | One mechanism instead of two |
| `NormalizePackagedVarargsArrayTypes` | Uses the erased array type for packed varargs |
| `ResolveImplicitInstanceQualifiers` | Makes every `this.` and `Outer.this.` explicit |
| `NormalizeForEachIterable`, `NormalizeForEachStatement` | Turns for-each into plain `for` |
| `NormalizeSuperMemberReferences` | `Outer.super.m()` and `Interface.super.m()` become direct calls |
| `RemoveWasmAnnotatedMethodBodies` | Methods marked `@Wasm("i32.div_s")` are instructions, not functions |

**Class structure**

| Pass | What it solves |
|---|---|
| `ImplementLambdaExpressionsViaImplementorClasses`, `AddFunctionalInterfaceAdaptors` | Each lambda becomes a class. All lambdas of one interface share an abstract parent, so they share an interface table |
| `CreateImplicitConstructors`, `InsertExplicitSuperCalls` | Default constructor, `super()` |
| `ResolveCaptures`, `MoveNestedClassesToTop` | Captured variables become fields; nested classes become top-level |
| `AddBridgeMethods` | Bridges for erasure and covariant returns |
| `AddEnumImplicitMethods`, `NormalizeEnumClasses` | `values`, `valueOf`, hidden name and ordinal parameters |
| `NormalizeTryWithResources`, `NormalizeCatchClauses` | Suppressed exceptions; many `catch` clauses become one with a chain of tests |
| `NormalizeArrayCreationsWasm` | Multi-dimensional arrays become a library call |
| `NormalizeInstanceCompileTimeConstants` | Constant instance fields become static |

**Expressions**

| Pass | What it solves |
|---|---|
| `NormalizeShifts` | The shift distance gets the width of the left operand |
| `NormalizeStaticMemberQualifiers` | `expr.staticField` still evaluates `expr` |
| `ExpandCompoundAssignments` | `a += b` with its hidden cast |
| `AddSwitchExpressionsExhaustivenessCheck`, `NormalizeSwitchConstructs`, `DesugarInstanceOfPatterns` | `switch` in all forms, `MatchException`, patterns |
| `ImplementNotNullOperator` | Explicit not-null assertions |
| `InsertErasureTypeSafetyCasts` | Casts that generics hide. Must run after every pass that adds a generic call |
| `PropagateCompileTimeConstants`, `StaticallyEvaluateStringConcatenation`, `StaticallyEvaluateStringComparison` | Constant folding |
| `InsertStringConversions`, `ImplementStringConcatenation` | `+` on strings becomes one library call per operator |
| `InsertNarrowingReferenceConversions`, `InsertUnboxingConversions`, `InsertBoxingConversions`, `InsertNarrowingPrimitiveConversions`, `InsertWideningPrimitiveConversions` | Every implicit conversion of JLS chapter 5 becomes explicit |
| `RewriteUnaryExpressions` | Operators that WebAssembly lacks |
| `ImplementDivisionOperations` | `MIN_VALUE / -1` |
| `ImplementFloatingPointRemainderOperation` | `%` on `float` and `double` is a library call |
| `RewriteShortcutOperators` | `&&` and `\|\|` become `if` |
| `RewriteReferenceEqualityOperations` | `==` on references |

**Initialization, arrays and lowering**

| Pass | What it solves |
|---|---|
| `NormalizeFieldInitialization`, `ImplementInstanceInitialization` | Field initializers and instance blocks move into an `$init` method |
| `NormalizeLabels` | Every `break` and `continue` gets an explicit target |
| `NormalizeInstantiationThroughFactoryMethods` | `new C(..)` becomes a call to a factory that allocates and then runs the constructor |
| `ImplementStaticInitializationViaConditionChecks` | `$clinit` and its flag |
| `ImplementClassMetadataViaGetters` | `getClass()` and `C.class` |
| `InsertCastOnArrayAccess` | All reference arrays hold `Object`, so each read is cast |
| `ImplementAssertStatements` | `assert` |
| `NormalizeMultiExpressions` (three times), `RewriteAssignmentExpressions`, `ExtractNonInvariantExpressions` | WebAssembly has no `dup`, so values that are needed twice go to locals. Must keep left-to-right order |
| `ImplementFinallyViaControlFlow` | Each exit from a `try` with `finally` stores a number and its value; the `finally` block appears once, followed by a dispatch on that number. No code is copied |
| `ImplementArraysAsClasses` | An array becomes an object that wraps a WebAssembly array |
| `InsertExceptionConversions` | Converts between a Java `Throwable` and a JavaScript `Error` at every throw and catch |
| `RemoveNoopStatements`, `NormalizeNullLiterals` | Clean-up; `null` gets the exact type its position needs |

**Interop only:** `OptimizeAnonymousInnerClassesToFunctionExpressions`, `AddJsFunctionCommonAdaptorSuperType`, `RemoveAbstractNativeConstructors`, `ImplementNativeJsTypeArrayOperationsWasm`, `NormalizeOverlayMembers`, `AddJsExportBridgesWasm`, `NormalizeJsEnumsWasm`, `ImplementJsFunctionInvocationsViaFunctionPointerCall`, `NormalizeJsFunctionInstanceOfs`, `NormalizeNativePropertyAccesses`, `InsertWasmJsBoundaryConversions`, `RemoveCustomIsInstanceMethods`, `RemoveNonreferencedNativeMethods`. Two more, `NormalizeSystemGetPropertyCalls` and `OptimizeBoxedTypeFields`, serve compile-time settings.

[read] Before and after the passes, checkers run over the tree: each node appears once, argument counts match, variables and labels are in scope, and the final tree satisfies the backend's rules (`passes/Verify*.java`).

### Type layout and calls

- [read] A class is a struct that extends its superclass's struct. `Object` holds a method table, an interface table and an identity hash. The method table is one struct per class, extending the parent's (`backend/wasm/WasmTypeLayout.java`, `WasmConstructsGenerator.java`).
- [read] A virtual call reads the table, then the slot, then does `call_ref`. The receiver parameter is always typed as `Object`, so an overriding method can keep the same function type.
- [read] A variable of interface type is typed `Object`. An interface call goes object → interface table → slot → `ref.cast` to the interface's table type → method slot → `call_ref` (`ExpressionTranspiler.renderPolymorphicMethodCall`).
- [read] Slot numbers in the interface table are shared by interfaces that no class implements together, following "packed encoding" from Vitek and others, OOPSLA 97. Interfaces with the most implementing classes are placed first (`backend/wasm/ItableAllocator.java`). This needs the whole program, so it happens when the program is bundled.
- [read] `instanceof` on an interface reads the same slot and does `ref.test`. A cast to an interface is **not checked at all**: when the source is already typed `Object`, the cast is dropped (`enterCastExpression`).
- [read] Custom descriptors are a switch. When on, the method table becomes the struct's descriptor, `ref.get_desc` replaces the field read, and each object loses one field. It is off by default in the public build (`WasmGenerationEnvironment.isCustomDescriptorsEnabled`).
- [read] The gain is memory, about 9 to 10% of Sheets' heap, not speed: [Community Group notes, 2025-05-20](https://github.com/WebAssembly/meetings/blob/main/main/2025/CG-05-20.md) and [2026-01-27](https://github.com/WebAssembly/meetings/blob/main/main/2026/CG-2026-01-27.md), where one participant calls the numbers "not really that exciting for the complexity".

### Class initialization

[read] `passes/ImplementStaticInitializationViaConditionChecks.java` and its base class:

- Each class has a flag and a `$clinit` function: return if the flag is set, set it, initialize the superclass and any superinterface with default methods, run the static code.
- `$clinit` is called at the start of each static method, and before a static field is read from outside the class.
- Calls from inside the class go to a second, private copy of the method without the check. Compile-time constants never trigger it. Private members used only inside the class never trigger it.
- The function's name contains `_<once>_`, so that `wasm-opt` recognizes it and can remove repeated calls (`--optimize-j2cl`).
- Known difference from Java: a `switch` on an enum does not initialize the enum class (`/docs/limitations.md`).

### Strings, boxes, `long`, arrays

- [read] `String` is a Java class of its own on WebAssembly (`/jre/java/super-wasm/java/lang/String.java`), with strings from the host behind it. Literals are created lazily through one getter per distinct literal, shared across the program (`BazelJ2wasmBundler.java`).
- [read] `long` is `i64`. All boxed types are real objects. `Integer.valueOf` caches -128 to 127.
- [read] Every array is a Java object (`WasmArray.OfInt` and so on) that wraps a WebAssembly array. So each access is a field read plus an array read. All reference arrays share one class, `OfObject`, **with no element type recorded**.
- [read] So `new Object[1] instanceof String[]` is true on WebAssembly. The test skips those lines for this reason (`/transpiler/javatests/com/google/j2cl/integration/java/instanceofs/Main.java`, from line 143, bug `b/184675805`). There is no `ArrayStoreException`.
- [read] The identity hash is a counter, stored on first use.

### Exceptions

- [read] It throws a JavaScript `Error` with the WebAssembly tag `JSTag`; the Java object hangs off that error as a property. Every throw and catch therefore crosses into JavaScript.
- [read] It still emits the **older** `try`/`catch` form. The change to `try_table` landed on 2026-12-01 ([`788ad2fe`](https://github.com/google/j2cl/commit/788ad2fee781bbd4645c797ab061b3cfba665468)) and was undone on 2026-12-07 ([`dd1fe4bf`](https://github.com/google/j2cl/commit/dd1fe4bf)). The commit gives no reason. In the one test file that changed most, the newer form was longer.

### Java behavior it does not implement on WebAssembly

| Java requires | What happens | Source |
|---|---|---|
| `NullPointerException` on a null dereference | Trap from `ref.as_non_null` or `struct.get` | `renderReceiver`; test `npecatch` is off: "Enable once the wasm traps vs exceptions is solved" (`b/183769034`) |
| `ClassCastException` on a class cast | Trap from `ref.cast` | `enterCastExpression`; test `castsenabled` is off, same bug |
| `ClassCastException` on an interface cast | Nothing at the cast; a later call may trap | `enterCastExpression` |
| `ArithmeticException` on integer `/ 0` and `% 0` | Trap from `i32.div_s` | `/jre/java/super-wasm/javaemul/internal/Primitives.java`, `safeDivision` handles only `MIN_VALUE / -1` |
| `ArrayIndexOutOfBoundsException` | Trap from `array.get` | Test `arrayoutofbounds` is off; `/docs/limitations.md`, "No Bound Checks on Array Access" |
| `ArrayStoreException` | Nothing | No element type exists |
| `StackOverflowError`, `OutOfMemoryError` | Nothing. The classes are not in its library | `/jre/java/java/lang/` |

- [read] The production build passes `--traps-never-happen` to `wasm-opt` (`/build_defs/internal_do_not_use/j2wasm_application.bzl`). The optimizer may then remove or move code that would have trapped. A wrong program can give a wrong answer silently, which is exactly what Qahwa's first rule forbids.
- [read] The settings `jre.checkedMode` and `jre.checks.*` control only checks written **in the library**, such as `ArrayList.get` (`/jre/java/javaemul/internal/InternalPreconditions.java`). There are five groups: bounds, API, numeric, type, critical. The development build turns all on. The production build keeps only "critical".
- [read] In 2021 the team told the WebAssembly group that real programs do catch their own `NullPointerException`, and promised numbers for explicit checks ([gc issue 208](https://github.com/WebAssembly/gc/issues/208)). The issue was closed in 2022 without them. Nobody has published that cost, so note C2 has to measure it.

### Modular compilation and optimization

- [read] Each library compiles alone into `types.wat`, `imports.wat`, `contents.wat` and a `summary.binpb` with what must be shared: string literals, type snippets, the type graph (`backend/wasm/WasmGeneratorStage.java`, `summary.proto`).
- [read] A bundler joins the text files, assigns interface slots, and writes one large recursion group (`BazelJ2wasmBundler.java`). The library's compiled text is reused for every program. This is close to idea E3, but in text form.
- [read] There is no unused-code removal in J2CL's own WebAssembly path. The whole library goes to `wasm-opt`.
- [read] The production pass list, in three separate `wasm-opt` runs:
  1. `--merge-j2cl-itables`, then `-O3 --optimize-j2cl` three times with `--gufa --unsubtyping` after the first
  2. two cycles of `--gufa --unsubtyping`, `-O3` twice; global effects before the last
  3. `--intrinsic-lowering`, `--mark-noreturn --dae2`, type analysis (`--type-ssa --gufa-optimizing --type-merging --type-refining-gufa --unsubtyping`), `-O3` three times, `--monomorphize`, `--cfp-reftest`, string lowering, `-Os`, `--type-finalizing`, `--reorder-types`
- [read] That is eleven full `-O3` or `-Os` rounds. The build file says the first round is isolated because of a time limit. The first pass merges interface tables into method tables, so the two-table design is not what ships.
- [read] The development build runs no optimization at all, only the lowering steps.

### Library and tests

- [read] 378 Java files under `/jre/java`. It has the collections, `java.util.function`, streams, `BigInteger`, `BigDecimal`, and a little of `java.io`. WebAssembly has its own `String`, `HashMap`, `ArrayList`, `Math` and number printing (Ryu).
- [read] Missing, and used by ordinary student programs: `String.format` and `Formatter`, `Scanner`, `BufferedReader`, `java.util.regex`, `Thread`, `StackOverflowError`, `Enum.valueOf(Class, String)`, sequenced collections, `java.time`, `UUID`.
- [read] `HashMap` on WebAssembly comes from Apache Harmony (header of `/jre/java/super-wasm/java/util/HashMap.java`; the body was not read), so its order need not match the JDK's. [guessed] It differs once buckets collide or grow.
- [read] Tests: 205 integration programs that also run on the JVM, 202 "readable" programs whose output text is stored and compared (185 with WebAssembly output), 128 library test classes, and tests ported from GWT.
- [read] 30 of the integration programs are switched off for WebAssembly; most are about JavaScript interop. In the library tests, 52 comments in 14 files skip a check because of missing `NullPointerException`.
- [read] **The rest of the picture is worse than it looks.** On WebAssembly, `assertThrowsClassCastException`, `assertThrowsNullPointerException`, `assertThrowsArithmeticException` and `assertThrowsArrayStoreException` have empty bodies (`/transpiler/javatests/com/google/j2cl/integration/testing/super-wasm/AssertsBase.java`). So the test `arithmeticexception` is on, passes, and tests nothing. The file says so openly.

### Can it run here

- [read] It needs Bazel 8.9.0 (`/.bazelversion`), usually through Bazelisk. The build downloads its own Java rules, Closure rules, Protobuf, Kotlin rules and a patched Binaryen at a fixed commit, which it compiles from C++.
- [read] The GitHub releases hold only source archives, and there are no J2CL artifacts from Google on Maven Central ([directory](https://repo1.maven.org/maven2/com/google/j2cl/) is empty).
- To compare, put a Bazelisk binary in `.tools/`, set `--output_user_root` inside the repository, and build `samples/wasm`. The output also needs a JavaScript wrapper that imports `JSTag`, JS string builtins and helper modules. [guessed] Several GB of downloads and a long first build.
- A cheap alternative: write the WebAssembly it would emit by hand from its stored test outputs, and measure the layout. Note B2 can do that.
- [guessed] Its production output should suffer less than most under `--liftoff-only`, because the inlining has already been done.

## Where the frontier is

- **Best known result:** Google Sheets' calculation engine, about twice as fast as the JavaScript version, after starting twice as slow. Speculative inlining and removing virtual calls gave about 40%. [read] [web.dev case study](https://web.dev/case-studies/google-sheets-wasmgc). That is with V8's optimizer on.
- **What nobody has done:** published the cost of full Java exceptions on WasmGC, or done J2CL's level of whole-program optimization in milliseconds.
- **Match** the layout ideas and the pass checklist. **Beat** it on correctness, compile time and size. **Skip** interop, modular text files and any dependence on `wasm-opt`.

## Who chose differently, and why

- TeaVM inserts real checks in "strict" mode, because its users run ordinary Java. J2CL's users are Google's own products, which are tested in checked mode first.
- Dart uses one global table indexed by class number plus method offset instead of per-class tables (note H2). It avoids the cast on interface calls.
- J2CL wraps arrays in objects. TeaVM moved to shared code for all object array types to save size.

## What it means for Qahwa

1. **Use the pass table as a checklist** for the design: each row is a rule with a test. Do not copy the structure. Eighty-one walks over a mutable tree is the opposite of what a fast compiler needs. Most rows can happen while lowering the checked tree once.
2. **Do conversions in one place.** Boxing, unboxing, widening, narrowing, string conversion and erasure casts are all one question: "this value goes to that type". J2CL has one shared visitor of 1,006 lines for it, and seven passes on top.
3. **Lower `finally` with a selector, not by copying the block.** It bounds the output size on hostile nesting.
4. **Split static methods into a checked and an unchecked entry** for class initialization. It is simple and removes most checks without analysis.
5. **Never let the tests go quiet.** An assertion that cannot run must fail or be counted as skipped.
6. **Record the element type in arrays from the start.** J2CL has had the gap since 2021 and it reaches into `instanceof`, casts, `getClass` and stores.
7. **The optimizer must never assume that traps do not happen.**
8. **Keep a tree checker** that runs between stages in test builds.
9. **Do not put exceptions through JavaScript.** A private tag that carries the Java object is simpler and needs no host help.
10. **The older exception form is still what Google ships.** Combined with Node 22 support, that is one argument for being able to emit either. Note C1 decides.

### What is different about our goal

| | J2CL | Qahwa |
|---|---|---|
| Program | Millions of lines, compiled rarely, run by millions | 50 to 200 lines, compiled once, run once |
| Engine | V8 with its optimizer | `--liftoff-only` |
| Java | Tested code that never fails | Students' code, which fails often and must fail the same way as in Java |
| Optimizer | Eleven rounds of `wasm-opt` | Our own, in a few milliseconds |
| Compiler | A Java program that includes `javac` | One small WebAssembly module |

## Still unknown

- The speed of J2CL's output under `--liftoff-only`. To find out: the Bazelisk setup above, on two or three programs. Worth doing before the milestone 7 report, not before the design.
- Why the switch to `try_table` was undone. To find out: watch the file's history; measure both forms in note C1.
- The size of a J2CL hello world. No published number was found.
