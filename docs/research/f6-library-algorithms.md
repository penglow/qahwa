# F6. Library algorithms that must behave like Java's

Searched: 2026-12-23. Versions: OpenJDK 25.0.5.1 (Temurin), Node 22.24.0, Apple M6. Repeat every [measured] probe claim with `experiments/algorithms/run.sh`. No library source was read.

## Question

How much faster can `HashMap`, sorting, `StringBuilder` and number printing be while still behaving exactly like Java's? Which behavior do programs observe beyond what the documentation promises?

## Short answer

Speed is free only where nothing can see it. `HashMap` order, `%.2f` rounding, double printing, comparator calls and `PriorityQueue` printing are all visible in student output, and the real JDK is regular enough to copy them. Copy the observable structure (table size, bucket order, heap layout), and specialize the code around it by key and element type.

## Evidence

### HashMap and HashSet

- [read] The documentation makes "no guarantees as to the order of the map" ([HashMap API](https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/util/HashMap.html)). Programs still see one.
- [measured] A small model reproduced the iteration order of all 3000 random `HashMap<Integer,…>` histories of puts and removes, with 0 mismatches: power-of-two table starting at 16; bucket `(h ^ (h >>> 16)) & (n-1)`; new keys appended to the bucket; table doubled when size exceeds 3n/4, keeping relative order. Replacing a value does not move its key, and the table does not shrink (8192 after removing down to 11 entries).
- [measured] Initial sizes: `new HashMap<>(100)` behaves as 128 buckets, `HashMap.newHashMap(100)` as 256, `new HashMap<>(1000, 1f)` as 1024.
- [measured] `new HashMap<>(map)`, `new HashSet<>(list)`, `putAll` on an empty map and `addAll` on an empty set gave the same size as one-by-one insertion **for distinct keys**. `new HashSet<>(list)` sizes from the list's length, duplicates included: 20 distinct keys plus 900 repeats gave 2048 buckets, not 64. This changes the order.
- [measured] A 9th key in one bucket doubles a table under 64 early: that rule plus the one above matched 527 random colliding maps with 0 mismatches.
- [measured] At 64 buckets or more, the 9th key turns the bucket into a tree and its order changes (also with colliding "Aa"/"BB" strings). For inserts of `Comparable` keys, this model matched 3000 histories with one hash and 3000 with five hashes, 0 mismatches: red-black tree ordered by hash then `compareTo`; each new key listed right after its tree parent; the root moved to the front. About 40 lines (`TreeProbe.java`). Removal and table resizing of tree buckets were not modeled.
- [measured] With colliding keys that are not `Comparable`, the point where order changes differed between two JVM runs, so Java itself does not repeat it.
- [measured] `Set.of` and `Map.of` order changed across four runs. `Object` and enum `hashCode` are identity values and differed between programs. `record(1,2).hashCode()` was 33, which its documentation does not promise.
- [measured] `"hello".hashCode()` is 99162322, matching the documented `s[0]*31^(n-1) + … + s[n-1]`; `Long(-1)` gives 0, `1.5` gives 1073217536, `true` 1231, `List.of(1,2)` 994.
- [measured] In a for-each over `[1,2,3,4]`, `list.remove` of 3 (the second to last) ends the loop with no exception; removing 1, 2 or 4 throws `ConcurrentModificationException`. Student code can show this.

### Sorting and priority queues

- [read] `Arrays.sort(Object[])` is documented stable; its implementation note describes an adaptive mergesort adapted from TimSort. `Arrays.sort(int[])` is a dual-pivot quicksort ([Arrays API](https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/util/Arrays.html)). For primitives nothing but time shows which algorithm ran.
- [measured] For every size below 32, the exact sequence and argument order of comparator calls matched: find the leading run (reverse it if strictly descending), then binary-insert the rest (12,801 trials). The model first differs at 32.
- [measured] "`IllegalArgumentException`: Comparison method violates its general contract!" was never thrown below 32 elements by a random comparator, and was thrown at 32 and above.
- [measured] `PriorityQueue` prints its heap array. Adding 9,4,7,1,8,2,6,3,5 prints `[1, 3, 2, 4, 8, 7, 6, 9, 5]`, then `[2, 3, 5, 4, 8, 7, 6, 9]` after one `poll`.
- [measured] A textbook array heap (sift up and down, bottom-up heapify for a `List` argument, refill the hole with the last element on removal) matched the iteration order in 5000 random histories of `add`, `poll` and `remove(Object)`, 0 mismatches (`HeapProbe.java`).

### StringBuilder and number printing

- [measured] `capacity()` goes 16, 34, 70, 142, 286, 574, 1150; one append of 100 characters to an empty builder gives 100. Only `capacity()` shows this.
- [read] `Double.toString` is fully specified: the shortest decimal that rounds back, but when one digit would do, the closest of the one- and two-digit decimals; plain form for exponents -3 to 6, else `E` form ([Double API](https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/lang/Double.html#toString(double))).
- [read] JDK 19 changed some results of `Double.toString` and `Float.toString` to match that text ([Quality Outreach heads-up](https://inside.java/2022/09/23/quality-heads-up/), [JDK-4511638](https://bugs.openjdk.org/browse/JDK-4511638); seen through search summaries).
- [measured] Java prints `2.0E23`, and `9.9E-324` where JavaScript says `1e-323`. Over 59,991 doubles, JS's shortest digits in Java's layout differed in only 8, all cases where JS used one digit. So the host's formatter is not enough, and floats have no host formatter at all.
- [read] `Formatter` rounds "using the round half up algorithm" relative to the digits of `Double.toString` ([Formatter API](https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/util/Formatter.html)).
- [measured] `%.0f` to `%.7f` equalled half-up rounding of the `Double.toString` digits in 59,991 of 59,991 cases. `String.format("%.2f", 1.005)` is `1.01` and `2.675` gives `2.68`. JS `toFixed` differed from Java in 4,322 cases. A `float` argument is widened first: `%.2f` of `1.005f` is `1.00`.

### Speed

- [measured] In hand-written fixtures under Liftoff, writing `int` digits straight into the builder and using `array.copy` took first-run time from 230 to 176 µs (warm 59 to 24). A String-keyed map with unboxed values and one lookup instead of two took word count from 439 to 283 µs, including other changes. A specialized, inlined sort took 315 to 208 µs ([F1](f1-optimizations.md), [results](../../experiments/optimizer/results-node22.md)). These fixtures did not reproduce all the Java behavior above.

## Where the frontier is

- [guessed] Schubfach (Giulietti), Ryū (Adams) and Dragonbox are the known fast shortest-digit algorithms. Not compared here. Match, do not try to beat: student programs print few doubles, and code size matters more.
- [guessed] Open-addressing tables beat chaining, but keeping Java's order on top of one needs extra bookkeeping. Skip.

## Who chose differently

- [measured] JavaScript picks different digits for tiny values and rounds `toFixed` on the exact binary value. A library that delegates printing to the host gets different output.
- How TeaVM and J2CL order their maps was not checked.

## What it means for Qahwa

1. **HashMap/HashSet:** chained nodes with the sizing and order rules above, including the early doubling and the collection-size rule of `new HashSet<>(list)`. Specialize lookup for `Integer` and `String` keys (cache the string hash). Never substitute another order.
2. **Crowded buckets:** implement the early doubling from the start. Then add the tree order; inserts are already reproduced. It needs 9 keys in one bucket, which ordinary keys rarely produce, so until it exists (and until removal from a tree is probed) stop with a clear "unsupported" error there rather than print another order.
3. **Sorting:** binary insertion below 32 exactly; above, a stable merge sort written from TimSort's published description, including the contract exception. Stable sorting with a consistent comparator gives the same result whatever the call order; only side effects in the comparator would show a difference. `int[]` and other primitive arrays: any fast sort.
4. **Printing:** one shortest-digit routine per format (`double`, `float`), tested differentially against the JDK; build `%f` on its digits. Include it only when reachable.
5. **PriorityQueue, StringBuilder:** the plain binary heap above; the same growth rule (`max(needed, 2n+2)`).
6. Add each probe here to the differential tests.

## Still unknown

- Tree buckets: order after removal and after a table resize splits the tree. Extend `TreeProbe.java`. Keys that are not `Comparable` need no match.
- Comparator call order at 32 and above, and which exact inputs throw the contract exception. Model the merge and compare call logs.
- `LinkedHashMap`, `TreeMap` comparator call order, `Collections.shuffle`/`Random` with a seed, `Float.toString`, `%e`, `%g`, locales and `hash` of `Character`/`Float`: not probed here.
- `PriorityQueue` with a custom comparator that has ties, and construction from a sorted set or another queue: not probed.
- Real compile-time and size cost of these routines in Qahwa's own output.
