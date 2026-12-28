package java.util;

public class HashSet<E> extends AbstractSet<E> implements Set<E>, Cloneable, java.io.Serializable {
    private HashMap<E, Object> map;
    private static final Object PRESENT = new Object();

    public HashSet() {
        map = new HashMap<E, Object>();
    }
    public HashSet(Collection<? extends E> c) {
        map = new HashMap<E, Object>(Math.max(HashMap.roomFor(c.size()), 16)); //@121
        addAll(c); //@122
    }
    public HashSet(int initialCapacity, float loadFactor) {
        map = new HashMap<E, Object>(initialCapacity, loadFactor); //@139
    }
    public HashSet(int initialCapacity) {
        map = new HashMap<E, Object>(initialCapacity); //@155
    }
    public Iterator<E> iterator() {
        return map.keySet().iterator();
    }
    public int size() {
        return map.size();
    }
    public boolean isEmpty() {
        return map.isEmpty();
    }
    public boolean contains(Object o) {
        return map.containsKey(o); //@214
    }
    public boolean add(E e) {
        return map.put(e, PRESENT) == null; //@230
    }
    public boolean remove(Object o) {
        return map.remove(o) == PRESENT; //@246
    }
    public void clear() {
        map.clear();
    }
    public Object clone() {
        if (Mem.number(this) != Mem.number(new HashSet<Object>())) Fail.later("clone() of a class below HashSet");
        HashSet<E> s = new HashSet<E>();
        s.map = (HashMap<E, Object>) map.clone();
        return s;
    }
    public Object[] toArray() {
        return map.keysToArray(new Object[map.size()]);
    }
    public <T> T[] toArray(T[] a) {
        return (T[]) map.keysToArray(map.prepareArray(a)); //@382
    }
    public static <T> HashSet<T> newHashSet(int numMappings) {
        if (numMappings < 0) Fail.argument("Negative number of elements: " + numMappings); //@399
        return new HashSet<T>(HashMap.roomFor(numMappings));
    }
}
