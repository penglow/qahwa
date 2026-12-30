# Milestone 6: enums, records, sealed types, patterns and the rest of the language

After this milestone Qahwa compiles the whole language of Java 25, except threads. The design is in [design.md](design.md). The research is in [A5](research/a5-javac-vs-spec.md) (where `javac` and the specification disagree, also about patterns), [A7](research/a7-parsing-java.md) (the grammar), [B2](research/b2-interface-calls-and-type-tests.md) (type tests), [B5](research/b5-class-initialization.md) (initialization), [G3](research/g3-spec-coverage.md) (the table of rules) and `tests/patterns/RULES.md` (variables of patterns). The state of each step is in [status.md](status.md).

**Where the code starts from** (tried on 2026-12-30):

- The parser reads all of the new syntax already, and the first syntax errors are `javac`'s. The checker stops with "not supported yet" at each of these: enums, records, annotation types, sealed classes, `X.class`, patterns and `null` in a `switch`, a `switch` on other types than numbers, `String` and `boolean`, record patterns, `assert`, `synchronized` (blocks and methods), `native`, a receiver parameter (`int f(A this)`).
- Already there: `instanceof` with a variable, `_`, `import module java.base`, classes without a header, `IO.println`, code before `super()`, text blocks, the usual annotations (`@Override`, `@FunctionalInterface` and others).
- 20 programs of `tests/student` and `tests/programs` wait for this milestone (`WAITING` in `tools/check`), and 65 of 10,108 snippets.
- The compiler has 601,181 bytes (587 KB). A first compilation takes 10.4 ms, later ones 2.3.

**In**

- **Enums:** constants with arguments and bodies, constructors, fields, methods, interfaces, abstract methods, `values`, `valueOf`, `ordinal`, `name`, `compareTo`; nested, local and in interfaces; static fields and the order of initialization; `switch` on an enum, old and new form.
- **Records:** canonical and compact constructors, other constructors, accessors, `equals`, `hashCode`, `toString`; generic, nested and local records, interfaces, static members, varargs.
- **Sealed classes and interfaces:** `sealed`, `non-sealed`, `permits`, permitted classes that are left out, casts and `instanceof` that cannot succeed.
- **Patterns:** in `switch` on any type, with `when`, `case null`, `case null, default`, qualified names of enum constants; record patterns, nested, with `var`, with `_` and with inferred type arguments, in `switch` and in `instanceof`; dominance and exhaustiveness.
- **Small parts:** `X.class`, annotation types and their use, `assert` (off, as with `java`), `synchronized` (one thread, so only the check for `null` and the exits matter), `native` (compiles; the call throws `UnsatisfiedLinkError`), receiver parameters, `super.clone()` with `Cloneable`, values whose type is a mix of several (`x ? a : b`).
- **Library that belongs to it:** `Enum`, `Record`, `MatchException`, `EnumMap`, `EnumSet`, `Collector.Characteristics` as a real enum, `IO.readln`, the members of `Class` that ordinary programs print (`getSimpleName`, `getName`, `isInstance`, `isEnum`, `isRecord`, `getEnumConstants`), the types in `java.lang.annotation` that declaring an annotation needs. Then `$1` to `$9` in the replacements of `replaceAll` and `replaceFirst`, and `\R`, because ordinary programs use them.

**Out:** threads, `wait` and `notify`; reflection beyond the list above, so annotations cannot be read at run time; primitive types in patterns (a preview in Java 25, and `javac` refuses them without a flag; so do we); `java.util.regex`, `BigInteger`, `BigDecimal`, `java.time`, files. Step 16 says what these would take, for the plan of milestone 7.

Each step ends with a command that proves it. Everything from the earlier milestones must keep passing. Steps 3 to 8 also teach the random programs their own feature, with runs of a minute or less.

| # | Step | Done when |
|---|---|---|
| 1 | Research and tests first. Answer the questions below in one note (F14). Then write `tests/enums`, `tests/records`, `tests/sealed` and `tests/switches`, and about 1,500 small programs, at least half of them wrong. Put a script that compares a single program with the JDK into `tools/compare` | recorded from the JDK; `RULES.md` in each folder has a test or a named gap for every rule of JLS 8.1.1.2, 8.1.6, 8.9, 8.10, 9.1.1.4, 9.6, 14.10, 14.11, 14.19, 14.30, 15.8.2, 15.20.2 and 15.28 |
| 2 | Small parts: `X.class`, `assert`, `synchronized`, `native`, receiver parameters, annotation types and the checks of their use, `clone()` | their tests and snippets agree; no "not supported yet" is left for them |
| 3 | Enums, without `switch` | `tests/enums` passes except the programs with `switch`; the messages of `valueOf` and failures inside initializers are the JDK's |
| 4 | `switch` on enums, both forms, exhaustive without `default` | `tests/enums` passes; `EnumDays` and `EnumStateMachine` pass |
| 5 | Records | `tests/records` passes; `tools/compare/methods Records` compares `equals`, `hashCode` and `toString` for all types of components with random values |
| 6 | Sealed types | `tests/sealed` passes; casts between sealed families agree with `javac` in all pairs of a generated set |
| 7 | `switch` with type patterns, `when`, `null`, dominance, exhaustiveness over sealed types and enums | `tests/switches` passes except record patterns; hostile input (thousands of cases, deep sealed families) ends within the limits (`tools/fuzz/hostile.py`) |
| 8 | Record patterns in `switch` and `instanceof`, with inference and exhaustiveness | the rest of `tests/switches` and `tests/patterns`; `SealedExpr` and `Exprvisitor` pass |
| 9 | Valid programs that are still refused: values with a mix of types, and the entries of "Known problems" where a valid program is refused | each has a test or stays in the list with its reason |
| 10 | Library: see "In" | `tools/api check` agrees; `tools/compare/methods` has `EnumMaps` with a million random operations; the comparison of regular expressions covers `$1` and `\R` |
| 11 | Random programs: `patterns.py`, new, writes sealed families, records and enums with a `switch` over them, about 40% wrong; `programs.py`, `objects.py`, `nested.py`, `calls.py` and the crash search know the new syntax | two runs of a minute each with new seeds show no new kind of difference |
| 12 | Whole programs: the 20 that wait, and 60 new ones of 50 to 300 lines that use the new features as textbooks and students do, a third of them wrong | `WAITING` in `tools/check` is empty; all agree with the JDK in output, status and first error |
| 13 | The table of rules (`experiments/testing/jls`): every row about an error (687) and about what is thrown (335) is cited by a test or left out with a reason | `jls.py report` shows no open row of these two kinds |
| 14 | Speed and size: enums, records and pattern switches against TeaVM and the JDK; the stages of a compilation; all benchmarks of milestone 5 again | numbers in [speed.md](speed.md); a first compilation takes no longer than today; each case where TeaVM is faster is fixed or explained; the compiler is within the budget below |
| 15 | Review by agents who did not write it: one for the checker, one for generated code and library | serious findings are fixed, each with a test |
| 16 | `docs/api.md`, design, README, status and sizes up to date. A measured estimate, from a trial of each, of what `java.util.regex`, `BigInteger`, `BigDecimal` and `java.time` would add | `tools/check` passes; a short report to Abdullah with that table and a recommendation |

**Order:** 1 first, 2 before 3 (`EnumMap` needs `X.class`), 3 before 4, 3 to 6 before 7, 5 and 7 before 8. Steps 5 and 6 do not depend on 3 and 4. Step 9 can run beside 7 and 8. Step 10 needs 3; `$1` and `\R` need nothing. 11 to 13 follow the features, but start their preparation early.

## Who does what

Abdullah's wish: **DeepSeek agents do most of the work; the lead agent thinks, guides and reviews.**

- **Model:** DeepSeek V4.1 Flash 1214, the normal one and *not* Fast, through OpenCode: provider `opencode`, model `opencode-go/deepseek-v4.1-flash`, option `variant: max`. At most three at once, each in its own worktree. If it is not available, say so; do not switch to another model or provider without asking.
- **The lead agent keeps:** the design of each step (which data, which files, which order of checks), exhaustiveness and dominance, inference for record patterns, changes to the numbering of passes or to the stored library, every decision about an order of errors, all merging, and all long checks.
- **Good tasks for them:** tests and snippets by a list of rules; `RULES.md`; library classes from a blueprint; one checker rule at a time with its error key, its place and its failing tests given; generated members from a given scheme; generators for random programs; whole programs; rows of the table of rules; reducing a difference to a small program.
- **A task has:** one goal; the files it may change and those it may not; the rules of the project that apply; the design, with names; failing tests that must pass; the command that proves it; the limit of time and processes; what to report. About one to two hours of work for a person, not a whole step.
- **They write and repair, they do not wait.** Runs of more than a minute belong to the lead agent, who sends back the failures.
- **Nothing comes in unread.** The lead agent reads each diff, runs the tests, tries at least ten variations of its own against the JDK, and looks for: tests that were changed, special cases made for a test, copied JDK code, new panics, no limit on recursion, size. Reports are claims, not proof.
- **Whoever wrote a part does not review it in step 15.**

## How to build it

A start, not a decision. Check each point with an experiment, and write down in the design what is built.

1. **Enums, records and generated members are ordinary classes** for passes 3 to 7. The members that nobody wrote (`values`, `valueOf`, accessors, `equals`, `hashCode`, `toString`, the canonical constructor) are entered in the class table by `declare.rs` with a mark, so that overloads, overriding, bridges and method references see nothing special. Their bodies are written by the emitter, with as much as possible in helper methods of the library in Java, which cost less room than Rust. An enum's constructor has two hidden parameters, name and ordinal, like the hidden ones of inner classes.
2. **Initialization of an enum** goes through the existing scheme for static fields: constants first, then `$VALUES`, then the other static parts in order. Access to a static field from a constructor is an error of its own.
3. **`switch` on an enum** uses the ordinal and `br_table`. All classes are compiled together, so the map that `javac` makes is not needed; but what happens for `null`, and when the enum's class is initialized, must be the JDK's.
4. **Pattern switches** are tests in order. The emitter has one routine that writes a pattern as a test with a way out for "no"; `instanceof` and `switch` share it. Put tests on class numbers together (`br_table` over ranges of a sealed family) only if a benchmark shows a gain.
5. **Exhaustiveness** follows JLS 14.11.1.1: take the set of patterns and shrink it until it covers the type or nothing changes. Sealed families are walked with the type arguments, so that cases that cannot exist are left out. The cost can explode with nested records: count the work and stop at a limit like the checker's other limits ([A3](research/a3-checker-limits.md)).
6. **An exhaustive `switch` still needs its way out** for a value that fits nothing (`MatchException`), and a failure in an accessor during matching comes wrapped in one. A5 has a case where this really happens.
7. **Flow:** definite assignment, reachability and the variables of patterns for a `switch` with patterns extend what `flow.rs` has. An old-style `switch` statement with patterns or `null` must be exhaustive too; one without them must not.
8. **Order of errors:** find it by experiment before writing the check: several wrong constants, a wrong constructor next to a wrong constant, a dominated case next to a missing one. This took the most time in milestones 4 and 5.

## Questions for step 1

1. A search for newer work, with its date: compiling pattern matching to good decisions without an optimizing compiler, exhaustiveness checks that stay fast, sealed types in WebAssembly GC.
2. Enums: names and numbering of classes for constants with bodies, `toString` of `getClass()`, traces from initializers, the text of `valueOf` for unknown names and `null`, what is an error in an enum constructor, `values()` as a method reference.
3. Records: how the JDK computes `hashCode` for each type of component, `equals` for `float` and `double`, `toString` of arrays and nested records; the lines and names in a trace when a component's `equals`, `hashCode` or `toString` fails; every rule about accessors and constructors with its error key.
4. `switch`: for each form, what `null` does and with which message; which exception stands for a value that fits nothing; the order in which guards, tests and accessors run, and how often an accessor is called; line numbers in traces from guards and accessors.
5. Exhaustiveness: what `javac` accepts with generic sealed interfaces, with intersection types, with abstract sealed classes, with nested records; where it differs from the specification.
6. Annotation types: which checks `javac` makes for values, defaults, `@Target`, `@Repeatable`, missing and repeated values, and which of them appear in ordinary wrong programs.
7. The type of a mix of several (`lub`): where its members, casts and inferred type variables matter, and what `javac` prints or refuses. What does the class table need for it?
8. `X.class`: which members programs use, `int.class`, arrays, identity with `getClass()`.

## Size

The compiler has 587 KB; the finished one may have 650 KB ([decision 18](decisions.md)).

| Part | Estimate |
|---|---:|
| Enums with their `switch` | +8 KB |
| Records | +7 KB |
| Sealed types | +3 KB |
| Pattern switches, record patterns, exhaustiveness | +14 KB |
| Small parts of step 2, mixed types of step 9 | +6 KB |
| Library | +5 KB |
| What tests and reviews find | +6 KB |
| Savings: Rust's iterators in fewer forms, and what is seen on the way | -5 to -8 KB |
| **After this milestone** | **about 630 KB** |

All of these are guesses. **At the end of this milestone the limit is 630 KB (645,120 bytes);** `SIZE_LIMIT` in `tools/check` goes up step by step with the reason written here. Count after steps 4, 5, 8 and 10. If the parts so far took a quarter more than planned, look for savings before going on. The 20 KB left are for milestone 7 and the library of step 16, which probably needs more than that: **tell Abdullah with numbers, do not decide it.** Drop no feature of the language for size without asking.

`SIZE_LIMIT` so far:

| Limit | Why |
|---:|---|
| 612,000 | enums without `switch` take 4.1 KB; the rest is room for records |
| 636,000 | records 7 KB; `switch` on enums and all patterns 21 KB: matching 5, types and exhaustiveness 8, the rest in the checker and for sealed types; 2.7 KB of room |
| 638,000 | errors of enums 2.2 KB and of records 4 KB, groups of regular expressions and `IO.readln` 1 KB, less 3.8 KB of Rust's `sort`; 1.1 KB of room |
| 643,000 | class literals and facts about classes, `assert`, `synchronized`, `native`, `clone()`: 4.8 KB; 1.3 KB of room |
| 639,000 | errors of sealed types and of patterns in `switch`, and casts between sealed types: 5.8 KB; less 10.2 KB, because loops are written without Rust's iterators where that is smaller; 1.6 KB of room |
| 642,000 | `EnumMap`, `EnumSet`, `getEnumConstants` and the other members of `Class`: 2.9 KB; 1.2 KB of room |
| 643,000 | valid programs that were refused, copies of subclasses of the collections, and 42 names of missing overloads, so that they are "not supported yet" and not an error: 1.5 KB; 0.9 KB of room |
| 650,000 | annotation interfaces, the checks of their use and receiver parameters: 6 KB; 25 rules about errors of all kinds: 1.5 KB |
| 616,000 | more checks of annotations and receivers: 1.7 KB; less 37 KB, because the rest of the checker and the linker are written with plain loops too, and two large functions are no longer copied into each caller; 2 KB of room |
| 616,000 | unchanged: the last checks of annotations 3.3 KB, repairs after the reviews and the random programs 2.6 KB, less 4.9 KB of small savings; 1 KB of room |

**What the parts took**, against the plan above. The sizes come from the steps, so they are right to about a KB:

| Part | Plan | Took |
|---|---:|---:|
| Enums, `switch` on enums, sealed types, patterns, exhaustiveness | 25 KB | 33 KB |
| Records | 7 KB | 11 KB |
| Small parts and mixed types; two thirds of it are the rules of annotations | 6 KB | 16 KB |
| Library | 5 KB | 4 KB |
| What tests and reviews found | 6 KB | 6 KB |
| Savings | -5 to -8 KB | -56 KB |
| **The compiler** | **630 KB** | **601 KB** (615,078 bytes) |

The errors were the expensive half: knowing what a wrong program is called costs more than compiling the right one. The savings came from writing the checker, the linker and the emitter with plain loops (see [the design](design.md), "Size budget").

## Risks

| Risk | Plan |
|---|---|
| The first error differs in many small ways, because enums, records and patterns have about 100 error keys of their own | Snippets before code, at least five for each key; `patterns.py` from step 7 on |
| Exhaustiveness is right for simple families and wrong for generic ones | A table of families with the answer of `javac`, made by a generator, before the code is written |
| Work by several agents in the same files (`check.rs`, `declare.rs`, `emit.rs`) collides | One agent for each file at a time; the lead agent makes the shared changes first, such as new kinds in the class table |
| Agents make tests pass without the rule behind them | Variations by the lead agent, and tests held back from the task |
| Generated members differ from the JDK's in traces and null messages | Questions 2 to 4 before the code |
| The JDK's code gets into the library through a model's memory | As before: blueprints from documentation and experiments; code that looks like OpenJDK's is not used |

## Tools

- A quick look at programs: `tools/compare/program FILE.java...` (or a folder) compiles and runs each with both. It shows the lines that differ, or all errors if one of them refuses the program.
- `tools/tests record|check`, `tools/snippets record|check`, `tools/compare/*`, `tools/fuzz/*` and `tools/check`, as in the earlier milestones.
