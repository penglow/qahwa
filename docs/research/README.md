# Research

One file per topic. The questions come from the research list at the start of the project; the letters below match it.

| Notes | Questions | Experiments |
|---|---|---|
| `a1-method-calls-and-inference.md`, `a2-type-representation.md` | A1, A2 | `experiments/inference/` |
| `a3-checker-limits.md`, `a4-casts-for-soundness.md`, `a5-javac-vs-spec.md`, `a6-error-recovery.md` | A3 to A6 | `experiments/javac-behavior/` |
| `b1-object-layout.md`, `b2-interface-calls-and-type-tests.md`, `b3-generics-boxing-arrays.md`, `b4-strings.md` | B1 to B4, F5 | `experiments/objects/` |
| `b5-class-initialization.md` | B5, added | `experiments/initialization/` |
| `b6-calls-in-cold-code.md` | B6, added | `experiments/cold-calls/` |
| `c1-exception-handling.md`, `c2-explicit-checks.md`, `c3-stack-overflow-and-memory.md`, `c4-stack-traces.md` | C1 to C4 | `experiments/failures/` |
| `d1-library-delivery.md`, `d2-reachability.md`, `d3-built-in-operations.md`, `e2-snapshots.md`, `e3-precompiled-library.md` | D1 to D3, E2, E3, E5 | `experiments/library/`, `experiments/stencils/` |
| `e8-holes-in-stored-code.md`, `e9-library-code-size.md`, `e10-emitting-from-trees.md` | E8 to E10, added | `experiments/holes/`, `experiments/library-size/`, `experiments/tree-emit/` |
| `e1-fast-front-end.md`, `e4-few-passes.md`, `e6-small-fast-rust.md`, `a7-parsing-java.md` | E1, E4, E6, E7, D4; A7 is added | `experiments/frontend/`, `experiments/parsing/` |
| `f1-optimizations.md`, `f4-internal-form.md`, `f6-library-algorithms.md`, `f8-printing-numbers.md`, `f9-more-library-behaviour.md` | F1, F2, F4, F6; F8 and F9 added | `experiments/optimizer/`, `experiments/algorithms/`, `experiments/printing/` |
| `f10-lists-and-inner-classes.md` | F10, added for milestone 3 | `experiments/library/lists/` |
| `f11-lambda-trial.md` | F11, step 7 of milestone 3 | `experiments/inference/lambdas/` |
| `f12-exceptions-lambdas-maps.md` | F12, step 1 of milestone 4 | `experiments/lambdas/`, `experiments/algorithms/`, `experiments/failures/` |
| `f13-streams-format-input.md` | F13, step 1 of milestone 5 | `experiments/everyday/` |
| `f14-new-language-parts.md`, `f14-enums.md`, `f14-records.md`, `f14-switches.md` | F14, step 1 of milestone 6 | `experiments/sealed/` |
| `f15-library-trials.md` | F15, step 16 of milestone 6 | branch `feature/library-trials` |
| `f16-time-zone-data.md` | F16, step 2 of milestone 7 | `experiments/zones/` |
| `f17-cold-code.md` | F17, step 1 of milestone 7 | `experiments/cold-code/` |
| `f18b-dense-decoder.md` | F18b, decoder prototypes | `experiments/dense-form/` |
| `f18-dense-form.md` | F18, step 7 of milestone 7 | `experiments/dense-form/` |
| `f19-packing.md` | F19, step 8 of milestone 7 | `experiments/packing/` |
| `f3-liftoff.md`, `f3-locals.md`, `f7-new-wasm-features.md` | F3, F7 | `experiments/liftoff/`, `experiments/locals/` |
| `g1-testing-java-compilers.md`, `g2-test-programs-and-licenses.md`, `g3-spec-coverage.md` | G1 to G3 | `experiments/testing/` |
| `h1-j2cl.md`, `h2-other-java-to-wasm.md`, `h3-agent-built-compilers.md` | H1 to H3 | `experiments/prior-art/` |
| `i1-leet70-baseline.md`, `i2-leet70-interface.md` | Added: what the current compiler does and costs, what student programs use, and the interface Leet70 needs | `experiments/baseline/` |

These questions were added to the original research list:

- **A7:** which parts of Java's grammar need lookahead or are ambiguous. The parser's speed and its error messages both depend on it.
- **B5:** what lazy class initialization costs, and when it can be removed. Java requires it, and Liftoff will not remove the checks.
- **I1, I2:** the numbers to beat, measured the same way as our own.
- **B6:** what each kind of call costs in code that runs only a few times.
- **E8 to E10:** whether stored library code can leave room for calls and inlining, how big the library is in each form, and what writing it out from trees costs.
- **F8, F9:** printing `double` and `float` exactly as Java does, and more behaviour of the collections and `Random`.
- **F10:** what lists and inner classes do that a program can notice, before milestone 3.
- **F11:** whether the inference of milestone 3 can carry lambdas.
- **F13:** how streams run, `format`, sorted maps, input and the variables of `instanceof`, before milestone 5.
- **F14:** enums, records, sealed types and patterns, and the search for newer work on them, before milestone 6.
- **F15:** what big numbers, regular expressions and dates cost, before milestone 7.
- **F16:** how many bytes the rules and names of all time zones take, and why the host cannot supply them.
- **F17:** where the time of the first compilation and the bytes go, and what storing cold code densely would save.
- **F18:** how densely cold code can be stored, what its decoder costs, and which plain form a small interpreter runs best.
- **F19:** how the stored library can be unpacked only where a program needs it, and packed more densely.
- **F12:** crowded maps, the order of errors with lambdas, names of lambdas, and how deep programs can go.

## Format of a note

```
# <Topic>

Searched: <date>. Versions: <tools and engines used>.

## Question
## Short answer
## Evidence            each claim marked [read], [measured] or [guessed], with link and section
## Where the frontier is   best known result, who, numbers, what nobody has done; match, beat or skip
## Who chose differently   and why
## What it means for Qahwa
## Still unknown       and how to find out
```

A design decision may not rest on a claim marked [guessed].

## Rules

- Never open OpenJDK's library source, and do not read `javac`'s source. Use the specification, the API documentation and experiments with the real JDK.
- Reading other public compilers is fine. Do not paste or closely translate their code.
- Every experiment has a one-line command that repeats it, written in its own `README.md`.
- Run anything that is timed through `tools/bench`, so that two measurements never run at once. Report the median and the minimum of several runs.
