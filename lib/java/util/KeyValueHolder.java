package java.util;

final class KeyValueHolder<K, V> implements Map.Entry<K, V> {
    final K key;
    final V value;
    KeyValueHolder(K key, V value) {
        this.key = Objects.requireNonNull(key); //@61
        this.value = Objects.requireNonNull(value); //@62
    }
    public K getKey() {
        return key;
    }
    public V getValue() {
        return value;
    }
    public V setValue(V value) {
        Fail.unsupported("not supported"); //@93
        return null;
    }
    public boolean equals(Object o) {
        if (!(o instanceof Map.Entry)) return false;
        Map.Entry<?, ?> e = (Map.Entry<?, ?>) o;
        if (!key.equals(e.getKey())) return false; //@105
        return value.equals(e.getValue()); //@106
    }
    public int hashCode() {
        return key.hashCode() ^ value.hashCode(); //@116
    }
    public String toString() {
        return AbstractMap.text(key, value); //@129
    }
}
