package java.util;

// The reverse-ordered view of a LinkedHashMap.
class ReversedMap<K, V> extends AbstractMap<K, V> implements SequencedMap<K, V> {
    private final LinkedHashMap<K, V> map;

    ReversedMap(LinkedHashMap<K, V> m) {
        map = m;
    }
    public int size() {
        return map.size();
    }
    public boolean isEmpty() {
        return map.isEmpty();
    }
    public boolean containsKey(Object key) {
        return map.containsKey(key);
    }
    public boolean containsValue(Object value) {
        return map.containsValue(value);
    }
    public V get(Object key) {
        return map.get(key);
    }
    public V getOrDefault(Object key, V defaultValue) {
        return map.getOrDefault(key, defaultValue);
    }
    public V put(K key, V value) {
        return map.put(key, value);
    }
    public V putIfAbsent(K key, V value) {
        return map.putIfAbsent(key, value);
    }
    public void putAll(Map<? extends K, ? extends V> m) {
        map.putAll(m);
    }
    public V remove(Object key) {
        return map.remove(key);
    }
    public boolean remove(Object key, Object value) {
        return map.remove(key, value);
    }
    public void clear() {
        map.clear();
    }
    public boolean replace(K key, V oldValue, V newValue) {
        return map.replace(key, oldValue, newValue);
    }
    public V replace(K key, V value) {
        return map.replace(key, value);
    }
    public V computeIfAbsent(K key, Function<? super K, ? extends V> mappingFunction) {
        return map.computeIfAbsent(key, mappingFunction);
    }
    public V computeIfPresent(K key, BiFunction<? super K, ? super V, ? extends V> remappingFunction) {
        return map.computeIfPresent(key, remappingFunction);
    }
    public V compute(K key, BiFunction<? super K, ? super V, ? extends V> remappingFunction) {
        return map.compute(key, remappingFunction);
    }
    public V merge(K key, V value, BiFunction<? super V, ? super V, ? extends V> remappingFunction) {
        return map.merge(key, value, remappingFunction);
    }
    public void forEach(BiConsumer<? super K, ? super V> action) {
        if (action == null) Fail.raise(new NullPointerException(),
            "java.util.LinkedHashMap$ReversedLinkedHashMapView.forEach(LinkedHashMap.java:1173)");
        map.forEach(true, action);
    }
    public void replaceAll(BiFunction<? super K, ? super V, ? extends V> function) {
        if (function == null) Fail.raise(new NullPointerException(),
            "java.util.LinkedHashMap$ReversedLinkedHashMapView.replaceAll(LinkedHashMap.java:1183)");
        map.replaceAll(true, function);
    }
    public Set<K> keySet() {
        return new LinkedHashMap.LinkedKeySet<K>(map, (LinkedHashMap.LinkedKeySet<K>) (Object) map.keySet());
    }
    public Collection<V> values() {
        return new LinkedHashMap.LinkedValues<V>(map, (LinkedHashMap.LinkedValues<V>) (Object) map.values());
    }
    public Set<Map.Entry<K, V>> entrySet() {
        return new LinkedHashMap.LinkedEntrySet<K, V>(map, (LinkedHashMap.LinkedEntrySet<K, V>) (Object) map.entrySet());
    }
    public Map.Entry<K, V> firstEntry() {
        return map.lastEntry();
    }
    public Map.Entry<K, V> lastEntry() {
        return map.firstEntry();
    }
    public Map.Entry<K, V> pollFirstEntry() {
        return map.pollLastEntry();
    }
    public Map.Entry<K, V> pollLastEntry() {
        return map.pollFirstEntry();
    }
    public V putFirst(K k, V v) {
        return map.putLast(k, v);
    }
    public V putLast(K k, V v) {
        return map.putFirst(k, v);
    }
    public SequencedMap<K, V> reversed() {
        return map;
    }
    public boolean equals(Object o) {
        return map.equals(o);
    }
    public int hashCode() {
        return map.hashCode();
    }
}
