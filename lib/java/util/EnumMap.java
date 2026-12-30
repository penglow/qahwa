package java.util;

public class EnumMap<K extends Enum<K>, V> extends AbstractMap<K, V> implements java.io.Serializable, Cloneable {
    private final Class<K> keyType;
    private final K[] keyUniverse;
    private Object[] vals;
    private int size;
    private static final Object NULL = new Object();

    public EnumMap(Class<K> keyType) {
        this.keyType = keyType;
        if (keyType == null) EnumSet.noEnum();
        keyUniverse = keyType.getEnumConstants();
        vals = new Object[keyUniverse.length];
    }
    public EnumMap(EnumMap<K, ? extends V> m) {
        keyType = m.keyType;
        keyUniverse = m.keyUniverse;
        vals = m.vals.clone();
        size = m.size;
    }
    public EnumMap(Map<K, ? extends V> m) {
        if (m instanceof EnumMap) {
            EnumMap<K, ? extends V> e = (EnumMap<K, ? extends V>) m;
            keyType = e.keyType;
            keyUniverse = e.keyUniverse;
            vals = e.vals.clone();
            size = e.size;
            return;
        }
        if (m.isEmpty()) Fail.argument("Specified map is empty");
        keyType = ((Enum) m.keySet().iterator().next()).getDeclaringClass();
        keyUniverse = keyType.getEnumConstants();
        vals = new Object[keyUniverse.length];
        putAll(m);
    }

    private static Object mask(Object v) {
        return v == NULL ? null : v;
    }
    private int index(Object key) {
        if (!(key instanceof Enum)) return -1;
        Enum e = (Enum) key;
        return e.getDeclaringClass() == keyType ? e.ordinal() : -1;
    }
    private int typeCheck(Object key) {
        if (key == null) key.getClass(); //@740
        Class<?> c = ((Enum) key).getDeclaringClass();
        if (c != keyType) throw new ClassCastException("class " + key.getClass().getName() + " != class " + keyType.getName()); //@742
        return ((Enum) key).ordinal();
    }
    private Object take(int i) {
        Object old = vals[i];
        vals[i] = null;
        size--;
        return mask(old);
    }

    public int size() {
        return size;
    }
    public boolean containsValue(Object value) {
        for (int i = 0; i < vals.length; i++) if (vals[i] != null && Objects.equals(value, mask(vals[i]))) return true;
        return false;
    }
    public boolean containsKey(Object key) {
        int i = index(key);
        return i >= 0 && vals[i] != null;
    }
    public V get(Object key) {
        int i = index(key);
        return i < 0 ? null : (V) mask(vals[i]);
    }
    public V put(K key, V value) {
        int i = typeCheck(key); //@268
        Object old = vals[i];
        if (old == null) size++;
        vals[i] = value == null ? NULL : value;
        return (V) mask(old);
    }
    public V remove(Object key) {
        int i = index(key);
        return i < 0 || vals[i] == null ? null : (V) take(i);
    }
    public void putAll(Map<? extends K, ? extends V> m) {
        for (Map.Entry<? extends K, ? extends V> e : m.entrySet()) put(e.getKey(), e.getValue());
    }
    public void clear() {
        Arrays.fill(vals, null);
        size = 0;
    }
    public Set<K> keySet() {
        return super.keySet();
    }
    public Collection<V> values() {
        return super.values();
    }
    public Set<Map.Entry<K, V>> entrySet() {
        return new EntrySet<K, V>(this);
    }
    public boolean equals(Object o) {
        return super.equals(o);
    }
    public int hashCode() {
        return super.hashCode();
    }
    public EnumMap<K, V> clone() {
        EnumMap<K, V> c = new EnumMap<K, V>(keyType);
        c.vals = vals.clone();
        c.size = size;
        return c;
    }

    static final class EntrySet<K extends Enum<K>, V> extends AbstractSet<Map.Entry<K, V>> {
        final EnumMap<K, V> map;
        EntrySet(EnumMap<K, V> map) {
            this.map = map;
        }
        public int size() {
            return map.size;
        }
        public Iterator<Map.Entry<K, V>> iterator() {
            return new EntryIterator<K, V>(map);
        }
        public boolean contains(Object o) {
            if (!(o instanceof Map.Entry)) return false;
            Map.Entry e = (Map.Entry) o;
            int i = map.index(e.getKey());
            return i >= 0 && map.vals[i] != null && Objects.equals(mask(map.vals[i]), e.getValue());
        }
    }
    static final class EntryIterator<K extends Enum<K>, V> implements Iterator<Map.Entry<K, V>> {
        final EnumMap<K, V> map;
        int next, last = -1;
        Entry<K, V> lastEntry;
        EntryIterator(EnumMap<K, V> map) {
            this.map = map;
        }
        public boolean hasNext() {
            while (next < map.vals.length && map.vals[next] == null) next++;
            return next < map.vals.length;
        }
        public Map.Entry<K, V> next() {
            if (!hasNext()) throw new NoSuchElementException();
            last = next++;
            lastEntry = new Entry<K, V>(map, last);
            return lastEntry;
        }
        public void remove() {
            if (last < 0) throw new IllegalStateException();
            if (map.vals[last] != null) map.take(last);
            lastEntry.removed = true;
            last = -1;
        }
    }
    static final class Entry<K extends Enum<K>, V> implements Map.Entry<K, V> {
        final EnumMap<K, V> map;
        final int index;
        boolean removed;
        Entry(EnumMap<K, V> map, int index) {
            this.map = map;
            this.index = index;
        }
        public K getKey() {
            return map.keyUniverse[index];
        }
        public V getValue() {
            return (V) mask(map.vals[index]);
        }
        public V setValue(V v) {
            if (removed) throw new IllegalStateException("Entry was removed");
            Object old = map.vals[index];
            map.vals[index] = v == null ? NULL : v;
            return (V) mask(old);
        }
        public boolean equals(Object o) {
            if (!(o instanceof Map.Entry)) return false;
            Map.Entry e = (Map.Entry) o;
            return Objects.equals(getKey(), e.getKey()) && Objects.equals(getValue(), e.getValue());
        }
        public int hashCode() {
            return Objects.hashCode(getKey()) ^ Objects.hashCode(getValue());
        }
        public String toString() {
            return AbstractMap.text(getKey(), getValue());
        }
    }
}
