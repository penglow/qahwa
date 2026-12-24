# Library algorithm probes (F6)

Black-box probes of the real JDK; no library source was read. Repeat from the repository root:

```sh
experiments/algorithms/run.sh
```

Run on 2026-12-23 with OpenJDK 25.0.5.1 (Temurin) and Node 22.24.0, Apple M6. Nothing is timed. A full run takes a few seconds.

- `Examples.java`: single printed values (doubles, floats, `String.format`, integer extremes, removal during for-each).
- `HashProbe.java`: table sizes and resize thresholds read off iteration order, a model of `HashMap` checked on 3000 random maps, colliding keys, documented and identity hash codes.
- `CopyProbe.java`: table sizes chosen by copy constructors and `putAll`.
- `SortProbe.java`: comparator call log against a binary-insertion model, the contract exception, `PriorityQueue` layout, `StringBuilder.capacity()`.
- `TreeProbe.java`: models of the early doubling and of tree-bucket order.
- `HeapProbe.java`: `PriorityQueue` order against a textbook heap.
- `Order.java`: orders that change between JVM runs (run three times).
- `NumberProbe.java` with `check.mjs`: 59,991 doubles, testing `Double.toString` against JS digits and `%.pf` against half-up rounding of the `Double.toString` digits.
- `MergeProbe.java` (F9): comparator call log, result and contract exception against a model written from the listsort description.
- `RandomProbe.java` (F9): seeded `Random` and `Collections.shuffle` against models.
- `MapOrderProbe.java` (F9): `TreeMap` comparator calls, `LinkedHashMap` access order, `ArrayDeque.toString`.
- `TreeRemoveProbe.java` (F9): tree buckets under removal and table growth, and the size at which a shrinking bucket stops matching.
