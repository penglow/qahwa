# A3. Limits for the type checker

Searched: 2026-12-23. Versions: Eclipse Temurin 25.0.5.1 on arm64 macOS, JLS 25. Repeat commands: [casts/README.md](../../experiments/javac-behavior/casts/README.md#limits-a3).

## Question

Subtyping in Java is undecidable, so some inputs make a faithful checker run forever. What does `javac` do on them, which limits are safe, and what should Qahwa report?

## Short answer

- `javac` has no limit of its own for types. It runs until the Java stack or heap is gone, then exits with code 3 and a stack trace. It gives the user no error with a line number.
- Real code comes nowhere near a limit. The deepest type in the public API of `java.base` has 3 levels, and no supertype there uses `? super`.
- Qahwa should count work, not time: **100 nested subtype questions, 10,000 steps per question, 256 levels of source nesting**. The full table is below.
- Reaching a limit must stop the compilation with an error. It must never be treated as "not a subtype", because overload resolution could then quietly choose another method.

## Evidence

**Theory**

- [read] Whether `t <: t'` holds is undecidable, by a reduction from the halting problem. The proof only needs classes with one parameter and `? super`. [Grigore, Theorem 1 and sections 4 and 5](https://arxiv.org/abs/1605.05274v2).
- [read] An endless proof is not a proof, so Java rejects it. [Tate, Leung and Lerner, section 3.1](https://www.cs.cornell.edu/~ross/publications/tamewild/tamewild-tate-pldi11-tr.pdf).
- [read] Two rules make subtyping always finish: no `? super` inside a declared supertype, and `? super` only at covariant places in a type parameter's bound. None of 9.2 million lines of open-source Java broke either rule. Same report, sections 4.4 and 9.
- [measured] `java.base` agrees. Of 1,918 supertypes declared by its 1,504 public and protected types, 0 contain `? super`. Of 920 type-parameter bounds, 13 do, always as a direct argument, as in `Comparable<? super T>`. The deepest type has 3 levels, the largest 11 nodes, and the longest superclass chain is 7. `LibraryTypes.java`, read by reflection.

**What javac does.** Two settings were used. *Small*: 512 KiB stack and 96 MiB heap ([results/hostile.md](../../experiments/javac-behavior/results/hostile.md), 3 runs each). *Default*: javac's own stack, 2 MiB here, with a 512 MiB heap ([results/hostile-default-stack.md](../../experiments/javac-behavior/results/hostile-default-stack.md), 1 run each, outcomes only). All rows are [measured].

| Input | Small | Default |
|---|---|---|
| Proof that repeats itself (`kp1_cycle`) | normal type error | normal type error |
| Proof that grows forever (`kp2_expanding`, 96 bytes) | stack overflow | stack overflow |
| Finite proof that doubles per class, 8 classes | stack overflow | accepted |
| The same, 12 classes | not run | stack overflow |
| Grigore's machine, 3 letters (577 bytes) | stack overflow | stack overflow |
| `Tree implements L<Tree>` with a natural `Eq<? super E>` | not run | stack overflow |
| Supertype argument that doubles, 20 levels | not run | normal type error |
| The same, 24 levels (980 bytes) | out of memory | out of memory |
| Parentheses, 3,000 deep | stack overflow | accepted, fails at 10,000 |
| Blocks, 3,000 deep | not run | stack overflow, 1,000 accepted |
| `a+a+...`, 3,000 terms | not run | accepted, fails at 10,000 |
| `else if` or method chain, 3,000 long | not run | stack overflow, 1,000 accepted |
| `List<List<...>>`, 3,000 deep | stack overflow | stack overflow, 1,000 accepted |
| Lambdas nested in generic calls, 100 deep | stack overflow | accepted, also at 300 |

The only quick, clean refusals are for class-file limits. [measured] A string constant of 65,534 ASCII characters is accepted and 65,535 is not. 255 array dimensions and 255 `int` parameters of a static method are accepted and 256 are not. `long` and `double` count twice (127 accepted, 128 not), and an instance method allows one fewer because of `this`. A method with 20,000 simple statements is "code too large", and so are 14 nested `finally` blocks, because each level copies the block.

**What a limit has to catch.** `subtype_steps.py` is a small model of subtyping that counts questions. [measured, on the model]

| Input | Questions asked | Nesting | Largest type |
|---|---:|---:|---:|
| Finite proof, 4 classes | 34 | 34 | 9 nodes |
| Finite proof, 8 classes | 514 | 514 | 13 nodes |
| Finite proof, 10 classes | 2,050 | 2,050 | 15 nodes |
| Growing proof | endless | endless | 54 nodes at question 101 |
| 50 nested `? super` | 51 | 51 | 101 nodes |

- The dangerous proofs are one long chain, so a depth limit stops them first. Remembering earlier answers did not save a single question.
- A limit on type size alone is not enough: the types stay small while the proof explodes.
- Detecting repeats is needed (`kp1_cycle`) but not enough (`kp2_expanding`).

**Real programs.** [measured, `nesting.py`] In the 25 Java files found in Leet70, brackets of all kinds nest at most 7 deep and type arguments at most 2. This is a small sample of short files.

## Where the frontier is

The best known answer is Tate's: two small restrictions under which subtyping always finishes. Java never adopted them. No source found here publishes a tested set of numeric limits for a Java checker. Qahwa can beat `javac` simply by always answering with a proper error.

## Who chose differently

- [read] C# and Scala forbid "expansive" inheritance, a check on declarations. [Grigore, section 8](https://arxiv.org/abs/1605.05274v2). Tate's section 4.5 shows that this rule is not enough for Java wildcards.
- Rejecting declarations by Tate's rules would refuse valid Java that `javac` accepts. [measured] `class C extends N<N<? super C>>` on its own compiles. A limit refuses less.

## What it means for Qahwa

Use these limits. All are counts, so the same program always gets the same answer on every machine.

| Limit | Value | Why this value |
|---|---:|---|
| Nested subtype, containment and bound questions | 100 | 33 times the deepest type in `java.base` |
| Steps for one top-level question or one method call's inference | 10,000 | stops wide proofs that stay shallow |
| Steps for the whole compilation | 5,000,000 | stops many expensive calls that each stay legal |
| Distinct types created in one compilation | 1,000,000 | stops memory growth |
| Nodes in one type, counted as written out | 10,000 | stops doubling supertypes and huge messages |
| Source nesting (expressions, blocks, classes, type arguments, together) | 256 | 36 times the deepest file seen; leaves 4 KiB of a 1 MiB stack per level |
| Array dimensions; parameter slots, counted as `javac` does | 255 | same as `javac` |
| String constant, in modified UTF-8 bytes | 65,534 | same as `javac` |
| Errors shown | 100 | see A6 |

The first six numbers are choices with a wide margin, not measured optima. The two totals and the step limits are [guessed] until a checker exists that can count its own steps on real programs.

Rules that go with them:

1. **A limit is its own result.** A subtype question returns yes, no or *too complex*. The third stops overload resolution and inference and becomes one error for the whole expression. It is never stored as "no".
2. **Repeats answer "no".** If a question is already being asked further up, the answer is no, as in `javac`. Store such a "no" only when the outermost repeated question is finished.
3. **Share types.** Give equal types one number. A doubling supertype then costs one new type per level. Keep the written-out size as a saturating count beside each type.
4. **No recursion for long lists.** Parse and generate `a+b+c...`, `else if` chains and method chains with loops. They do not count as nesting, so Qahwa accepts longer ones than `javac`.
5. **Generate each `finally` block a bounded number of times**, so nesting cannot double the output.
6. **Never rely on the real stack.** Every recursive function in the parser, checker and generator takes the shared depth counter.

The errors point at the expression or type that started the work:

```
Main.java:12:9: error: this type check is too complex
    N<? super C<A>> n = c;
                        ^
  Qahwa stopped after 100 nested steps while checking whether C<A> is a subtype of N<? super C<A>>.
  A class that uses "? super" in its own supertype often causes this.

Main.java:40:301: error: code is nested too deeply (limit: 256 levels)
```

Types in messages are cut after 200 characters. The exit is an ordinary compile error, not a crash.

**Known differences from `javac`.** Qahwa will reject some programs that `javac` accepts on a default stack: the finite proof with 6 to 8 classes (perhaps a few more; 9 to 11 were not run), and nesting between 257 and about 1,000. Only generated or deliberately built programs should notice. Record both in the list of deviations.

## Still unknown

- The steps that real method calls need. Count them in the first checker over the test corpus, then set each step limit to at least 100 times the largest count.
- Whether 256 levels fit the stack when Qahwa itself runs as WebAssembly. Test with a debug build and the deepest legal input.
- The cost of exhaustiveness checks. The 12-component case was accepted, but the generator also makes dominated patterns, so the 8 and 16 cases measured nothing useful. The check needs its own step limit.
- The nested overloaded lambda cases ended in ambiguity errors, so they do not show how that cost grows.
- A superclass chain of 3,000 classes was stopped after 5 s. Why it is slow was not studied.
