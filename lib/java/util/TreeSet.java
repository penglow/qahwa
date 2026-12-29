package java.util;

public class TreeSet<E> extends AbstractSet<E> implements NavigableSet<E>, Cloneable, java.io.Serializable {
    private static final Object PRESENT = new Object();
    private transient NavigableMap<E, Object> m;

    public TreeSet() {
        m = new TreeMap<E, Object>();
    }
    public TreeSet(Comparator<? super E> comparator) {
        m = new TreeMap<E, Object>(comparator);
    }
    public TreeSet(Collection<? extends E> c) {
        this();
        addAll(c);
    }
    public TreeSet(SortedSet<E> s) {
        TreeMap<E, Object> map = new TreeMap<E, Object>(s.comparator());
        int n = s.size();
        if (n > 0) map.buildKeys(s.iterator(), n, PRESENT);
        m = map;
    }
    TreeSet(NavigableMap<E, Object> m) {
        this.m = m;
    }

    Source source() {
        return m instanceof TreeMap ? ((TreeMap<E, ?>) m).streamSource(0) : new Source.Walk(this);
    }
    public Iterator<E> iterator() {
        return m.navigableKeySet().iterator();
    }
    public Iterator<E> descendingIterator() {
        return m.descendingKeySet().iterator();
    }
    public int size() {
        return m.size();
    }
    public boolean isEmpty() {
        return m.isEmpty();
    }
    public boolean contains(Object o) {
        return m.containsKey(o);
    }
    public boolean add(E e) {
        return m.put(e, PRESENT) == null;
    }
    public boolean remove(Object o) {
        return m.remove(o) == PRESENT;
    }
    public boolean addAll(Collection<? extends E> c) {
        if (m.size() == 0 && m instanceof TreeMap && c instanceof SortedSet && comparator() == ((SortedSet<?>) c).comparator()) {
            TreeMap<E, Object> map = (TreeMap<E, Object>) m;
            int n = c.size();
            if (n > 0) {
                map.buildKeys(((SortedSet<E>) c).iterator(), n, PRESENT);
                map.modCount++;
            }
            return n > 0;
        }
        return super.addAll(c);
    }
    public void clear() {
        m.clear();
    }
    public Comparator<? super E> comparator() {
        return m.comparator();
    }
    public E first() {
        return m.firstKey(); //@397
    }
    public E last() {
        return m.lastKey(); //@404
    }
    public E lower(E e) {
        return m.lowerKey(e);
    }
    public E floor(E e) {
        return m.floorKey(e);
    }
    public E ceiling(E e) {
        return m.ceilingKey(e);
    }
    public E higher(E e) {
        return m.higherKey(e);
    }
    public E pollFirst() {
        Map.Entry<E, Object> e = m.pollFirstEntry();
        return e == null ? null : e.getKey();
    }
    public E pollLast() {
        Map.Entry<E, Object> e = m.pollLastEntry();
        return e == null ? null : e.getKey();
    }
    public SortedSet<E> subSet(E fromElement, E toElement) {
        return subSet(fromElement, true, toElement, false);
    }
    public NavigableSet<E> subSet(E fromElement, boolean fromInclusive, E toElement, boolean toInclusive) {
        return new TreeSet<E>(m.subMap(fromElement, fromInclusive, toElement, toInclusive));
    }
    public SortedSet<E> headSet(E toElement) {
        return headSet(toElement, false);
    }
    public NavigableSet<E> headSet(E toElement, boolean inclusive) {
        return new TreeSet<E>(m.headMap(toElement, inclusive));
    }
    public SortedSet<E> tailSet(E fromElement) {
        return tailSet(fromElement, true);
    }
    public NavigableSet<E> tailSet(E fromElement, boolean inclusive) {
        return new TreeSet<E>(m.tailMap(fromElement, inclusive));
    }
    public NavigableSet<E> descendingSet() {
        return new TreeSet<E>(m.descendingMap());
    }
    public Object clone() {
        if (m instanceof TreeMap) {
            TreeSet<E> copy = new TreeSet<E>();
            copy.m = (NavigableMap<E, Object>) ((TreeMap<E, Object>) m).clone();
            return copy;
        }
        return new TreeSet<E>(m);
    }
}
