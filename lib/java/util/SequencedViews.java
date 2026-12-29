package java.util;

// The unmodifiable entry and the default sequenced views of a SequencedMap.
class SequencedViews {
    static class Entry<K, V> implements Map.Entry<K, V> {
        private final K key;
        private final V value;

        Entry(K k, V v) {
            key = k;
            value = v;
        }
        public K getKey() {
            return key;
        }
        public V getValue() {
            return value;
        }
        public V setValue(V v) {
            Fail.raise(new UnsupportedOperationException("not supported"),
                "jdk.internal.util.NullableKeyValueHolder.setValue(NullableKeyValueHolder.java:126)");
            return null;
        }
        public boolean equals(Object o) {
            if (o == this) return true;
            if (!(o instanceof Map.Entry)) return false;
            Map.Entry<?, ?> e = (Map.Entry<?, ?>) o;
            return Objects.equals(key, e.getKey()) && Objects.equals(value, e.getValue());
        }
        public int hashCode() {
            return Objects.hashCode(key) ^ Objects.hashCode(value);
        }
        public String toString() {
            return AbstractMap.text(key, value);
        }
    }

    static class KeySet<K> extends AbstractSet<K> implements SequencedSet<K> {
        private final SequencedMap<K, ?> map;

        KeySet(SequencedMap<K, ?> m) {
            map = m;
        }
        private Set<K> base() {
            return map.keySet();
        }
        Source source() {
            return AbstractCollection.sourceOf(base());
        }
        public Iterator<K> iterator() {
            return base().iterator();
        }
        public int size() {
            return base().size();
        }
        public boolean isEmpty() {
            return base().isEmpty();
        }
        public boolean contains(Object o) {
            return base().contains(o);
        }
        public boolean containsAll(Collection<?> c) {
            return base().containsAll(c);
        }
        public boolean add(K e) {
            Fail.unsupported(null);
            return false;
        }
        public boolean addAll(Collection<? extends K> c) {
            Fail.unsupported(null);
            return false;
        }
        public void addFirst(K e) {
            Fail.unsupported(null);
        }
        public void addLast(K e) {
            Fail.unsupported(null);
        }
        public boolean remove(Object o) {
            return base().remove(o);
        }
        public boolean removeAll(Collection<?> c) {
            return base().removeAll(c);
        }
        public boolean retainAll(Collection<?> c) {
            return base().retainAll(c);
        }
        public boolean removeIf(Predicate<? super K> filter) {
            return base().removeIf(filter);
        }
        public void clear() {
            base().clear();
        }
        public Object[] toArray() {
            return base().toArray();
        }
        public <T> T[] toArray(T[] a) {
            return base().toArray(a);
        }
        public <T> T[] toArray(IntFunction<T[]> generator) {
            return base().toArray(generator);
        }
        public void forEach(Consumer<? super K> action) {
            base().forEach(action);
        }
        public String toString() {
            return base().toString();
        }
        public boolean equals(Object o) {
            return base().equals(o);
        }
        public int hashCode() {
            return base().hashCode();
        }
        public K getFirst() {
            Map.Entry<K, ?> e = map.firstEntry();
            if (e == null) Fail.element();
            return e.getKey();
        }
        public K getLast() {
            Map.Entry<K, ?> e = map.lastEntry();
            if (e == null) Fail.element();
            return e.getKey();
        }
        public K removeFirst() {
            Map.Entry<K, ?> e = map.pollFirstEntry();
            if (e == null) Fail.element();
            return e.getKey();
        }
        public K removeLast() {
            Map.Entry<K, ?> e = map.pollLastEntry();
            if (e == null) Fail.element();
            return e.getKey();
        }
        public SequencedSet<K> reversed() {
            return map.reversed().sequencedKeySet();
        }
    }

    static class Values<V> extends AbstractCollection<V> implements SequencedCollection<V> {
        private final SequencedMap<?, V> map;

        Values(SequencedMap<?, V> m) {
            map = m;
        }
        private Collection<V> base() {
            return map.values();
        }
        Source source() {
            return AbstractCollection.sourceOf(base());
        }
        public Iterator<V> iterator() {
            return base().iterator();
        }
        public int size() {
            return base().size();
        }
        public boolean isEmpty() {
            return base().isEmpty();
        }
        public boolean contains(Object o) {
            return base().contains(o);
        }
        public boolean containsAll(Collection<?> c) {
            return base().containsAll(c);
        }
        public boolean add(V e) {
            Fail.unsupported(null);
            return false;
        }
        public boolean addAll(Collection<? extends V> c) {
            Fail.unsupported(null);
            return false;
        }
        public void addFirst(V e) {
            Fail.unsupported(null);
        }
        public void addLast(V e) {
            Fail.unsupported(null);
        }
        public boolean remove(Object o) {
            return base().remove(o);
        }
        public boolean removeAll(Collection<?> c) {
            return base().removeAll(c);
        }
        public boolean retainAll(Collection<?> c) {
            return base().retainAll(c);
        }
        public boolean removeIf(Predicate<? super V> filter) {
            return base().removeIf(filter);
        }
        public void clear() {
            base().clear();
        }
        public Object[] toArray() {
            return base().toArray();
        }
        public <T> T[] toArray(T[] a) {
            return base().toArray(a);
        }
        public <T> T[] toArray(IntFunction<T[]> generator) {
            return base().toArray(generator);
        }
        public void forEach(Consumer<? super V> action) {
            base().forEach(action);
        }
        public String toString() {
            return base().toString();
        }
        public V getFirst() {
            Map.Entry<?, V> e = map.firstEntry();
            if (e == null) Fail.element();
            return e.getValue();
        }
        public V getLast() {
            Map.Entry<?, V> e = map.lastEntry();
            if (e == null) Fail.element();
            return e.getValue();
        }
        public V removeFirst() {
            Map.Entry<?, V> e = map.pollFirstEntry();
            if (e == null) Fail.element();
            return e.getValue();
        }
        public V removeLast() {
            Map.Entry<?, V> e = map.pollLastEntry();
            if (e == null) Fail.element();
            return e.getValue();
        }
        public SequencedCollection<V> reversed() {
            return map.reversed().sequencedValues();
        }
    }

    static class EntrySet<K, V> extends AbstractSet<Map.Entry<K, V>> implements SequencedSet<Map.Entry<K, V>> {
        private final SequencedMap<K, V> map;

        EntrySet(SequencedMap<K, V> m) {
            map = m;
        }
        private Set<Map.Entry<K, V>> base() {
            return map.entrySet();
        }
        Source source() {
            return AbstractCollection.sourceOf(base());
        }
        public Iterator<Map.Entry<K, V>> iterator() {
            return base().iterator();
        }
        public int size() {
            return base().size();
        }
        public boolean isEmpty() {
            return base().isEmpty();
        }
        public boolean contains(Object o) {
            return base().contains(o);
        }
        public boolean containsAll(Collection<?> c) {
            return base().containsAll(c);
        }
        public boolean add(Map.Entry<K, V> e) {
            Fail.unsupported(null);
            return false;
        }
        public boolean addAll(Collection<? extends Map.Entry<K, V>> c) {
            Fail.unsupported(null);
            return false;
        }
        public void addFirst(Map.Entry<K, V> e) {
            Fail.unsupported(null);
        }
        public void addLast(Map.Entry<K, V> e) {
            Fail.unsupported(null);
        }
        public boolean remove(Object o) {
            return base().remove(o);
        }
        public boolean removeAll(Collection<?> c) {
            return base().removeAll(c);
        }
        public boolean retainAll(Collection<?> c) {
            return base().retainAll(c);
        }
        public boolean removeIf(Predicate<? super Map.Entry<K, V>> filter) {
            return base().removeIf(filter);
        }
        public void clear() {
            base().clear();
        }
        public Object[] toArray() {
            return base().toArray();
        }
        public <T> T[] toArray(T[] a) {
            return base().toArray(a);
        }
        public <T> T[] toArray(IntFunction<T[]> generator) {
            return base().toArray(generator);
        }
        public void forEach(Consumer<? super Map.Entry<K, V>> action) {
            base().forEach(action);
        }
        public String toString() {
            return base().toString();
        }
        public boolean equals(Object o) {
            return base().equals(o);
        }
        public int hashCode() {
            return base().hashCode();
        }
        public Map.Entry<K, V> getFirst() {
            Map.Entry<K, V> e = map.firstEntry();
            if (e == null) Fail.element();
            return e;
        }
        public Map.Entry<K, V> getLast() {
            Map.Entry<K, V> e = map.lastEntry();
            if (e == null) Fail.element();
            return e;
        }
        public Map.Entry<K, V> removeFirst() {
            Map.Entry<K, V> e = map.pollFirstEntry();
            if (e == null) Fail.element();
            return e;
        }
        public Map.Entry<K, V> removeLast() {
            Map.Entry<K, V> e = map.pollLastEntry();
            if (e == null) Fail.element();
            return e;
        }
        public SequencedSet<Map.Entry<K, V>> reversed() {
            return map.reversed().sequencedEntrySet();
        }
    }
}
