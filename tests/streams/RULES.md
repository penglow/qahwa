# Rules for streams, optionals and collectors

Public members from the Java 25 API documentation of `Stream`, `IntStream`, `LongStream`, `DoubleStream`, their builders, `Collectors`, `Collector`, `Optional`, `OptionalInt`, `OptionalLong`, `OptionalDouble`, the three summary statistics classes and `PrimitiveIterator.OfInt`, `OfLong` and `OfDouble`, plus the ways to obtain a stream. "Tests" names programs in `tests/streams`; a blank gap cell means a program calls the member. Overloads are listed separately with their parameter lists. `spliterator`, `gather`, `Collector.Characteristics` and the concurrent collectors are not allowed in tests and are named as gaps. The `Bad*` programs are compile-error tests and are not listed here.

| Class | Member | Tests | Gap |
|---|---|---|---|
| `Stream` | `empty()` | StreamBasics | |
| `Stream` | `of(T)` | StreamBasics | |
| `Stream` | `of(T...)` | StreamBasics | |
| `Stream` | `ofNullable(T)` | StreamSources, StreamNulls | |
| `Stream` | `iterate(T,UnaryOperator)` | StreamSources | |
| `Stream` | `iterate(T,Predicate,UnaryOperator)` | StreamSources, OrderLazy | |
| `Stream` | `generate(Supplier)` | StreamSources, OrderShortCircuit | |
| `Stream` | `concat(Stream,Stream)` | StreamSources, OrderShortCircuit | |
| `Stream` | `builder()` | StreamSources, StreamBuilders | |
| `Stream` | `filter(Predicate)` | StreamBasics, OrderLazy | |
| `Stream` | `map(Function)` | StreamBasics, OrderLazy | |
| `Stream` | `mapToInt(ToIntFunction)` | StreamBasics | |
| `Stream` | `mapToLong(ToLongFunction)` | StreamBasics | |
| `Stream` | `mapToDouble(ToDoubleFunction)` | StreamBasics | |
| `Stream` | `flatMap(Function)` | StreamTransform, OrderShortCircuit | |
| `Stream` | `flatMapToInt(Function)` | StreamPrimitiveFlatMap | |
| `Stream` | `flatMapToLong(Function)` | StreamPrimitiveFlatMap | |
| `Stream` | `flatMapToDouble(Function)` | StreamPrimitiveFlatMap | |
| `Stream` | `mapMulti(BiConsumer)` | StreamTransform, OrderShortCircuit | |
| `Stream` | `mapMultiToInt(BiConsumer)` | StreamPrimitiveFlatMap | |
| `Stream` | `mapMultiToLong(BiConsumer)` | StreamPrimitiveFlatMap | |
| `Stream` | `mapMultiToDouble(BiConsumer)` | StreamPrimitiveFlatMap | |
| `Stream` | `distinct()` | StreamLimits, OrderShortCircuit | |
| `Stream` | `sorted()` | StreamLimits, OrderShortCircuit | |
| `Stream` | `sorted(Comparator)` | StreamLimits, OrderShortCircuit | |
| `Stream` | `peek(Consumer)` | StreamLimits, OrderLazy, OrderSortedTrace | |
| `Stream` | `limit(long)` | StreamLimits, OrderShortCircuit | |
| `Stream` | `skip(long)` | StreamLimits, OrderShortCircuit | |
| `Stream` | `takeWhile(Predicate)` | StreamLimits, OrderShortCircuit | |
| `Stream` | `dropWhile(Predicate)` | StreamLimits, OrderShortCircuit | |
| `Stream` | `forEach(Consumer)` | StreamReduce, OrderLazy | |
| `Stream` | `forEachOrdered(Consumer)` | StreamReduce, StreamParallel | |
| `Stream` | `toArray()` | ToArrayVariants | |
| `Stream` | `toArray(IntFunction)` | ToArrayVariants | |
| `Stream` | `reduce(BinaryOperator)` | StreamReduce | |
| `Stream` | `reduce(T,BinaryOperator)` | StreamReduce | |
| `Stream` | `reduce(U,BiFunction,BinaryOperator)` | StreamReduce | |
| `Stream` | `collect(Supplier,BiConsumer,BiConsumer)` | StreamReduce | |
| `Stream` | `collect(Collector)` | StreamReduce, CollectorsBasics | |
| `Stream` | `toList()` | StreamBasics, ToToListImmutable | |
| `Stream` | `min(Comparator)` | StreamEnds | |
| `Stream` | `max(Comparator)` | StreamEnds | |
| `Stream` | `count()` | StreamBasics, OrderLazy | |
| `Stream` | `anyMatch(Predicate)` | StreamEnds, OrderShortCircuit | |
| `Stream` | `allMatch(Predicate)` | StreamEnds, OrderShortCircuit | |
| `Stream` | `noneMatch(Predicate)` | StreamEnds, OrderShortCircuit | |
| `Stream` | `findFirst()` | StreamEnds, OrderShortCircuit | |
| `Stream` | `findAny()` | StreamEnds | |
| `Stream` | `iterator()` | OrderSortedTrace, StreamUsedTwice | |
| `Stream` | `isParallel()` | StreamParallel, StreamUsedTwice | |
| `Stream` | `sequential()` | StreamParallel, StreamUsedTwice | |
| `Stream` | `parallel()` | StreamParallel, StreamUsedTwice | |
| `Stream` | `unordered()` | StreamParallel, StreamUsedTwice | |
| `Stream` | `onClose(Runnable)` | StreamClose | |
| `Stream` | `close()` | StreamClose | |
| `Stream` | `spliterator()` | | gap: `spliterator` is not allowed in tests |
| `Stream` | `gather(Gatherer)` | | gap: `gather` is not allowed in tests |
| `Stream.Builder` | `accept(T)` | StreamBuilders | |
| `Stream.Builder` | `add(T)` | StreamSources, StreamBuilders | |
| `Stream.Builder` | `build()` | StreamSources, StreamBuilders | |
| `Stream.Builder` | `andThen(Consumer)` (from `Consumer`) | StreamBuilders | |
| `IntStream` | `empty()` | IntStreamBasics | |
| `IntStream` | `of(int)` | IntStreamBasics | |
| `IntStream` | `of(int...)` | IntStreamBasics | |
| `IntStream` | `iterate(int,IntUnaryOperator)` | IntStreamBasics | |
| `IntStream` | `iterate(int,IntPredicate,IntUnaryOperator)` | IntStreamBasics | |
| `IntStream` | `generate(IntSupplier)` | IntStreamBasics | |
| `IntStream` | `range(int,int)` | IntStreamBasics | |
| `IntStream` | `rangeClosed(int,int)` | IntStreamBasics | |
| `IntStream` | `concat(IntStream,IntStream)` | IntStreamBasics | |
| `IntStream` | `builder()` | IntStreamBasics, StreamBuilders | |
| `IntStream` | `filter(IntPredicate)` | IntStreamOps | |
| `IntStream` | `map(IntUnaryOperator)` | IntStreamOps | |
| `IntStream` | `mapToObj(IntFunction)` | IntStreamOps | |
| `IntStream` | `mapToLong(IntToLongFunction)` | IntStreamOps | |
| `IntStream` | `mapToDouble(IntToDoubleFunction)` | IntStreamOps | |
| `IntStream` | `flatMap(IntFunction)` | IntStreamOps | |
| `IntStream` | `mapMulti(IntStream.IntMapMultiConsumer)` | IntStreamOps | |
| `IntStream` | `distinct()` | IntStreamOps | |
| `IntStream` | `sorted()` | IntStreamOps | |
| `IntStream` | `peek(IntConsumer)` | IntStreamOps, OrderLazy | |
| `IntStream` | `limit(long)` | IntStreamOps | |
| `IntStream` | `skip(long)` | IntStreamOps, IntStreamBasics | |
| `IntStream` | `takeWhile(IntPredicate)` | IntStreamOps | |
| `IntStream` | `dropWhile(IntPredicate)` | IntStreamOps | |
| `IntStream` | `forEach(IntConsumer)` | IntStreamEnds, UncaughtForEach | |
| `IntStream` | `forEachOrdered(IntConsumer)` | IntStreamEnds | |
| `IntStream` | `toArray()` | IntStreamBasics | |
| `IntStream` | `reduce(IntBinaryOperator)` | IntStreamEnds | |
| `IntStream` | `reduce(int,IntBinaryOperator)` | IntStreamEnds | |
| `IntStream` | `collect(Supplier,ObjIntConsumer,BiConsumer)` | IntStreamEnds | |
| `IntStream` | `sum()` | IntStreamBasics | |
| `IntStream` | `min()` | IntStreamBasics | |
| `IntStream` | `max()` | IntStreamBasics | |
| `IntStream` | `count()` | IntStreamBasics | |
| `IntStream` | `average()` | IntStreamBasics | |
| `IntStream` | `summaryStatistics()` | IntStreamBasics | |
| `IntStream` | `anyMatch(IntPredicate)` | IntStreamEnds | |
| `IntStream` | `allMatch(IntPredicate)` | IntStreamEnds | |
| `IntStream` | `noneMatch(IntPredicate)` | IntStreamEnds | |
| `IntStream` | `findFirst()` | IntStreamEnds | |
| `IntStream` | `findAny()` | IntStreamEnds | |
| `IntStream` | `boxed()` | IntStreamBasics | |
| `IntStream` | `asLongStream()` | IntStreamBasics | |
| `IntStream` | `asDoubleStream()` | IntStreamBasics | |
| `IntStream` | `iterator()` | IntStreamEnds, PrimitiveIterators | |
| `IntStream` | `isParallel()` | IntStreamEnds | |
| `IntStream` | `sequential()` | IntStreamEnds | |
| `IntStream` | `parallel()` | IntStreamEnds | |
| `IntStream` | `unordered()` | IntStreamEnds | |
| `IntStream` | `onClose(Runnable)` | IntStreamEnds, StreamClose | |
| `IntStream` | `close()` | IntStreamEnds, StreamClose | |
| `IntStream` | `spliterator()` | | gap: `spliterator` is not allowed in tests |
| `IntStream.Builder` | `accept(int)` | StreamBuilders | |
| `IntStream.Builder` | `add(int)` | StreamBuilders, IntStreamBasics | |
| `IntStream.Builder` | `build()` | StreamBuilders, IntStreamBasics | |
| `IntStream.Builder` | `andThen(IntConsumer)` (from `IntConsumer`) | StreamBuilders | |
| `LongStream` | `empty()` | LongStreamBasics | |
| `LongStream` | `of(long)` | LongStreamBasics | |
| `LongStream` | `of(long...)` | LongStreamBasics | |
| `LongStream` | `iterate(long,LongUnaryOperator)` | LongStreamBasics | |
| `LongStream` | `iterate(long,LongPredicate,LongUnaryOperator)` | LongStreamBasics | |
| `LongStream` | `generate(LongSupplier)` | LongStreamBasics | |
| `LongStream` | `range(long,long)` | LongStreamBasics | |
| `LongStream` | `rangeClosed(long,long)` | LongStreamBasics | |
| `LongStream` | `concat(LongStream,LongStream)` | LongStreamBasics | |
| `LongStream` | `builder()` | LongStreamBasics, StreamBuilders | |
| `LongStream` | `filter(LongPredicate)` | LongStreamOps | |
| `LongStream` | `map(LongUnaryOperator)` | LongStreamOps | |
| `LongStream` | `mapToObj(LongFunction)` | LongStreamOps | |
| `LongStream` | `mapToInt(LongToIntFunction)` | LongStreamOps | |
| `LongStream` | `mapToDouble(LongToDoubleFunction)` | LongStreamOps | |
| `LongStream` | `flatMap(LongFunction)` | LongStreamOps | |
| `LongStream` | `mapMulti(LongStream.LongMapMultiConsumer)` | LongStreamOps | |
| `LongStream` | `distinct()` | LongStreamOps | |
| `LongStream` | `sorted()` | LongStreamOps | |
| `LongStream` | `peek(LongConsumer)` | LongStreamOps | |
| `LongStream` | `limit(long)` | LongStreamOps | |
| `LongStream` | `skip(long)` | LongStreamOps | |
| `LongStream` | `takeWhile(LongPredicate)` | LongStreamOps | |
| `LongStream` | `dropWhile(LongPredicate)` | LongStreamOps | |
| `LongStream` | `forEach(LongConsumer)` | LongStreamOps | |
| `LongStream` | `forEachOrdered(LongConsumer)` | LongStreamOps | |
| `LongStream` | `toArray()` | LongStreamBasics | |
| `LongStream` | `reduce(LongBinaryOperator)` | LongStreamOps | |
| `LongStream` | `reduce(long,LongBinaryOperator)` | LongStreamOps | |
| `LongStream` | `collect(Supplier,ObjLongConsumer,BiConsumer)` | LongStreamOps | |
| `LongStream` | `sum()` | LongStreamBasics | |
| `LongStream` | `min()` | LongStreamBasics | |
| `LongStream` | `max()` | LongStreamBasics | |
| `LongStream` | `count()` | LongStreamBasics | |
| `LongStream` | `average()` | LongStreamBasics | |
| `LongStream` | `summaryStatistics()` | LongStreamBasics | |
| `LongStream` | `anyMatch(LongPredicate)` | LongStreamOps | |
| `LongStream` | `allMatch(LongPredicate)` | LongStreamOps | |
| `LongStream` | `noneMatch(LongPredicate)` | LongStreamOps | |
| `LongStream` | `findFirst()` | LongStreamOps | |
| `LongStream` | `findAny()` | LongStreamOps | |
| `LongStream` | `boxed()` | LongStreamBasics | |
| `LongStream` | `asDoubleStream()` | LongStreamBasics | |
| `LongStream` | `iterator()` | LongStreamOps, PrimitiveIterators | |
| `LongStream` | `isParallel()` | LongStreamOps | |
| `LongStream` | `sequential()` | LongStreamOps | |
| `LongStream` | `parallel()` | LongStreamOps | |
| `LongStream` | `unordered()` | LongStreamOps | |
| `LongStream` | `onClose(Runnable)` | LongStreamOps, StreamClose | |
| `LongStream` | `close()` | LongStreamOps, StreamClose | |
| `LongStream` | `spliterator()` | | gap: `spliterator` is not allowed in tests |
| `LongStream.Builder` | `accept(long)` | StreamBuilders, LongStreamBasics | |
| `LongStream.Builder` | `add(long)` | StreamBuilders, LongStreamBasics | |
| `LongStream.Builder` | `build()` | StreamBuilders, LongStreamBasics | |
| `LongStream.Builder` | `andThen(LongConsumer)` (from `LongConsumer`) | StreamBuilders | |
| `DoubleStream` | `empty()` | DoubleStreamBasics | |
| `DoubleStream` | `of(double)` | DoubleStreamBasics | |
| `DoubleStream` | `of(double...)` | DoubleStreamBasics | |
| `DoubleStream` | `iterate(double,DoubleUnaryOperator)` | DoubleStreamBasics | |
| `DoubleStream` | `iterate(double,DoublePredicate,DoubleUnaryOperator)` | DoubleStreamBasics | |
| `DoubleStream` | `generate(DoubleSupplier)` | DoubleStreamBasics | |
| `DoubleStream` | `concat(DoubleStream,DoubleStream)` | DoubleStreamBasics | |
| `DoubleStream` | `builder()` | DoubleStreamBasics, StreamBuilders | |
| `DoubleStream` | `filter(DoublePredicate)` | DoubleStreamOps | |
| `DoubleStream` | `map(DoubleUnaryOperator)` | DoubleStreamOps | |
| `DoubleStream` | `mapToObj(DoubleFunction)` | DoubleStreamOps | |
| `DoubleStream` | `mapToInt(DoubleToIntFunction)` | DoubleStreamOps | |
| `DoubleStream` | `mapToLong(DoubleToLongFunction)` | DoubleStreamOps | |
| `DoubleStream` | `flatMap(DoubleFunction)` | DoubleStreamOps | |
| `DoubleStream` | `mapMulti(DoubleStream.DoubleMapMultiConsumer)` | DoubleStreamOps | |
| `DoubleStream` | `distinct()` | DoubleStreamOps | |
| `DoubleStream` | `sorted()` | DoubleStreamOps | |
| `DoubleStream` | `peek(DoubleConsumer)` | DoubleStreamOps | |
| `DoubleStream` | `limit(long)` | DoubleStreamOps | |
| `DoubleStream` | `skip(long)` | DoubleStreamOps | |
| `DoubleStream` | `takeWhile(DoublePredicate)` | DoubleStreamOps | |
| `DoubleStream` | `dropWhile(DoublePredicate)` | DoubleStreamOps | |
| `DoubleStream` | `forEach(DoubleConsumer)` | DoubleStreamOps | |
| `DoubleStream` | `forEachOrdered(DoubleConsumer)` | DoubleStreamOps | |
| `DoubleStream` | `toArray()` | DoubleStreamBasics | |
| `DoubleStream` | `reduce(DoubleBinaryOperator)` | DoubleStreamOps | |
| `DoubleStream` | `reduce(double,DoubleBinaryOperator)` | DoubleStreamOps | |
| `DoubleStream` | `collect(Supplier,ObjDoubleConsumer,BiConsumer)` | DoubleStreamOps | |
| `DoubleStream` | `sum()` | DoubleStreamBasics, DoubleSums | |
| `DoubleStream` | `min()` | DoubleStreamBasics, DoubleSums | |
| `DoubleStream` | `max()` | DoubleStreamBasics, DoubleSums | |
| `DoubleStream` | `count()` | DoubleStreamBasics | |
| `DoubleStream` | `average()` | DoubleStreamBasics, DoubleSums | |
| `DoubleStream` | `summaryStatistics()` | DoubleStreamBasics, DoubleSums | |
| `DoubleStream` | `anyMatch(DoublePredicate)` | DoubleStreamOps | |
| `DoubleStream` | `allMatch(DoublePredicate)` | DoubleStreamOps | |
| `DoubleStream` | `noneMatch(DoublePredicate)` | DoubleStreamOps | |
| `DoubleStream` | `findFirst()` | DoubleStreamOps | |
| `DoubleStream` | `findAny()` | DoubleStreamOps | |
| `DoubleStream` | `boxed()` | DoubleStreamBasics | |
| `DoubleStream` | `iterator()` | DoubleStreamOps, PrimitiveIterators | |
| `DoubleStream` | `isParallel()` | DoubleStreamOps | |
| `DoubleStream` | `sequential()` | DoubleStreamOps | |
| `DoubleStream` | `parallel()` | DoubleStreamOps | |
| `DoubleStream` | `unordered()` | DoubleStreamOps | |
| `DoubleStream` | `onClose(Runnable)` | DoubleStreamOps, StreamClose | |
| `DoubleStream` | `close()` | DoubleStreamOps, StreamClose | |
| `DoubleStream` | `spliterator()` | | gap: `spliterator` is not allowed in tests |
| `DoubleStream.Builder` | `accept(double)` | StreamBuilders, DoubleStreamBasics | |
| `DoubleStream.Builder` | `add(double)` | StreamBuilders, DoubleStreamBasics | |
| `DoubleStream.Builder` | `build()` | StreamBuilders, DoubleStreamBasics | |
| `DoubleStream.Builder` | `andThen(DoubleConsumer)` (from `DoubleConsumer`) | StreamBuilders | |
| `Collectors` | `toCollection(Supplier)` | CollectorsBasics, CollectorsNested, CollectorsPartitioning | |
| `Collectors` | `toList()` | CollectorsBasics | |
| `Collectors` | `toUnmodifiableList()` | CollectorsUnmodifiable | |
| `Collectors` | `toSet()` | CollectorsBasics | |
| `Collectors` | `toUnmodifiableSet()` | CollectorsUnmodifiable | |
| `Collectors` | `toMap(Function,Function)` | CollectorsToMap | |
| `Collectors` | `toMap(Function,Function,BinaryOperator)` | CollectorsToMap | |
| `Collectors` | `toMap(Function,Function,BinaryOperator,Supplier)` | CollectorsToMap | |
| `Collectors` | `toUnmodifiableMap(Function,Function)` | CollectorsUnmodifiable | |
| `Collectors` | `toUnmodifiableMap(Function,Function,BinaryOperator)` | CollectorsUnmodifiable | |
| `Collectors` | `joining()` | CollectorsBasics | |
| `Collectors` | `joining(CharSequence)` | CollectorsBasics | |
| `Collectors` | `joining(CharSequence,CharSequence,CharSequence)` | CollectorsBasics | |
| `Collectors` | `mapping(Function,Collector)` | CollectorsNested | |
| `Collectors` | `flatMapping(Function,Collector)` | CollectorsNested | |
| `Collectors` | `filtering(Predicate,Collector)` | CollectorsNested | |
| `Collectors` | `collectingAndThen(Collector,Function)` | CollectorsNested | |
| `Collectors` | `counting()` | CollectorsBasics | |
| `Collectors` | `minBy(Comparator)` | CollectorsBasics | |
| `Collectors` | `maxBy(Comparator)` | CollectorsBasics | |
| `Collectors` | `summingInt(ToIntFunction)` | CollectorsNumbers | |
| `Collectors` | `summingLong(ToLongFunction)` | CollectorsNumbers | |
| `Collectors` | `summingDouble(ToDoubleFunction)` | CollectorsNumbers | |
| `Collectors` | `averagingInt(ToIntFunction)` | CollectorsNumbers | |
| `Collectors` | `averagingLong(ToLongFunction)` | CollectorsNumbers | |
| `Collectors` | `averagingDouble(ToDoubleFunction)` | CollectorsNumbers | |
| `Collectors` | `summarizingInt(ToIntFunction)` | CollectorsNumbers | |
| `Collectors` | `summarizingLong(ToLongFunction)` | CollectorsNumbers | |
| `Collectors` | `summarizingDouble(ToDoubleFunction)` | CollectorsNumbers | |
| `Collectors` | `reducing(BinaryOperator)` | CollectorsBasics | |
| `Collectors` | `reducing(T,BinaryOperator)` | CollectorsBasics | |
| `Collectors` | `reducing(U,Function,BinaryOperator)` | CollectorsBasics | |
| `Collectors` | `teeing(Collector,Collector,BiFunction)` | CollectorsNested | |
| `Collectors` | `groupingBy(Function)` | CollectorsGrouping | |
| `Collectors` | `groupingBy(Function,Collector)` | CollectorsGrouping | |
| `Collectors` | `groupingBy(Function,Supplier,Collector)` | CollectorsGrouping | |
| `Collectors` | `partitioningBy(Predicate)` | CollectorsPartitioning | |
| `Collectors` | `partitioningBy(Predicate,Collector)` | CollectorsPartitioning | |
| `Collectors` | `groupingByConcurrent(Function)` | | gap: concurrent collectors are not allowed in tests |
| `Collectors` | `groupingByConcurrent(Function,Collector)` | | gap: concurrent collectors are not allowed in tests |
| `Collectors` | `groupingByConcurrent(Function,Supplier,Collector)` | | gap: concurrent collectors are not allowed in tests |
| `Collectors` | `toConcurrentMap(Function,Function)` | | gap: concurrent collectors are not allowed in tests |
| `Collectors` | `toConcurrentMap(Function,Function,BinaryOperator)` | | gap: concurrent collectors are not allowed in tests |
| `Collectors` | `toConcurrentMap(Function,Function,BinaryOperator,Supplier)` | | gap: concurrent collectors are not allowed in tests |
| `Collector` | `of(Supplier,BiConsumer,BinaryOperator)` | CollectorOf | |
| `Collector` | `of(Supplier,BiConsumer,BinaryOperator,Characteristics...)` | | gap: characteristics are not tested |
| `Collector` | `supplier()` | CollectorOf | |
| `Collector` | `accumulator()` | CollectorOf | |
| `Collector` | `combiner()` | CollectorOf | |
| `Collector` | `finisher()` | CollectorOf | |
| `Collector` | `characteristics()` | | gap: characteristics are not tested |
| `Optional` | `empty()` | OptionalBasics, OptionalFailures | |
| `Optional` | `of(T)` | OptionalBasics | |
| `Optional` | `ofNullable(T)` | OptionalBasics | |
| `Optional` | `get()` | OptionalBasics, OptionalFailures | |
| `Optional` | `isPresent()` | OptionalBasics | |
| `Optional` | `isEmpty()` | OptionalBasics | |
| `Optional` | `ifPresent(Consumer)` | OptionalBasics | |
| `Optional` | `ifPresentOrElse(Consumer,Runnable)` | OptionalBasics | |
| `Optional` | `filter(Predicate)` | OptionalBasics | |
| `Optional` | `map(Function)` | OptionalBasics | |
| `Optional` | `flatMap(Function)` | OptionalBasics | |
| `Optional` | `or(Supplier)` | OptionalBasics | |
| `Optional` | `stream()` | OptionalBasics | |
| `Optional` | `orElse(T)` | OptionalBasics | |
| `Optional` | `orElseGet(Supplier)` | OptionalBasics | |
| `Optional` | `orElseThrow()` | OptionalBasics, OptionalFailures | |
| `Optional` | `orElseThrow(Supplier)` | OptionalBasics, OptionalFailures | |
| `Optional` | `equals(Object)` | OptionalBasics | |
| `Optional` | `hashCode()` | OptionalBasics | |
| `Optional` | `toString()` | OptionalBasics | |
| `OptionalInt` | `empty()` | OptionalPrimitives | |
| `OptionalInt` | `of(int)` | OptionalPrimitives | |
| `OptionalInt` | `getAsInt()` | OptionalPrimitives, OptionalFailures | |
| `OptionalInt` | `isPresent()` | OptionalPrimitives | |
| `OptionalInt` | `isEmpty()` | OptionalPrimitives | |
| `OptionalInt` | `ifPresent(IntConsumer)` | OptionalPrimitives | |
| `OptionalInt` | `ifPresentOrElse(IntConsumer,Runnable)` | OptionalPrimitives | |
| `OptionalInt` | `orElse(int)` | OptionalPrimitives | |
| `OptionalInt` | `orElseGet(IntSupplier)` | OptionalPrimitives, OptionalFailures | |
| `OptionalInt` | `orElseThrow()` | OptionalPrimitives, OptionalFailures | |
| `OptionalInt` | `orElseThrow(Supplier)` | OptionalPrimitives, OptionalFailures | |
| `OptionalInt` | `stream()` | OptionalPrimitives | |
| `OptionalInt` | `equals(Object)` | OptionalPrimitives | |
| `OptionalInt` | `hashCode()` | OptionalPrimitives | |
| `OptionalInt` | `toString()` | OptionalPrimitives | |
| `OptionalLong` | `empty()` | OptionalPrimitives | |
| `OptionalLong` | `of(long)` | OptionalPrimitives | |
| `OptionalLong` | `getAsLong()` | OptionalPrimitives, OptionalFailures | |
| `OptionalLong` | `isPresent()` | OptionalPrimitives | |
| `OptionalLong` | `isEmpty()` | OptionalPrimitives | |
| `OptionalLong` | `ifPresent(LongConsumer)` | OptionalPrimitives | |
| `OptionalLong` | `ifPresentOrElse(LongConsumer,Runnable)` | OptionalPrimitives | |
| `OptionalLong` | `orElse(long)` | OptionalPrimitives | |
| `OptionalLong` | `orElseGet(LongSupplier)` | OptionalPrimitives, OptionalFailures | |
| `OptionalLong` | `orElseThrow()` | OptionalPrimitives, OptionalFailures | |
| `OptionalLong` | `orElseThrow(Supplier)` | OptionalPrimitives, OptionalFailures | |
| `OptionalLong` | `stream()` | OptionalPrimitives | |
| `OptionalLong` | `equals(Object)` | OptionalPrimitives | |
| `OptionalLong` | `hashCode()` | OptionalPrimitives | |
| `OptionalLong` | `toString()` | OptionalPrimitives | |
| `OptionalDouble` | `empty()` | OptionalPrimitives | |
| `OptionalDouble` | `of(double)` | OptionalPrimitives | |
| `OptionalDouble` | `getAsDouble()` | OptionalPrimitives, OptionalFailures | |
| `OptionalDouble` | `isPresent()` | OptionalPrimitives | |
| `OptionalDouble` | `isEmpty()` | OptionalPrimitives | |
| `OptionalDouble` | `ifPresent(DoubleConsumer)` | OptionalPrimitives | |
| `OptionalDouble` | `ifPresentOrElse(DoubleConsumer,Runnable)` | OptionalPrimitives | |
| `OptionalDouble` | `orElse(double)` | OptionalPrimitives | |
| `OptionalDouble` | `orElseGet(DoubleSupplier)` | OptionalPrimitives, OptionalFailures | |
| `OptionalDouble` | `orElseThrow()` | OptionalPrimitives, OptionalFailures | |
| `OptionalDouble` | `orElseThrow(Supplier)` | OptionalPrimitives, OptionalFailures | |
| `OptionalDouble` | `stream()` | OptionalPrimitives | |
| `OptionalDouble` | `equals(Object)` | OptionalPrimitives | |
| `OptionalDouble` | `hashCode()` | OptionalPrimitives | |
| `OptionalDouble` | `toString()` | OptionalPrimitives | |
| `IntSummaryStatistics` | `IntSummaryStatistics()` | SummaryStatistics | |
| `IntSummaryStatistics` | `IntSummaryStatistics(long,int,int,long)` | SummaryStatistics | |
| `IntSummaryStatistics` | `accept(int)` | SummaryStatistics | |
| `IntSummaryStatistics` | `combine(IntSummaryStatistics)` | SummaryStatistics | |
| `IntSummaryStatistics` | `getCount()` | SummaryStatistics | |
| `IntSummaryStatistics` | `getSum()` | SummaryStatistics | |
| `IntSummaryStatistics` | `getMin()` | SummaryStatistics | |
| `IntSummaryStatistics` | `getMax()` | SummaryStatistics | |
| `IntSummaryStatistics` | `getAverage()` | SummaryStatistics | |
| `IntSummaryStatistics` | `toString()` | SummaryStatistics | |
| `IntSummaryStatistics` | `equals(Object)`, `hashCode()` (from `Object`) | SummaryStatistics | |
| `IntSummaryStatistics` | `andThen(IntConsumer)` (from `IntConsumer`) | SummaryStatistics | |
| `LongSummaryStatistics` | `LongSummaryStatistics()` | SummaryStatistics | |
| `LongSummaryStatistics` | `LongSummaryStatistics(long,long,long,long)` | SummaryStatistics | |
| `LongSummaryStatistics` | `accept(long)` | SummaryStatistics | |
| `LongSummaryStatistics` | `combine(LongSummaryStatistics)` | SummaryStatistics | |
| `LongSummaryStatistics` | `getCount()` | SummaryStatistics | |
| `LongSummaryStatistics` | `getSum()` | SummaryStatistics | |
| `LongSummaryStatistics` | `getMin()` | SummaryStatistics | |
| `LongSummaryStatistics` | `getMax()` | SummaryStatistics | |
| `LongSummaryStatistics` | `getAverage()` | SummaryStatistics | |
| `LongSummaryStatistics` | `toString()` | SummaryStatistics | |
| `LongSummaryStatistics` | `equals(Object)`, `hashCode()` (from `Object`) | SummaryStatistics | |
| `LongSummaryStatistics` | `andThen(LongConsumer)` (from `LongConsumer`) | SummaryStatistics | |
| `LongSummaryStatistics` | `andThen(IntConsumer)` (from `IntConsumer`) | SummaryStatistics | |
| `DoubleSummaryStatistics` | `DoubleSummaryStatistics()` | SummaryStatistics | |
| `DoubleSummaryStatistics` | `DoubleSummaryStatistics(long,double,double,double)` | SummaryStatistics | |
| `DoubleSummaryStatistics` | `accept(double)` | SummaryStatistics | |
| `DoubleSummaryStatistics` | `combine(DoubleSummaryStatistics)` | SummaryStatistics | |
| `DoubleSummaryStatistics` | `getCount()` | SummaryStatistics | |
| `DoubleSummaryStatistics` | `getSum()` | SummaryStatistics | |
| `DoubleSummaryStatistics` | `getMin()` | SummaryStatistics | |
| `DoubleSummaryStatistics` | `getMax()` | SummaryStatistics | |
| `DoubleSummaryStatistics` | `getAverage()` | SummaryStatistics | |
| `DoubleSummaryStatistics` | `toString()` | SummaryStatistics | |
| `DoubleSummaryStatistics` | `equals(Object)`, `hashCode()` (from `Object`) | SummaryStatistics | |
| `DoubleSummaryStatistics` | `andThen(DoubleConsumer)` (from `DoubleConsumer`) | SummaryStatistics | |
| `PrimitiveIterator.OfInt` | `nextInt()` | PrimitiveIterators | |
| `PrimitiveIterator.OfInt` | `next()` | PrimitiveIterators | |
| `PrimitiveIterator.OfInt` | `hasNext()` | PrimitiveIterators | |
| `PrimitiveIterator.OfInt` | `forEachRemaining(IntConsumer)` | PrimitiveIterators | |
| `PrimitiveIterator.OfInt` | `forEachRemaining(Consumer)` | PrimitiveIterators | |
| `PrimitiveIterator.OfInt` | `remove()` | PrimitiveIterators | |
| `PrimitiveIterator.OfLong` | `nextLong()` | PrimitiveIterators | |
| `PrimitiveIterator.OfLong` | `next()` | PrimitiveIterators | |
| `PrimitiveIterator.OfLong` | `hasNext()` | PrimitiveIterators | |
| `PrimitiveIterator.OfLong` | `forEachRemaining(LongConsumer)` | PrimitiveIterators | |
| `PrimitiveIterator.OfLong` | `forEachRemaining(Consumer)` | PrimitiveIterators | |
| `PrimitiveIterator.OfLong` | `remove()` | PrimitiveIterators | |
| `PrimitiveIterator.OfDouble` | `nextDouble()` | PrimitiveIterators | |
| `PrimitiveIterator.OfDouble` | `next()` | PrimitiveIterators | |
| `PrimitiveIterator.OfDouble` | `hasNext()` | PrimitiveIterators | |
| `PrimitiveIterator.OfDouble` | `forEachRemaining(DoubleConsumer)` | PrimitiveIterators | |
| `PrimitiveIterator.OfDouble` | `forEachRemaining(Consumer)` | PrimitiveIterators | |
| `PrimitiveIterator.OfDouble` | `remove()` | PrimitiveIterators | |
| `Collection` | `stream()` | Sources | |
| `Collection` | `parallelStream()` | Sources, StreamParallel | |
| `Arrays` | `stream(T[])` | Sources | |
| `Arrays` | `stream(T[],int,int)` | Sources | |
| `Arrays` | `stream(int[])` | Sources | |
| `Arrays` | `stream(int[],int,int)` | Sources | |
| `Arrays` | `stream(long[])` | Sources | |
| `Arrays` | `stream(long[],int,int)` | Sources | |
| `Arrays` | `stream(double[])` | Sources | |
| `Arrays` | `stream(double[],int,int)` | Sources | |
| `String` | `chars()` | StringStreams, OrderLazy | |
| `String` | `lines()` | StringStreams | |
| `Map` | `entrySet().stream()` | Sources | |
| `Map` | `keySet().stream()` | Sources, ListChanges | |
| `Map` | `values().stream()` | Sources | |

`Source` also covers `Optional.stream`, `OptionalInt.stream`, `OptionalLong.stream`, `OptionalDouble.stream`, `Stream.of`, `Stream.iterate`, `Stream.generate`, `Stream.concat`, `Stream.ofNullable`, `Stream.builder`, `IntStream.range` and `IntStream.rangeClosed`; those are listed under their classes above. `String.codePoints()` is not in the requested set of sources and has no test.

## Order of calls and skipped steps

| Rule | Tests |
|---|---|
| A sized source and size-preserving steps can be counted without running `peek`, `map`, `sorted`, `limit`, `skip` or `boxed`; this holds for ranges, concat of sized streams, `HashSet`, `TreeMap` entries and `chars`. | OrderLazy |
| `filter`, `distinct`, `flatMap`, `iterate` and a sorted stream built from an unsized source do run their upstream steps for `count`. | OrderLazy |
| `sorted()` is lazy: building it does not compare; a terminal operation with `limit`, `peek` or `findFirst` buffers all upstream elements before any downstream step; a sorted iterator consumes all input on its first `next()`. | OrderShortCircuit, OrderSortedTrace |
| `sorted(Comparator)` calls the comparator during the terminal operation, including for `findFirst`; `min`/`max` call the comparator with the running result as the first argument and each next element as the second. | OrderShortCircuit, OrderSortedTrace |
| `limit(n)` stops upstream after n elements reach it and `limit(0)` pulls nothing; `skip(n)` pulls and drops n elements before passing any; `skip` after `sorted` only peeks the kept tail. | OrderShortCircuit, OrderSortedTrace |
| `filter` sees every element; `limit` after `filter` stops pulling once enough matches arrive; `skip(1).limit(2)` pulls only the prefix it needs. | OrderShortCircuit |
| `peek` runs only for elements reaching it: peek before `skip` sees dropped elements, peek after `skip` does not, and `count()` on a sized stream skips peek. | OrderSortedTrace, OrderLazy |
| `distinct` keeps the first occurrence and sends each distinct element downstream once; `sorted` before or after `distinct` decides whether downstream sees sorted unique elements; a second `sorted` stays lazy until the terminal. | OrderShortCircuit, OrderLazy |
| `flatMap` calls its mapper per outer element; inner streams are consumed lazily and cancelled at `limit`; a mapper returning null contributes nothing; an inner sorted stream is consumed before the next outer element is requested. | OrderShortCircuit, StreamTransform, StreamClose |
| `mapMulti` emits accepted values in call order; `limit` stops the stream after enough outputs, without stopping the current mapper call before its next accept. | OrderShortCircuit, StreamTransform |
| `takeWhile` tests until the first false and stops; `dropWhile` tests past the leading false and passes the rest without testing them; on a sorted stream both see sorted order. | OrderShortCircuit |
| `concat` consumes the first stream before the second; `limit` and `findFirst` may never touch the second; sorted inputs are consumed when needed; `count` of sized concat skips upstream. | OrderShortCircuit, OrderLazy |
| One-argument `iterate` is infinite and `limit` pulls the seed and each next value in turn; three-argument `iterate` tests the predicate before each element and computes the next after yielding. | OrderShortCircuit, OrderLazy |
| `generate` calls the supplier only as needed; `filter` and `skip` pull extra generated values before `limit` is satisfied. | OrderShortCircuit |
| Short-circuit ends stop as soon as the result is known: `anyMatch`, `allMatch` and `noneMatch` stop at the decisive element; `findFirst` stops at the first match, including across `flatMap` and `concat`. | OrderShortCircuit, StreamEnds |
| `iterator()` pulls lazily; `hasNext()` does not advance and repeated calls do not repeat upstream work; `map` runs on `next()`; a flatMap iterator prepares one inner stream at a time; a sorted iterator reads all input on the first `next()`; `next()` past the end throws `NoSuchElementException`. | OrderSortedTrace, PrimitiveIterators |
| A terminal operation does not close a stream; `close()` runs handlers in registration order once (a second close does nothing), suppresses later handler exceptions, and closes flatMap inner streams when exhausted or cancelled; `onClose` after close throws. | StreamClose |
| A stream can be used once: a second intermediate or terminal operation, a second `iterator()`, `concat` with a used stream, or use after close throws `IllegalStateException` with message `stream has already been operated upon or closed`; invalid `map(null)`, `limit(-1)` and `skip(-2)` fail immediately but leave the stream usable; `sequential`, `parallel`, `isParallel` and `unordered` after a terminal do not throw. | StreamUsedTwice |
| Null elements pass through `toList` and `map`, but `findFirst`, `findAny`, `max` and `reduce` throw `NullPointerException` when a null is selected or combined; a flatMap mapper returning null contributes nothing; null function arguments throw `NullPointerException`. | StreamNulls, StreamTransform, StreamUsedTwice |
| Changes to a list before the terminal operation are visible to a lazy stream; adding or removing during traversal throws `ConcurrentModificationException` after the elements already visited; the list from `toList()` rejects every mutation with `UnsupportedOperationException`. | ListChanges, ToToListImmutable |
| `toArray(IntFunction)` asks for the array before traversal on a sized stream and after traversal with the actual size on an unsized or filtered stream; a too-small sized array throws `IllegalStateException`, a wrong component type throws `ArrayStoreException`, and an oversized array for an unsized stream is returned with trailing nulls. | ToArrayVariants |
| `parallelStream()` and `parallel()` set `isParallel()` true, `sequential()` sets it false, and `unordered()` keeps parallel; ordered operations (`toList`, `collect`, `forEachOrdered`, `findFirst`, `skip`, `limit`) keep encounter order; close handlers run on `close()`. | StreamParallel |
| Optional mapping and filtering stop on empty without calling the function; `or` and `orElseGet` suppliers are called only when the Optional is empty; `get` and `orElseThrow` of an empty Optional throw `NoSuchElementException` with message `No value present`. | OptionalBasics, OptionalPrimitives, OptionalFailures |
| `teeing` feeds one stream to two collectors and merges both results; `collectingAndThen` applies its function after collection; `groupingBy` with a `TreeMap` or `LinkedHashMap` supplier determines the map type and order; `partitioningBy` has both keys even for an empty stream; `filtering` inside `groupingBy` keeps a key whose list becomes empty. | CollectorsNested, CollectorsGrouping, CollectorsPartitioning |
| `Collector.of` with three arguments uses the container itself as the result; its supplier runs once for a sequential collect, including an empty stream; `combiner` merges two containers and `finisher` returns the container. | CollectorOf |
| `toMap` without a merge function throws `IllegalStateException` with message `Duplicate key <key> (attempted merging values <a> and <b>)` for duplicate keys and `NullPointerException` for a null value; a merge function handles duplicates but a null value still throws; unmodifiable collectors reject mutation with `UnsupportedOperationException` and null keys, values or elements with `NullPointerException`. | CollectorsToMap, CollectorsUnmodifiable |
| Double stream sums use compensated addition: ten `0.1` values sum to `1.0` while a plain loop gives `0.9999999999999999`; `1e16, 1, 1, -1e16` sums to `2.0` while a plain loop gives `0.0`; infinities of both signs give `NaN`; `NaN` propagates through sum, average, min, max and summary statistics. | DoubleSums |
| A `Bad*` program with a compile error is rejected with one error of the intended kind. | BadStreamToListType, BadMapToIntString, BadMissingCollector, BadForEachChange, BadCheckedInLambda, BadOptionalGetType, BadCollectorResultType, BadIntStreamArrayType |
| An uncaught exception thrown inside a stream function ends the program with that exception and its stack trace on stderr. | UncaughtFilter, UncaughtMap, UncaughtComparator, UncaughtForEach, UncaughtReduce |
