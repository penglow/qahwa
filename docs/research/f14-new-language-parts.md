# F14. Before milestone 6: enums, records, sealed types, patterns

Date: 2026-12-30. The measurements are in one note for each part; this one has the search for newer work and what the whole means for the design.

- [Enums and `switch` on enums](f14-enums.md) (questions 2 and part of 4)
- [Records and record patterns](f14-records.md) (question 3)
- [Sealed types and `switch` with patterns](f14-switches.md) (questions 4 and 5)

## Search for newer work (question 1)

- **Is there a case for every value?** The method of Maranget (*Warnings for pattern matching*, 2007, and *Compiling pattern matching to good decision trees*, 2008) is still what others start from. A compiler for patterns that was proved correct was shown at [ITP 2025](https://drops.dagstuhl.de/storage/00lipics/lipics-vol352-itp2025/html/LIPIcs.ITP.2025.5/LIPIcs.ITP.2025.5.html); it changes nothing for us.
- **`javac` 25 refuses some complete switches over records** ([JDK-8364991](https://bugs.openjdk.org/browse/JDK-8364991)): it combines patterns in one order and does not come back. A repair went into the development version in [November 2025](https://mail.openjdk.org/pipermail/compiler-dev/2025-November/032201.html). In our experiments `javac` 25.0.5 agreed with the truth: all 1,117 ordered sets of up to four patterns over a record with two components, and 1,600 random switches over three components and nested records (`experiments/sealed/triples.py`). So we give the right answer and do not copy that fault.
- **Sealed types in WebAssembly GC:** nothing was found that goes beyond type tests on final types, which we have.

## What it means for the design

1. **`javac` differs from the specification in one place that programs can reach:** it looks into a sealed type only if some pattern is about a type below it. With `sealed interface I permits A`, `sealed interface J permits A`, a `switch` over a `J` with only `case I i` is refused, although every `J` is an `I`. We do the same.
2. **How often an accessor runs can be seen**, so the generated code must follow `javac`'s order: each case is a row of steps, and a row shares the steps that it has in common with the row just before it. That is worse than the best decision tree when cases alternate, and it is what Java does.
3. **What an accessor throws is wrapped** in a `MatchException`; the line of that exception is the one of the last pattern in the function or in the body of the `try` around it.
4. **No optimizing step is needed.** The check for all values is a search in a matrix with a limit on its work.
