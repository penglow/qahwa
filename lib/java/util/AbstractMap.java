package java.util;

public abstract class AbstractMap<K, V> implements Map<K, V> {
    Set<K> keys;
    Collection<V> values;

    protected AbstractMap() { }

    public abstract Set<Map.Entry<K, V>> entrySet();

    // The next entry with this key.
    private static <K, V> Map.Entry<K, V> next(Iterator<Map.Entry<K, V>> it, Object key) {
        while (it.hasNext()) {
            Map.Entry<K, V> e = it.next();
            K k = e.getKey();
            if (key == null ? k == null : key.equals(k)) return e;
        }
        return null;
    }
    public int size() {
        return entrySet().size(); //@89
    }
    public boolean isEmpty() {
        return size() == 0; //@99
    }
    public boolean containsValue(Object value) {
        for (Map.Entry<K, V> e : entrySet()) {
            V v = e.getValue(); //@126
            if (value == null ? v == null : value.equals(v)) return true; //@126
        }
        return false;
    }
    public boolean containsKey(Object key) {
        return next(entrySet().iterator(), key) != null; //@158
    }
    public V get(Object key) {
        Map.Entry<K, V> e = next(entrySet().iterator(), key); //@190
        return e == null ? null : e.getValue(); //@191
    }
    public V put(K key, V value) {
        Fail.unsupported(null); //@213
        return null;
    }
    public V remove(Object key) {
        Iterator<Map.Entry<K, V>> it = entrySet().iterator();
        Map.Entry<K, V> e = next(it, key); //@250
        if (e == null) return null;
        V old = e.getValue(); //@257
        it.remove(); //@258
        return old;
    }
    public void putAll(Map<? extends K, ? extends V> m) {
        for (Map.Entry<? extends K, ? extends V> e : m.entrySet()) //@284
            put(e.getKey(), e.getValue()); //@285
    }
    public void clear() {
        entrySet().clear(); //@301
    }
    public Set<K> keySet() {
        if (keys == null) keys = new AbstractMap$1<K>(this);
        return keys;
    }
    public Collection<V> values() {
        if (values == null) values = new AbstractMap$2<V>(this);
        return values;
    }
    public boolean equals(Object o) {
        if (o == this) return true;
        if (!(o instanceof Map)) return false;
        Map<?, ?> m = (Map<?, ?>) o;
        if (m.size() != size()) return false; //@457
        try {
            for (Map.Entry<K, V> e : entrySet()) {
                K key = e.getKey();
                V value = e.getValue();
                if (value == null ? m.get(key) != null || !m.containsKey(key) : !value.equals(m.get(key))) return false; //@468
            }
        } catch (ClassCastException e) {
            return false;
        } catch (NullPointerException e) {
            return false;
        }
        return true;
    }
    public int hashCode() {
        int h = 0;
        for (Map.Entry<K, V> e : entrySet()) h += e.hashCode(); //@500
        return h;
    }
    public String toString() {
        Iterator<Map.Entry<K, V>> it = entrySet().iterator(); //@517
        if (!it.hasNext()) return "{}"; //@518
        StringBuilder s = new StringBuilder();
        s.append('{');
        while (true) {
            Map.Entry<K, V> e = it.next(); //@524
            Object key = e.getKey(); //@525
            Object value = e.getValue(); //@526
            s.append(key == this ? "(this Map)" : key).append('='); //@527
            s.append(value == this ? "(this Map)" : value); //@529
            if (!it.hasNext()) return s.append('}').toString(); //@530
            s.append(',').append(' ');
        }
    }
    protected Object clone() throws CloneNotSupportedException {
        return super.clone();
    }
    static String text(Object key, Object value) {
        return new StringBuilder().append(key).append('=').append(value).toString();
    }
    private static boolean eq(Object a, Object b) {
        return a == null ? b == null : a.equals(b); //@556
    }

    static class KeyIterator<K, V> implements Iterator<K> {
        private final Iterator<Map.Entry<K, V>> i;

        KeyIterator(AbstractMap<K, V> m) {
            i = m.entrySet().iterator(); //@915
        }
        public boolean hasNext() {
            return i.hasNext(); //@916
        }
        public K next() {
            return i.next().getKey(); //@918
        }
        public void remove() {
            i.remove(); //@917
        }
    }
    static class ValueIterator<K, V> implements Iterator<V> {
        private final Iterator<Map.Entry<K, V>> i;

        ValueIterator(AbstractMap<K, V> m) {
            i = m.entrySet().iterator(); //@922
        }
        public boolean hasNext() {
            return i.hasNext(); //@923
        }
        public V next() {
            return i.next().getValue(); //@925
        }
        public void remove() {
            i.remove(); //@924
        }
    }

    public static class SimpleEntry<K, V> implements Map.Entry<K, V>, java.io.Serializable {
        private final K key;
        private V value;
        public SimpleEntry(K key, V value) {
            this.key = key;
            this.value = value;
        }
        public SimpleEntry(Map.Entry<? extends K, ? extends V> entry) {
            this.key = entry.getKey(); //@616
            this.value = entry.getValue(); //@617
        }
        public K getKey() {
            return key;
        }
        public V getValue() {
            return value;
        }
        public V setValue(V value) {
            V oldValue = this.value;
            this.value = value;
            return oldValue;
        }
        public boolean equals(Object o) {
            if (!(o instanceof Map.Entry)) return false;
            Map.Entry<?, ?> e = (Map.Entry<?, ?>) o;
            if (!eq(key, e.getKey())) return false; //@674
            return eq(value, e.getValue()); //@675
        }
        public int hashCode() {
            int h = key == null ? 0 : key.hashCode(); //@692
            return h ^ (value == null ? 0 : value.hashCode()); //@693
        }
        public String toString() {
            return text(key, value); //@705
        }
    }
    public static class SimpleImmutableEntry<K, V> implements Map.Entry<K, V>, java.io.Serializable {
        private final K key;
        private final V value;
        public SimpleImmutableEntry(K key, V value) {
            this.key = key;
            this.value = value;
        }
        public SimpleImmutableEntry(Map.Entry<? extends K, ? extends V> entry) {
            this.key = entry.getKey(); //@764
            this.value = entry.getValue(); //@765
        }
        public K getKey() {
            return key;
        }
        public V getValue() {
            return value;
        }
        public V setValue(V value) {
            Fail.unsupported(null); //@800
            return null;
        }
        public boolean equals(Object o) {
            if (!(o instanceof Map.Entry)) return false;
            Map.Entry<?, ?> e = (Map.Entry<?, ?>) o;
            if (!eq(key, e.getKey())) return false; //@826
            return eq(value, e.getValue()); //@827
        }
        public int hashCode() {
            int h = key == null ? 0 : key.hashCode(); //@844
            return h ^ (value == null ? 0 : value.hashCode()); //@845
        }
        public String toString() {
            return text(key, value); //@857
        }
    }
}
