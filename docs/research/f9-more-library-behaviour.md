# F9. More library behaviour that programs can see

Searched: 2026-12-23. Versions: OpenJDK 25.0.5.1 (Temurin), Apple M6. Repeat every [measured] claim with `experiments/algorithms/run.sh`. No library source was opened. Follows [F6](f6-library-algorithms.md).

## Question

Can the items F6 left unknown (large sorts, seeded random numbers, ordered maps, crowded hash buckets) be copied exactly from public descriptions?

## Short answer

Yes. Small models of large sorts, seeded `Random`, `shuffle`, `TreeMap`, `LinkedHashMap`, `ArrayDeque` and crowded `HashMap` buckets (with removal and table growth) matched the JDK with no mismatch. One rule is still missing: when a shrinking tree bucket turns back into a plain list.

## Evidence

Provenance: no source file or copy was opened. But `listsort.txt` and the API pages do not give every detail. Where they do not (Java's merge bookkeeping, `nextInt(a,b)`, the tree split), the model's author, an AI model, proposed rules that may draw on what it learned in training, possibly including OpenJDK code. Only the black-box comparison confirms them. The models' code was written fresh.

### Merge sort (32 elements and more)

- [read] The method is described in Tim Peters' [listsort.txt](https://github.com/python/cpython/blob/main/Objects/listsort.txt): runs, minimum run length, binary insertion, a stack of runs, galloping.
- [measured] `MergeProbe.java` matched `Arrays.sort(Object[], c)` and `ArrayList.sort(c)` in 6000 cases of 32 to about 20,000 elements: same comparator calls with the same argument order, same final array, same exception. 0 mismatches. 1176 cases threw, and the array left behind also matched.
- [measured] What the model needs: minimum run from 16 to 32 (halve while at least 32); strictly descending runs reversed; the classic run-stack rule (not powersort), also looking one level deeper; final merges take the smaller neighbor; gallop threshold 7, adapted across merges.
- [measured] "Comparison method violates its general contract!" is thrown exactly when a merge uses up the run that a consistent comparator could not use up first: the left run when merging from the left, the right run when merging from the right. A lying comparator that never causes this gets no exception.

### Random and shuffle

- [read] The [Random API](https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/util/Random.html) gives the generator and the formulas; [Collections.shuffle](https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/util/Collections.html#shuffle(java.util.List,java.util.Random)) describes the backward swap loop.
- [measured] About 100,000 calls each of `nextInt`, `nextInt(bound)`, `nextInt(a,b)`, `nextDouble`, `nextLong`, `nextBoolean`, `nextGaussian` and `shuffle`, mixed on 20,000 seeds: 0 mismatches.
- [measured] `nextInt(a,b)` is **not** `a + nextInt(b - a)`. With `n = b - a` and `x = nextInt()`: if `n` is a positive power of two, `a + (x & (n-1))` (low bits); if `n > 0` otherwise, `a + u % n` with `u = x >>> 1`, redrawn while `u + (n-1) - u % n` overflows; if `n` overflows, redraw `x` until `a <= x < b`.
- [measured] `nextGaussian` is the documented polar method with `StrictMath.log` and `StrictMath.sqrt`, keeping the second value.

### Ordered collections

- [measured] `TreeMap` comparator calls for `put` and `get` equal a textbook red-black tree: 600,000 operations, 0 mismatches. A `put` into an empty map calls `compare(k, k)`. Removal and other methods were not probed.
- [measured] `LinkedHashMap` in access order moves a present key to the end on `put`, `get`, `getOrDefault`, `putIfAbsent`, `merge`, `computeIfAbsent`, `compute` and `replace`, not on `containsKey`: 300,000 operations, 0 mismatches.
- [measured] `ArrayDeque` prints front to back (240,000 operations, 0 mismatches). `PriorityQueue` prints its heap array, also with a comparator: reverse order printed `[9, 6, 5, 4, 1, 3, 2, 1]` (F6 has the heap model).

### Crowded HashMap buckets

F6 reproduced inserts. `TreeRemoveProbe.java` adds, for `Comparable` keys:

- [measured] Removal: take the key out of the bucket list, delete it from the red-black tree (textbook deletion: the successor takes the node's place), move the root to the front. 3000 histories, 240,000 adds and removes with 15 or more keys left before each removal: 0 mismatches.
- [measured] Table growth: the list splits into two, each keeping its order. A side of 6 or fewer becomes a plain list. A larger side that lost keys builds a new tree and moves its root to the front; a side that kept all keys is unchanged. 3000 cases, 0 mismatches.
- [measured] A model that never turns a tree back into a list matches while a bucket has 9 or more keys. In 3000 shrinking histories it failed in all, first at sizes 2 to 8. The rule for that was not found.

## Where the frontier is

- [guessed] CPython has since changed its merge order to powersort. Java has not: the classic rule matched.

## Who chose differently

- [read] CPython's `listsort.txt` uses a minimum run of 32 to 64; Java's behaviour matched 16 to 32.

## What it means for Qahwa

1. Write the sort as `MergeProbe.java`'s model does, including the exception and the in-place partial result. It is about 100 lines; include it only when a sort with a comparator or on objects is reachable.
2. Ship `Random` and `shuffle` from the formulas above. `nextGaussian` needs an exact (fdlibm) `log`; do not use the host's `Math.log`.
3. `TreeMap`: a plain red-black tree. `LinkedHashMap`: a linked list through the hash entries, with the move rule above.
4. Crowded `HashMap` buckets: implement insert, removal and split as above. Stop with a clear "unsupported" error only when removal leaves a tree bucket with fewer than 9 keys.
5. Add the three probes to the differential tests.

## Still unknown

- When removal turns a tree bucket back into a plain list (seen only at 8 keys or fewer). Also not probed: later inserts into the two sides after a split, and removal by iterator.
- `TreeMap` removal, navigation methods and bulk construction: comparator calls and whether removal changes later calls.
- Unseeded `Random`, `Math.random`, `SplittableRandom` and `ThreadLocalRandom` were not probed.
- Whether a JavaScript `Math.log` differs from `StrictMath.log` in this setting: not measured.
- `List.sort` on `LinkedList` and `Collections.sort` were not probed separately.
