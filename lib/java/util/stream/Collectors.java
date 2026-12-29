package java.util.stream;
// Collectors: containers for the ends of streams.
public final class Collectors {
    private Collectors() { }
    static final class K extends Kahan { long count; } // Kahan's sum and a count.
    static final class Opt { Object value; boolean some; } // A value that may be absent.
    static final class Pair { Object a, b; Pair(Object a, Object b) { this.a = a; this.b = b; } } // Two containers, for teeing.
    // partitioningBy's result: always both keys, and no changes.
    static final class Halves<D> extends AbstractMap<Boolean, D> {
        final Object yes, no;

        Halves(Object yes, Object no) {
            this.yes = yes;
            this.no = no;
        }
        public boolean containsKey(Object k) {
            return k instanceof Boolean;
        }
        public D get(Object k) {
            return (D) (Boolean.TRUE.equals(k) ? yes : Boolean.FALSE.equals(k) ? no : null);
        }
        public Set<Map.Entry<Boolean, D>> entrySet() {
            return new Both<D>(this);
        }
    }
    static final class Both<D> extends AbstractSet<Map.Entry<Boolean, D>> {
        final Halves<D> map;

        Both(Halves<D> map) {
            this.map = map;
        }
        public int size() {
            return 2;
        }
        public Iterator<Map.Entry<Boolean, D>> iterator() {
            Map.Entry<Boolean, D> no = new AbstractMap.SimpleImmutableEntry<Boolean, D>(Boolean.FALSE, (D) map.no);
            Map.Entry<Boolean, D> yes = new AbstractMap.SimpleImmutableEntry<Boolean, D>(Boolean.TRUE, (D) map.yes);
            return List.of(no, yes).iterator();
        }
    }
    static Collector.Characteristics[] chars(Set<Collector.Characteristics> s) { return s.toArray(new Collector.Characteristics[0]); }
    static Object duplicate(Object k, Object a, Object b) { throw new IllegalStateException("Duplicate key " + k + " (attempted merging values " + a + " and " + b + ")"); }
    static Collector collect(Supplier<Object> s, BiConsumer<Object, Object> a, BinaryOperator<Object> c, Function<Object, Object> f, Collector.Characteristics... more) { return new CollectorImpl<Object, Object, Object>(s, a, c, f, more); }
    static Function<Object, Object> fn(Function f) { return (Function<Object, Object>) (Object) f; }
    static BiConsumer<Object, Object> bc(BiConsumer c) { return (BiConsumer<Object, Object>) (Object) c; }
    static BinaryOperator<Object> op(BinaryOperator o) { return (BinaryOperator<Object>) (Object) o; }
    static Supplier<Object> sup(Supplier s) { return (Supplier<Object>) (Object) s; }
    static Predicate<Object> pred(Predicate p) { return (Predicate<Object>) (Object) p; }
    public static <T> Collector<T, ?, List<T>> toList() {
        return (Collector<T, ?, List<T>>) (Collector) collect(() -> new ArrayList<Object>(), (a, t) -> { ((List) a).add(t); }, (a, b) -> { ((List) a).addAll((List) b); return a; }, null);
    }
    public static <T> Collector<T, ?, List<T>> toUnmodifiableList() {
        return (Collector<T, ?, List<T>>) (Collector) collect(() -> new ArrayList<Object>(), (a, t) -> { ((List) a).add(t); }, (a, b) -> { ((List) a).addAll((List) b); return a; }, a -> List.of(((List) a).toArray()));
    }
    public static <T> Collector<T, ?, Set<T>> toSet() {
        return (Collector<T, ?, Set<T>>) (Collector) collect(() -> new HashSet<Object>(), (a, t) -> { ((Set) a).add(t); }, (a, b) -> { ((Set) a).addAll((Set) b); return a; }, null, Collector.Characteristics.UNORDERED);
    }
    public static <T> Collector<T, ?, Set<T>> toUnmodifiableSet() {
        return (Collector<T, ?, Set<T>>) (Collector) collect(() -> new HashSet<Object>(), (a, t) -> { ((Set) a).add(t); }, (a, b) -> { ((Set) a).addAll((Set) b); return a; }, a -> Set.of(((Set) a).toArray()), Collector.Characteristics.UNORDERED);
    }
    public static <T, C extends Collection<T>> Collector<T, ?, C> toCollection(Supplier<C> collectionFactory) {
        Supplier<Object> f = sup(collectionFactory);
        return (Collector<T, ?, C>) (Collector) collect(() -> f.get(), (a, t) -> { ((Collection) a).add(t); }, (a, b) -> { ((Collection) a).addAll((Collection) b); return a; }, null);
    }
    public static <T, K, U> Collector<T, ?, Map<K, U>> toMap(Function<? super T, ? extends K> km, Function<? super T, ? extends U> vm) {
        Function<Object, Object> keyMapper = fn(km), valueMapper = fn(vm);
        return (Collector<T, ?, Map<K, U>>) (Collector) collect(() -> new HashMap<Object, Object>(), (m, t) -> {
            Object k = keyMapper.apply(t);
            Object v = valueMapper.apply(t);
            Objects.requireNonNull(v);
            Object old = ((Map) m).putIfAbsent(k, v);
            if (old != null) duplicate(k, old, v);
        }, (a, b) -> {
            for (Object o : ((Map) b).entrySet()) {
                Map.Entry e = (Map.Entry) o;
                Object old = ((Map) a).putIfAbsent(e.getKey(), e.getValue());
                if (old != null) duplicate(e.getKey(), old, e.getValue());
            }
            return a;
        }, null);
    }
    public static <T, K, U> Collector<T, ?, Map<K, U>> toMap(Function<? super T, ? extends K> keyMapper, Function<? super T, ? extends U> valueMapper, BinaryOperator<U> mergeFunction) {
        return toMap(keyMapper, valueMapper, mergeFunction, () -> new HashMap<K, U>());
    }
    public static <T, K, U, M extends Map<K, U>> Collector<T, ?, M> toMap(Function<? super T, ? extends K> km, Function<? super T, ? extends U> vm, BinaryOperator<U> mergeFunction, Supplier<M> mapFactory) {
        Function<Object, Object> keyMapper = fn(km), valueMapper = fn(vm);
        Supplier<Object> maps = sup(mapFactory);
        BiFunction<Object, Object, Object> merge = (BiFunction<Object, Object, Object>) (Object) mergeFunction;
        return (Collector<T, ?, M>) (Collector) collect(() -> maps.get(), (m, t) -> { ((Map) m).merge(keyMapper.apply(t), valueMapper.apply(t), merge); }, (a, b) -> {
            for (Object o : ((Map) b).entrySet()) {
                Map.Entry e = (Map.Entry) o;
                ((Map) a).merge(e.getKey(), e.getValue(), merge);
            }
            return a;
        }, null);
    }
    public static <T, K, U> Collector<T, ?, Map<K, U>> toUnmodifiableMap(Function<? super T, ? extends K> keyMapper, Function<? super T, ? extends U> valueMapper) {
        Objects.requireNonNull(keyMapper, "keyMapper");
        Objects.requireNonNull(valueMapper, "valueMapper");
        return collectingAndThen(Collectors.<T, K, U>toMap(keyMapper, valueMapper), m -> Map.copyOf(m));
    }
    public static <T, K, U> Collector<T, ?, Map<K, U>> toUnmodifiableMap(Function<? super T, ? extends K> keyMapper, Function<? super T, ? extends U> valueMapper, BinaryOperator<U> mergeFunction) {
        Objects.requireNonNull(keyMapper, "keyMapper");
        Objects.requireNonNull(valueMapper, "valueMapper");
        Objects.requireNonNull(mergeFunction, "mergeFunction");
        return collectingAndThen(Collectors.<T, K, U>toMap(keyMapper, valueMapper, mergeFunction), m -> Map.copyOf(m));
    }
    public static Collector<CharSequence, ?, String> joining() {
        return (Collector<CharSequence, ?, String>) (Collector) collect(() -> new StringBuilder(), (a, t) -> { ((StringBuilder) a).append((CharSequence) t); }, (a, b) -> ((StringBuilder) a).append((CharSequence) b), a -> ((StringBuilder) a).toString());
    }
    public static Collector<CharSequence, ?, String> joining(CharSequence delimiter) {
        return (Collector<CharSequence, ?, String>) (Collector) collect(() -> new StringJoiner(delimiter), (a, t) -> { ((StringJoiner) a).add((CharSequence) t); }, (a, b) -> ((StringJoiner) a).merge((StringJoiner) b), a -> ((StringJoiner) a).toString());
    }
    public static Collector<CharSequence, ?, String> joining(CharSequence delimiter, CharSequence prefix, CharSequence suffix) {
        return (Collector<CharSequence, ?, String>) (Collector) collect(() -> new StringJoiner(delimiter, prefix, suffix), (a, t) -> { ((StringJoiner) a).add((CharSequence) t); }, (a, b) -> ((StringJoiner) a).merge((StringJoiner) b), a -> ((StringJoiner) a).toString());
    }
    public static <T, U, A, R> Collector<T, ?, R> mapping(Function<? super T, ? extends U> f, Collector<? super U, A, R> downstream) {
        BiConsumer<Object, Object> da = bc(downstream.accumulator());
        Collector down = downstream;
        Supplier<Object> ds = sup(down.supplier());
        BinaryOperator<Object> dc = op(down.combiner());
        Function<Object, Object> df = fn(down.finisher());
        Set<Collector.Characteristics> ch = down.characteristics();
        boolean same = ch.contains(Collector.Characteristics.IDENTITY_FINISH);
        Function<Object, Object> mapper = fn(f);
        return (Collector<T, ?, R>) (Collector) collect(ds, (a, t) -> { da.accept(a, mapper.apply(t)); }, dc, same ? null : df, chars(ch));
    }
    public static <T, A, R> Collector<T, ?, R> filtering(Predicate<? super T> p, Collector<? super T, A, R> downstream) {
        BiConsumer<Object, Object> da = bc(downstream.accumulator());
        Collector down = downstream;
        Supplier<Object> ds = sup(down.supplier());
        BinaryOperator<Object> dc = op(down.combiner());
        Function<Object, Object> df = fn(down.finisher());
        Set<Collector.Characteristics> ch = down.characteristics();
        boolean same = ch.contains(Collector.Characteristics.IDENTITY_FINISH);
        Predicate<Object> predicate = pred(p);
        return (Collector<T, ?, R>) (Collector) collect(ds, (a, t) -> { if (predicate.test(t)) da.accept(a, t); }, dc, same ? null : df, chars(ch));
    }
    public static <T, U, A, R> Collector<T, ?, R> flatMapping(Function<? super T, ? extends Stream<? extends U>> f, Collector<? super U, A, R> downstream) {
        BiConsumer<Object, Object> da = bc(downstream.accumulator());
        Collector down = downstream;
        Supplier<Object> ds = sup(down.supplier());
        BinaryOperator<Object> dc = op(down.combiner());
        Function<Object, Object> df = fn(down.finisher());
        Set<Collector.Characteristics> ch = down.characteristics();
        boolean same = ch.contains(Collector.Characteristics.IDENTITY_FINISH);
        Function<Object, Object> mapper = fn(f);
        return (Collector<T, ?, R>) (Collector) collect(ds, (a, t) -> {
            Stream s = (Stream) mapper.apply(t);
            if (s == null) return;
            try {
                ((Stream) s.sequential()).forEach(x -> da.accept(a, x));
            } catch (Throwable e) {
                try {
                    s.close();
                } catch (Throwable u) {
                    if (e != u) e.addSuppressed(u);
                }
                throw e;
            }
            s.close();
        }, dc, same ? null : df, chars(ch));
    }
    public static <T, A, R, RR> Collector<T, A, RR> collectingAndThen(Collector<T, A, R> downstream, Function<R, RR> finisher) {
        Set<Collector.Characteristics> ch = downstream.characteristics();
        Collector down = downstream;
        Supplier<Object> ds = sup(down.supplier());
        BiConsumer<Object, Object> da = bc(down.accumulator());
        BinaryOperator<Object> dc = op(down.combiner());
        Function<Object, Object> df = fn(down.finisher());
        Objects.requireNonNull(finisher);
        Function<Object, Object> after = fn(finisher);
        HashSet<Collector.Characteristics> more = new HashSet<Collector.Characteristics>(ch);
        more.remove(Collector.Characteristics.IDENTITY_FINISH);
        return (Collector<T, A, RR>) (Collector) collect(ds, da, dc, a -> after.apply(df.apply(a)), chars(more));
    }
    public static <T, R1, R2, R> Collector<T, ?, R> teeing(Collector<? super T, ?, R1> downstream1, Collector<? super T, ?, R2> downstream2, BiFunction<? super R1, ? super R2, R> merger) {
        Objects.requireNonNull(downstream1, "downstream1");
        Objects.requireNonNull(downstream2, "downstream2");
        Objects.requireNonNull(merger, "merger");
        Collector d1 = downstream1, d2 = downstream2;
        Supplier<Object> s1 = sup(d1.supplier()), s2 = sup(d2.supplier());
        BiConsumer<Object, Object> a1 = bc(d1.accumulator()), a2 = bc(d2.accumulator());
        BinaryOperator<Object> c1 = op(d1.combiner()), c2 = op(d2.combiner());
        Function<Object, Object> f1 = fn(d1.finisher()), f2 = fn(d2.finisher());
        Set<Collector.Characteristics> both = new HashSet<Collector.Characteristics>(d1.characteristics());
        both.retainAll(d2.characteristics());
        both.remove(Collector.Characteristics.IDENTITY_FINISH);
        final BiFunction<Object, Object, Object> merge = (BiFunction<Object, Object, Object>) (Object) merger;
        return (Collector<T, ?, R>) (Collector) collect(() -> new Pair(s1.get(), s2.get()), (p, t) -> {
            Pair x = (Pair) p;
            a1.accept(x.a, t);
            a2.accept(x.b, t);
        }, (a, b) -> {
            Pair x = (Pair) a, y = (Pair) b;
            x.a = c1.apply(x.a, y.a);
            x.b = c2.apply(x.b, y.b);
            return x;
        }, p -> {
            Pair x = (Pair) p;
            return merge.apply(f1.apply(x.a), f2.apply(x.b));
        }, chars(both));
    }
    public static <T> Collector<T, ?, Long> counting() { return (Collector<T, ?, Long>) (Collector) collect(() -> new long[1], (a, t) -> { ((long[]) a)[0]++; }, (a, b) -> { ((long[]) a)[0] += ((long[]) b)[0]; return a; }, a -> Long.valueOf(((long[]) a)[0])); }
    public static <T> Collector<T, ?, Integer> summingInt(ToIntFunction<? super T> f) {
        ToIntFunction<Object> mapper = (ToIntFunction<Object>) (Object) f;
        return (Collector<T, ?, Integer>) (Collector) collect(() -> new int[1], (a, t) -> { ((int[]) a)[0] += mapper.applyAsInt(t); }, (a, b) -> { ((int[]) a)[0] += ((int[]) b)[0]; return a; }, a -> Integer.valueOf(((int[]) a)[0]));
    }
    public static <T> Collector<T, ?, Long> summingLong(ToLongFunction<? super T> f) {
        ToLongFunction<Object> mapper = (ToLongFunction<Object>) (Object) f;
        return (Collector<T, ?, Long>) (Collector) collect(() -> new long[1], (a, t) -> { ((long[]) a)[0] += mapper.applyAsLong(t); }, (a, b) -> { ((long[]) a)[0] += ((long[]) b)[0]; return a; }, a -> Long.valueOf(((long[]) a)[0]));
    }
    public static <T> Collector<T, ?, Double> summingDouble(ToDoubleFunction<? super T> f) {
        ToDoubleFunction<Object> mapper = (ToDoubleFunction<Object>) (Object) f;
        return (Collector<T, ?, Double>) (Collector) collect(() -> new K(), (a, t) -> { K k = (K) a; k.count++; k.add(mapper.applyAsDouble(t)); }, (a, b) -> {
            K x = (K) a, y = (K) b;
            x.count += y.count;
            double p = x.plain + y.plain;
            x.add(y.sum);
            x.add(y.rest);
            x.plain = p;
            return x;
        }, a -> Double.valueOf(((K) a).total()));
    }
    static Collector averageLong(ToLongFunction<Object> mapper) {
        return collect(() -> new long[2], (a, t) -> { ((long[]) a)[0] += mapper.applyAsLong(t); ((long[]) a)[1]++; }, (a, b) -> {
            ((long[]) a)[0] += ((long[]) b)[0];
            ((long[]) a)[1] += ((long[]) b)[1];
            return a;
        }, a -> Double.valueOf(((long[]) a)[1] == 0 ? 0.0 : (double) ((long[]) a)[0] / ((long[]) a)[1]));
    }
    public static <T> Collector<T, ?, Double> averagingInt(ToIntFunction<? super T> f) {
        ToIntFunction<Object> mapper = (ToIntFunction<Object>) (Object) f;
        final ToLongFunction<Object> longMap = t -> (long) mapper.applyAsInt(t);
        return (Collector<T, ?, Double>) (Collector) averageLong(longMap);
    }
    public static <T> Collector<T, ?, Double> averagingLong(ToLongFunction<? super T> mapper) {
        return (Collector<T, ?, Double>) (Collector) averageLong((ToLongFunction<Object>) (Object) mapper);
    }
    public static <T> Collector<T, ?, Double> averagingDouble(ToDoubleFunction<? super T> f) {
        ToDoubleFunction<Object> mapper = (ToDoubleFunction<Object>) (Object) f;
        return (Collector<T, ?, Double>) (Collector) collect(() -> new K(), (a, t) -> { K k = (K) a; k.count++; k.add(mapper.applyAsDouble(t)); }, (a, b) -> {
            K x = (K) a, y = (K) b;
            x.count += y.count;
            double p = x.plain + y.plain;
            x.add(y.sum);
            x.add(y.rest);
            x.plain = p;
            return x;
        }, a -> Double.valueOf(((K) a).count == 0 ? 0.0 : ((K) a).total() / ((K) a).count));
    }
    public static <T> Collector<T, ?, IntSummaryStatistics> summarizingInt(ToIntFunction<? super T> f) {
        ToIntFunction<Object> mapper = (ToIntFunction<Object>) (Object) f;
        return (Collector<T, ?, IntSummaryStatistics>) (Collector) collect(() -> new IntSummaryStatistics(), (a, t) -> { ((IntSummaryStatistics) a).accept(mapper.applyAsInt(t)); }, (a, b) -> { ((IntSummaryStatistics) a).combine((IntSummaryStatistics) b); return a; }, null);
    }
    public static <T> Collector<T, ?, LongSummaryStatistics> summarizingLong(ToLongFunction<? super T> f) {
        ToLongFunction<Object> mapper = (ToLongFunction<Object>) (Object) f;
        return (Collector<T, ?, LongSummaryStatistics>) (Collector) collect(() -> new LongSummaryStatistics(), (a, t) -> { ((LongSummaryStatistics) a).accept(mapper.applyAsLong(t)); }, (a, b) -> { ((LongSummaryStatistics) a).combine((LongSummaryStatistics) b); return a; }, null);
    }
    public static <T> Collector<T, ?, DoubleSummaryStatistics> summarizingDouble(ToDoubleFunction<? super T> f) {
        ToDoubleFunction<Object> mapper = (ToDoubleFunction<Object>) (Object) f;
        return (Collector<T, ?, DoubleSummaryStatistics>) (Collector) collect(() -> new DoubleSummaryStatistics(), (a, t) -> { ((DoubleSummaryStatistics) a).accept(mapper.applyAsDouble(t)); }, (a, b) -> { ((DoubleSummaryStatistics) a).combine((DoubleSummaryStatistics) b); return a; }, null);
    }
    public static <T> Collector<T, ?, T> reducing(T identity, BinaryOperator<T> o) {
        BinaryOperator<Object> op = op(o);
        return (Collector<T, ?, T>) (Collector) collect(() -> new Object[] { identity }, (a, t) -> { ((Object[]) a)[0] = op.apply(((Object[]) a)[0], t); }, (a, b) -> { ((Object[]) a)[0] = op.apply(((Object[]) a)[0], ((Object[]) b)[0]); return a; }, a -> ((Object[]) a)[0]);
    }
    public static <T> Collector<T, ?, Optional<T>> reducing(BinaryOperator<T> o) {
        BinaryOperator<Object> op = op(o);
        return (Collector<T, ?, Optional<T>>) (Collector) collect(() -> new Opt(), (a, t) -> {
            Opt o1 = (Opt) a;
            if (!o1.some) { o1.value = t; o1.some = true; }
            else o1.value = op.apply(o1.value, t);
        }, (a, b) -> {
            Opt x = (Opt) a, y = (Opt) b;
            if (!y.some) return x;
            if (!x.some) { x.value = y.value; x.some = true; }
            else x.value = op.apply(x.value, y.value);
            return x;
        }, a -> Optional.ofNullable(((Opt) a).value));
    }
    public static <T> Collector<T, ?, Optional<T>> minBy(Comparator<? super T> comparator) {
        Objects.requireNonNull(comparator);
        Comparator<Object> cmp = (Comparator<Object>) (Object) comparator;
        final BinaryOperator<Object> f = (a, b) -> cmp.compare(a, b) <= 0 ? a : b;
        return reducingRaw(f);
    }
    public static <T> Collector<T, ?, Optional<T>> maxBy(Comparator<? super T> comparator) {
        Objects.requireNonNull(comparator);
        Comparator<Object> cmp = (Comparator<Object>) (Object) comparator;
        final BinaryOperator<Object> f = (a, b) -> cmp.compare(a, b) >= 0 ? a : b;
        return reducingRaw(f);
    }
    static Collector reducingRaw(BinaryOperator<Object> op) {
        return collect(() -> new Opt(), (a, t) -> {
            Opt o = (Opt) a;
            if (!o.some) { o.value = t; o.some = true; }
            else o.value = op.apply(o.value, t);
        }, (a, b) -> {
            Opt x = (Opt) a, y = (Opt) b;
            if (!y.some) return x;
            if (!x.some) { x.value = y.value; x.some = true; }
            else x.value = op.apply(x.value, y.value);
            return x;
        }, a -> Optional.ofNullable(((Opt) a).value));
    }
    public static <T, U> Collector<T, ?, U> reducing(U identity, Function<? super T, ? extends U> m, BinaryOperator<U> o) {
        Function<Object, Object> mapper = fn(m);
        BinaryOperator<Object> op = op(o);
        return (Collector<T, ?, U>) (Collector) collect(() -> new Object[] { identity }, (a, t) -> { ((Object[]) a)[0] = op.apply(((Object[]) a)[0], mapper.apply(t)); }, (a, b) -> { ((Object[]) a)[0] = op.apply(((Object[]) a)[0], ((Object[]) b)[0]); return a; }, a -> ((Object[]) a)[0]);
    }
    public static <T, K> Collector<T, ?, Map<K, List<T>>> groupingBy(Function<? super T, ? extends K> classifier) {
        return groupingBy(classifier, () -> new HashMap<K, List<T>>(), Collectors.<T>toList());
    }
    public static <T, K, A, D> Collector<T, ?, Map<K, D>> groupingBy(Function<? super T, ? extends K> classifier, Collector<? super T, A, D> downstream) {
        return groupingBy(classifier, () -> new HashMap<K, D>(), downstream);
    }
    public static <T, K, D, A, M extends Map<K, D>> Collector<T, ?, M> groupingBy(Function<? super T, ? extends K> cf, Supplier<M> mapFactory, Collector<? super T, A, D> downstream) {
        Function<Object, Object> classifier = fn(cf);
        Supplier<Object> maps = sup(mapFactory);
        Collector down = downstream;
        Supplier<Object> ds = sup(downstream.supplier());
        BiConsumer<Object, Object> da = bc(down.accumulator());
        BinaryOperator<Object> dc = op(down.combiner());
        Set<Collector.Characteristics> ch = down.characteristics();
        boolean same = ch.contains(Collector.Characteristics.IDENTITY_FINISH);
        Function<Object, Object> df = same ? null : fn(down.finisher());
        BiFunction<Object, Object, Object> rf = (k, v) -> df.apply(v);
        return (Collector<T, ?, M>) (Collector) collect(() -> maps.get(), (m, t) -> {
            Object key = classifier.apply(t);
            Objects.requireNonNull(key, "element cannot be mapped to a null key");
            Object bucket = ((Map) m).computeIfAbsent(key, k -> ds.get());
            da.accept(bucket, t);
        }, (a, b) -> {
            for (Object o : ((Map) b).entrySet()) {
                Map.Entry e = (Map.Entry) o;
                ((Map) a).merge(e.getKey(), e.getValue(), dc);
            }
            return a;
        }, same ? null : m -> {
            ((Map) m).replaceAll(rf);
            return m;
        });
    }
    public static <T> Collector<T, ?, Map<Boolean, List<T>>> partitioningBy(Predicate<? super T> predicate) {
        return partitioningBy(predicate, Collectors.<T>toList());
    }
    public static <T, D, A> Collector<T, ?, Map<Boolean, D>> partitioningBy(Predicate<? super T> pf, Collector<? super T, A, D> downstream) {
        BiConsumer<Object, Object> da = bc(downstream.accumulator());
        Collector down = downstream;
        Predicate<Object> predicate = pred(pf);
        BinaryOperator<Object> dc = op(down.combiner());
        Set<Collector.Characteristics> ch = down.characteristics();
        boolean same = ch.contains(Collector.Characteristics.IDENTITY_FINISH);
        Supplier<Object> s = () -> new Halves<Object>(down.supplier().get(), down.supplier().get());
        BiConsumer<Object, Object> acc = (p, t) -> {
            Halves<Object> part = (Halves<Object>) p;
            da.accept(predicate.test(t) ? part.yes : part.no, t);
        };
        BinaryOperator<Object> comb = (a, b) -> {
            Halves<Object> x = (Halves<Object>) a, y = (Halves<Object>) b;
            return new Halves<Object>(dc.apply(x.yes, y.yes), dc.apply(x.no, y.no));
        };
        Function<Object, Object> fin = same ? null : p -> {
            Halves<Object> part = (Halves<Object>) p;
            return new Halves<Object>(down.finisher().apply(part.yes), down.finisher().apply(part.no));
        };
        return (Collector<T, ?, Map<Boolean, D>>) (Collector) collect(s, acc, comb, fin);
    }
}
