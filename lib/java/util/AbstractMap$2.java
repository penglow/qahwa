package java.util;

// What `values` of an `AbstractMap` returns.
class AbstractMap$2<V> extends AbstractCollection<V> {
    private final AbstractMap<Object, V> map;

    AbstractMap$2(AbstractMap<?, ?> m) {
        map = (AbstractMap<Object, V>) m;
    }
    public Iterator<V> iterator() {
        return new AbstractMap.ValueIterator<Object, V>(map); //@400
    }
    public int size() {
        return map.size(); //@404
    }
    public boolean isEmpty() {
        return map.isEmpty(); //@408
    }
    public void clear() {
        map.clear(); //@412
    }
    public boolean contains(Object o) {
        return map.containsValue(o); //@416
    }
}
