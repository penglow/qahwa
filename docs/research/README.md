# Research

One file per topic. The questions come from the research list at the start of the project; the letters below match it.

| Notes | Questions | Experiments |
|---|---|---|
| `a1-method-calls-and-inference.md`, `a2-type-representation.md` | A1, A2 | `experiments/inference/` |
| `a3-checker-limits.md`, `a4-casts-for-soundness.md`, `a5-javac-vs-spec.md`, `a6-error-recovery.md` | A3 to A6 | `experiments/javac-behavior/` |
| `b1-object-layout.md`, `b2-interface-calls-and-type-tests.md`, `b3-generics-boxing-arrays.md`, `b4-strings.md`, `b5-class-initialization.md` | B1 to B4, F5; B5 is added | `experiments/objects/` |
| `c1-exception-handling.md`, `c2-explicit-checks.md`, `c3-stack-overflow-and-memory.md`, `c4-stack-traces.md` | C1 to C4 | `experiments/failures/` |
| `d1-library-delivery.md`, `d2-reachability.md`, `d3-built-in-operations.md`, `e2-snapshots.md`, `e3-precompiled-library.md` | D1 to D3, E2, E3, E5 | `experiments/library/` |
| `e1-fast-front-end.md`, `e4-few-passes.md`, `e6-small-fast-rust.md`, `a7-parsing-java.md` | E1, E4, E6, E7, D4; A7 is added | `experiments/frontend/` |
| `f1-optimizations.md`, `f4-internal-form.md`, `f6-library-algorithms.md` | F1, F2, F4, F6 | `experiments/optimizer/` |
| `f3-liftoff.md`, `f7-new-wasm-features.md` | F3, F7 | `experiments/liftoff/` |
| `g1-testing-java-compilers.md`, `g2-test-programs-and-licenses.md`, `g3-spec-coverage.md` | G1 to G3 | `experiments/testing/` |
| `h1-j2cl.md`, `h2-other-java-to-wasm.md`, `h3-agent-built-compilers.md` | H1 to H3 | none |
| `i1-leet70-baseline.md`, `i2-leet70-interface.md` | Added: what the current compiler does and costs, what student programs use, and the interface Leet70 needs | `experiments/baseline/` |

Three questions were added to the list in the original research list:

- **A7:** which parts of Java's grammar need lookahead or are ambiguous. The parser's speed and its error messages both depend on it.
- **B5:** what lazy class initialization costs, and when it can be removed. Java requires it, and Liftoff will not remove the checks.
- **I1, I2:** the numbers to beat, measured the same way as our own.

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
