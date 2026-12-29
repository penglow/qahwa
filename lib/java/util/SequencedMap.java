package java.util;

public interface SequencedMap<K, V> extends Map<K, V> {
    SequencedMap<K, V> reversed();

    default Map.Entry<K, V> firstEntry() {
        Iterator<Map.Entry<K, V>> it = entrySet().iterator();
        if (!it.hasNext()) return null;
        Map.Entry<K, V> e = it.next();
        return new SequencedViews.Entry<K, V>(e.getKey(), e.getValue());
    }
    default Map.Entry<K, V> lastEntry() {
        Iterator<Map.Entry<K, V>> it = reversed().entrySet().iterator();
        if (!it.hasNext()) return null;
        Map.Entry<K, V> e = it.next();
        return new SequencedViews.Entry<K, V>(e.getKey(), e.getValue());
    }
    default Map.Entry<K, V> pollFirstEntry() {
        Iterator<Map.Entry<K, V>> it = entrySet().iterator();
        if (!it.hasNext()) return null;
        Map.Entry<K, V> e = it.next();
        e = new SequencedViews.Entry<K, V>(e.getKey(), e.getValue());
        it.remove(); //@191
        return e;
    }
    default Map.Entry<K, V> pollLastEntry() {
        Iterator<Map.Entry<K, V>> it = reversed().entrySet().iterator();
        if (!it.hasNext()) return null;
        Map.Entry<K, V> e = it.next();
        e = new SequencedViews.Entry<K, V>(e.getKey(), e.getValue());
        it.remove();
        return e;
    }
    default V putFirst(K k, V v) {
        Fail.unsupported(null);
        return null;
    }
    default V putLast(K k, V v) {
        Fail.unsupported(null);
        return null;
    }
    default SequencedSet<K> sequencedKeySet() {
        return new SequencedViews.KeySet<K>(this);
    }
    default SequencedCollection<V> sequencedValues() {
        return new SequencedViews.Values<V>(this);
    }
    default SequencedSet<Map.Entry<K, V>> sequencedEntrySet() {
        return new SequencedViews.EntrySet<K, V>(this);
    }
}
