# Inputs that would have broken the first design

From a review on 23 December 2026. The limits in section 7 of the design now cover each. **Each row becomes a test** of the matching pass. "Measured" means it was tried on `javac` or Node 22; the rest is arithmetic on the design.

| # | Input | What would happen | Now stopped by |
|---|---|---|---|
| 1 | 800 pairs of classes whose numbers alternate between two versions of a method, 5,000 calls, 98 KB | 4 million comparisons, about 28 MB of output | at most 4 comparisons per call |
| 2 | `f1() { return f0() + f0(); }`, 30 levels, 1 KB | 2^30 inlined copies | inlining limits |
| 3 | a string constant doubled 15 times, then used 3,000 times, 43 KB | 98 million characters | 4 MB of constants |
| 4 | `switch` over a record with 16 parts, each one of two sealed types, 1.9 KB | exponential; measured: `javac` not done after 12 s | 100,000 steps per `switch` |
| 5 | 6,000 constants, each using the next, 94 KB | stack overflow; measured: `javac` crashes | depth 256 |
| 6 | a class chain of 70 | measured: Node 22 refuses 65 struct types in a chain | depth 63 |
| 7 | 2,000 methods in 5,000 classes, 305 KB | 10 million table entries | table and source limits |

Held up: searching for the matching `<`, 20,000 nested blocks in the output, a jump table with 65,521 entries, `finally`, nested overloaded lambdas. Not tried: Unicode escapes, huge literals, definite assignment, override checks, `Map.ofEntries` with hundreds of entries against the step limit.
