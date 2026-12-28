package java.util;

public interface Map<K, V> {
    int size();
    boolean isEmpty();
    boolean containsKey(Object key);
    boolean containsValue(Object value);
    V get(Object key);
    V put(K key, V value);
    V remove(Object key);
    void putAll(Map<? extends K, ? extends V> m);
    void clear();
    Set<K> keySet();
    Collection<V> values();
    Set<Map.Entry<K, V>> entrySet();
    boolean equals(Object o);
    int hashCode();

    default V getOrDefault(Object key, V defaultValue) {
        V v = get(key); //@691
        return v != null || containsKey(key) ? v : defaultValue; //@691
    }
    default void forEach(BiConsumer<? super K, ? super V> action) {
        Objects.requireNonNull(action); //@722
        for (Map.Entry<K, V> e : entrySet()) //@723
            action.accept(e.getKey(), e.getValue()); //@733
    }
    default void replaceAll(BiFunction<? super K, ? super V, ? extends V> function) {
        Objects.requireNonNull(function); //@773
        for (Map.Entry<K, V> e : entrySet()) //@774
            e.setValue(function.apply(e.getKey(), e.getValue())); //@786
    }
    default V putIfAbsent(K key, V value) {
        V v = get(key); //@839
        return v == null ? put(key, value) : v; //@841
    }
    default boolean remove(Object key, Object value) {
        Object v = get(key); //@882
        if (!Objects.equals(v, value) || v == null && !containsKey(key)) return false; //@883
        remove(key); //@887
        return true;
    }
    default boolean replace(K key, V oldValue, V newValue) {
        Object v = get(key); //@933
        if (!Objects.equals(v, oldValue) || v == null && !containsKey(key)) return false; //@934
        put(key, newValue); //@938
        return true;
    }
    default V replace(K key, V value) {
        V v = get(key); //@982
        return v != null || containsKey(key) ? put(key, value) : v; //@983
    }
    default V computeIfAbsent(K key, Function<? super K, ? extends V> mappingFunction) {
        Objects.requireNonNull(mappingFunction); //@1063
        V v = get(key); //@1065
        if (v == null) {
            v = mappingFunction.apply(key); //@1067
            if (v != null) put(key, v); //@1068
        }
        return v;
    }
    default V computeIfPresent(K key, BiFunction<? super K, ? super V, ? extends V> remappingFunction) {
        Objects.requireNonNull(remappingFunction); //@1140
        V v = get(key); //@1142
        if (v == null) return null;
        v = remappingFunction.apply(key, v); //@1143
        if (v == null) remove(key); //@1148
        else put(key, v); //@1145
        return v;
    }
    default V compute(K key, BiFunction<? super K, ? super V, ? extends V> remappingFunction) {
        Objects.requireNonNull(remappingFunction); //@1225
        V old = get(key); //@1226
        V v = remappingFunction.apply(key, old); //@1228
        if (v != null) put(key, v); //@1242
        else if (old != null || containsKey(key)) remove(key); //@1233
        return v;
    }
    default V merge(K key, V value, BiFunction<? super V, ? super V, ? extends V> remappingFunction) {
        Objects.requireNonNull(remappingFunction); //@1322
        Objects.requireNonNull(value); //@1323
        V v = get(key); //@1324
        v = v == null ? value : remappingFunction.apply(v, value); //@1326
        if (v == null) remove(key); //@1328
        else put(key, v); //@1330
        return v;
    }

    static <K, V> Map<K, V> of() {
        return new ImmutableCollections.MapN<K, V>(new Object[0]);
    }
    static <K, V> Map<K, V> of(K k1, V v1) {
        return new ImmutableCollections.Map1<K, V>(k1, v1); //@1364
    }
    static <K, V> Map<K, V> of(K k1, V v1, K k2, V v2) {
        return new ImmutableCollections.MapN<K, V>(new Object[] { k1, v1, k2, v2 }); //@1384
    }
    static <K, V> Map<K, V> of(K k1, V v1, K k2, V v2, K k3, V v3) {
        return new ImmutableCollections.MapN<K, V>(new Object[] { k1, v1, k2, v2, k3, v3 }); //@1406
    }
    static <K, V> Map<K, V> of(K k1, V v1, K k2, V v2, K k3, V v3, K k4, V v4) {
        return new ImmutableCollections.MapN<K, V>(new Object[] { k1, v1, k2, v2, k3, v3, k4, v4 }); //@1430
    }
    static <K, V> Map<K, V> of(K k1, V v1, K k2, V v2, K k3, V v3, K k4, V v4, K k5, V v5) {
        return new ImmutableCollections.MapN<K, V>(new Object[] { k1, v1, k2, v2, k3, v3, k4, v4, k5, v5 }); //@1456
    }
    static <K, V> Map<K, V> of(K k1, V v1, K k2, V v2, K k3, V v3, K k4, V v4, K k5, V v5, K k6, V v6) {
        return new ImmutableCollections.MapN<K, V>(new Object[] { k1, v1, k2, v2, k3, v3, k4, v4, k5, v5, k6, v6 }); //@1485
    }
    static <K, V> Map<K, V> of(K k1, V v1, K k2, V v2, K k3, V v3, K k4, V v4, K k5, V v5, K k6, V v6, K k7, V v7) {
        return new ImmutableCollections.MapN<K, V>(new Object[] { k1, v1, k2, v2, k3, v3, k4, v4, k5, v5, k6, v6, k7, v7 }); //@1517
    }
    static <K, V> Map<K, V> of(K k1, V v1, K k2, V v2, K k3, V v3, K k4, V v4, K k5, V v5, K k6, V v6, K k7, V v7, K k8, V v8) {
        return new ImmutableCollections.MapN<K, V>(new Object[] { k1, v1, k2, v2, k3, v3, k4, v4, k5, v5, k6, v6, k7, v7, k8, v8 }); //@1551
    }
    static <K, V> Map<K, V> of(K k1, V v1, K k2, V v2, K k3, V v3, K k4, V v4, K k5, V v5, K k6, V v6, K k7, V v7, K k8, V v8, K k9, V v9) {
        return new ImmutableCollections.MapN<K, V>(new Object[] { k1, v1, k2, v2, k3, v3, k4, v4, k5, v5, k6, v6, k7, v7, k8, v8, k9, v9 }); //@1587
    }
    static <K, V> Map<K, V> of(K k1, V v1, K k2, V v2, K k3, V v3, K k4, V v4, K k5, V v5, K k6, V v6, K k7, V v7, K k8, V v8, K k9, V v9, K k10, V v10) {
        return new ImmutableCollections.MapN<K, V>(new Object[] { k1, v1, k2, v2, k3, v3, k4, v4, k5, v5, k6, v6, k7, v7, k8, v8, k9, v9, k10, v10 }); //@1625
    }
    static <K, V> Map<K, V> ofEntries(Map.Entry<? extends K, ? extends V>... entries) {
        int n = entries.length; //@1662
        if (n == 0) return Map.of();
        if (n == 1) {
            K k = entries[0].getKey(); //@1668
            return new ImmutableCollections.Map1<K, V>(k, entries[0].getValue()); //@1669
        }
        Object[] a = new Object[n * 2];
        for (int i = 0; i < n; i++) {
            Map.Entry<? extends K, ? extends V> entry = entries[i];
            a[i * 2] = entry.getKey(); //@1675
            a[i * 2 + 1] = entry.getValue(); //@1676
        }
        return new ImmutableCollections.MapN<K, V>(a); //@1678
    }
    static <K, V> Map.Entry<K, V> entry(K k, V v) {
        return new KeyValueHolder<K, V>(k, v); //@1719
    }
    static <K, V> Map<K, V> copyOf(Map<? extends K, ? extends V> map) {
        if (map == null) {
            Fail.nothing("Cannot invoke \"java.util.Map.isEmpty()\" because \"map\" is null"); //@1743
        }
        if (map.isEmpty()) return Map.of(); //@1743
        if (map instanceof ImmutableCollections.AbstractImmutableMap) return (Map<K, V>) map;
        return Map.ofEntries(map.entrySet().toArray(new Map.Entry[0])); //@1746
    }

    interface Entry<K, V> {
        K getKey();
        V getValue();
        V setValue(V value);
        boolean equals(Object o);
        int hashCode();

        static <K extends Comparable<? super K>, V> Comparator<Map.Entry<K, V>> comparingByKey() {
            return new Comparators.ByKey<K, V>();
        }
        static <K, V extends Comparable<? super V>> Comparator<Map.Entry<K, V>> comparingByValue() {
            return new Comparators.ByValue<K, V>();
        }
        static <K, V> Comparator<Map.Entry<K, V>> comparingByKey(Comparator<? super K> cmp) {
            Objects.requireNonNull(cmp); //@580
            return new Comparators.ByKeyWith<K, V>(cmp);
        }
        static <K, V> Comparator<Map.Entry<K, V>> comparingByValue(Comparator<? super V> cmp) {
            Objects.requireNonNull(cmp); //@599
            return new Comparators.ByValueWith<K, V>(cmp);
        }
        static <K, V> Map.Entry<K, V> copyOf(Map.Entry<? extends K, ? extends V> e) {
            Objects.requireNonNull(e); //@627
            if (e instanceof KeyValueHolder) return (Map.Entry<K, V>) e;
            return Map.entry(e.getKey(), e.getValue()); //@631
        }
        static int lambda$comparingByKey$bbdbfea9$1(Map.Entry c1, Map.Entry c2) {
            return ((Comparable) c1.getKey()).compareTo(c2.getKey()); //@546
        }
        static int lambda$comparingByValue$1065357e$1(Map.Entry c1, Map.Entry c2) {
            return ((Comparable) c1.getValue()).compareTo(c2.getValue()); //@563
        }
        static int lambda$comparingByKey$6d558cbf$1(Comparator cmp, Map.Entry c1, Map.Entry c2) {
            return cmp.compare(c1.getKey(), c2.getKey()); //@582
        }
        static int lambda$comparingByValue$827a17d5$1(Comparator cmp, Map.Entry c1, Map.Entry c2) {
            return cmp.compare(c1.getValue(), c2.getValue()); //@601
        }
    }
}
