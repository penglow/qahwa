package java.util;

// What `keySet` of an `AbstractMap` returns.
class AbstractMap$1<K> extends AbstractSet<K> {
    private final AbstractMap<K, Object> map;

    AbstractMap$1(AbstractMap<?, ?> m) {
        map = (AbstractMap<K, Object>) m;
    }
    public Iterator<K> iterator() {
        return new AbstractMap.KeyIterator<K, Object>(map); //@355
    }
    public int size() {
        return map.size(); //@359
    }
    public boolean isEmpty() {
        return map.isEmpty(); //@363
    }
    public void clear() {
        map.clear(); //@367
    }
    public boolean contains(Object o) {
        return map.containsKey(o); //@371
    }
}
