package java.util;

public class LinkedHashMap<K, V> extends HashMap<K, V> implements SequencedMap<K, V> {
    Linked<K, V> first, last;
    boolean byAccess;
    private boolean positioning, front;
    private Set<K> keyView;
    private Collection<V> valueView;
    private Set<Map.Entry<K, V>> entryView;

    public LinkedHashMap() { }
    public LinkedHashMap(int initialCapacity) {
        super(initialCapacity); //@455
    }
    public LinkedHashMap(int initialCapacity, float loadFactor) {
        super(initialCapacity, loadFactor); //@439
    }
    public LinkedHashMap(int initialCapacity, float loadFactor, boolean accessOrder) {
        super(initialCapacity, loadFactor); //@498
        byAccess = accessOrder;
    }
    public LinkedHashMap(Map<? extends K, ? extends V> m) {
        putMapEntries(m, false); //@481
    }
    public static <K, V> LinkedHashMap<K, V> newLinkedHashMap(int numMappings) {
        if (numMappings < 0) Fail.argument("Negative number of mappings: " + numMappings); //@1077
        return new LinkedHashMap<K, V>(HashMap.roomFor(numMappings));
    }

    Node<K, V> make(int h, K k, V v, Node<K, V> n) {
        return new Linked<K, V>(h, k, v, n);
    }
    private void link(Linked<K, V> e, Linked<K, V> before, Linked<K, V> after) {
        e.before = before;
        e.after = after;
        if (before == null) first = e;
        else before.after = e;
        if (after == null) last = e;
        else after.before = e;
    }
    private void cut(Linked<K, V> e) {
        if (e.before == null) first = e.after;
        else e.before.after = e.after;
        if (e.after == null) last = e.before;
        else e.after.before = e.before;
    }
    void placed(Node<K, V> old, Node<K, V> x) {
        Linked<K, V> y = (Linked<K, V>) x;
        if (old == null) {
            if (positioning && front) link(y, null, first);
            else link(y, last, null);
        } else {
            Linked<K, V> o = (Linked<K, V>) old;
            link(y, o.before, o.after);
            o.before = o.after = null;
        }
    }
    void gone(Node<K, V> x) {
        Linked<K, V> e = (Linked<K, V>) x;
        cut(e);
        e.before = e.after = null;
    }
    void used(Node<K, V> x) {
        Linked<K, V> e = (Linked<K, V>) x;
        if (positioning) {
            if (front) toFront(e);
            else toEnd(e);
        } else if (byAccess) {
            toEnd(e);
        }
    }
    private void toEnd(Linked<K, V> e) {
        if (e == last) return;
        cut(e);
        link(e, last, null);
        modCount++;
    }
    private void toFront(Linked<K, V> e) {
        if (e == first) return;
        cut(e);
        link(e, null, first);
        modCount++;
    }
    void grown() {
        Linked<K, V> e = first;
        if (e != null && removeEldestEntry(e))
            removeNode(HashMap.hash(e.key), e.key, null, true, false);
    }
    protected boolean removeEldestEntry(Map.Entry<K, V> eldest) {
        return false;
    }

    public V get(Object key) {
        Node<K, V> x = getNode(key); //@537
        if (x == null) return null;
        used(x);
        return x.value;
    }
    public V getOrDefault(Object key, V defaultValue) {
        Node<K, V> x = getNode(key); //@549
        if (x == null) return defaultValue;
        used(x);
        return x.value;
    }
    public boolean containsValue(Object value) {
        return containsValue(value, false);
    }
    boolean containsValue(Object value, boolean back) {
        for (Linked<K, V> x = first; x != null; x = x.after)
            if (x.value == value || value != null && value.equals(x.value)) return true; //@514
        return false;
    }
    public void clear() {
        super.clear();
        first = last = null;
    }
    void forget() {
        super.forget();
        first = last = null;
        keyView = null;
        valueView = null;
        entryView = null;
    }
    public void forEach(BiConsumer<? super K, ? super V> action) {
        forEach(false, action);
    }
    void forEach(boolean back, BiConsumer<? super K, ? super V> action) {
        if (action == null) Fail.nothing(null); //@984
        int count = modCount;
        for (Linked<K, V> x = back ? last : first; x != null; x = back ? x.before : x.after)
            action.accept(x.key, x.value);
        if (modCount != count) Fail.changed(); //@989
    }
    public void replaceAll(BiFunction<? super K, ? super V, ? extends V> function) {
        replaceAll(false, function);
    }
    void replaceAll(boolean back, BiFunction<? super K, ? super V, ? extends V> function) {
        if (function == null) Fail.nothing(null); //@994
        int count = modCount;
        for (Linked<K, V> x = back ? last : first; x != null; x = back ? x.before : x.after)
            x.value = function.apply(x.key, x.value);
        if (modCount != count) Fail.changed(); //@999
    }
    public V putFirst(K k, V v) {
        boolean p = positioning, f = front;
        positioning = true;
        front = true;
        try {
            return put(k, v); //@395
        } finally {
            positioning = p;
            front = f;
        }
    }
    public V putLast(K k, V v) {
        boolean p = positioning, f = front;
        positioning = true;
        front = false;
        try {
            return put(k, v); //@412
        } finally {
            positioning = p;
            front = f;
        }
    }
    public Set<K> keySet() {
        if (keyView == null) keyView = new LinkedKeySet<K>(this);
        return keyView;
    }
    public SequencedSet<K> sequencedKeySet() {
        return (SequencedSet<K>) keySet();
    }
    public Collection<V> values() {
        if (valueView == null) valueView = new LinkedValues<V>(this);
        return valueView;
    }
    public SequencedCollection<V> sequencedValues() {
        return (SequencedCollection<V>) values();
    }
    public Set<Map.Entry<K, V>> entrySet() {
        if (entryView == null) entryView = new LinkedEntrySet<K, V>(this);
        return entryView;
    }
    public SequencedSet<Map.Entry<K, V>> sequencedEntrySet() {
        return (SequencedSet<Map.Entry<K, V>>) entrySet();
    }
    public SequencedMap<K, V> reversed() {
        return new ReversedMap<K, V>(this);
    }

    static <T> T nsee() {
        Fail.element(); //@656
        return null;
    }
    final Object[] keysToArray(Object[] a) {
        return array(0, false, a); //@674
    }
    final Object[] valuesToArray(Object[] a) {
        return array(1, false, a); //@689
    }
    Object[] array(int kind, boolean back, Object[] a) {
        int i = 0;
        for (Linked<K, V> x = back ? last : first; x != null; x = back ? x.before : x.after)
            a[i++] = kind == 0 ? x.key : kind == 1 ? x.value : x;
        if (i < a.length) a[i] = null;
        return a;
    }

    static String trace(int kind, boolean missing) {
        String s = "java.util.LinkedHashMap$LinkedHashIterator.nextNode(LinkedHashMap.java:" + (missing ? "1026" : "1024") + ")\n";
        if (kind == 0) return s + "java.util.LinkedHashMap$LinkedKeyIterator.next(LinkedHashMap.java:1047)";
        if (kind == 1) return s + "java.util.LinkedHashMap$LinkedValueIterator.next(LinkedHashMap.java:1053)";
        return s + "java.util.LinkedHashMap$LinkedEntryIterator.next(LinkedHashMap.java:1059)\njava.util.LinkedHashMap$LinkedEntryIterator.next(LinkedHashMap.java:1056)";
    }
    static final class LinkedHashIterator implements Iterator<Object> {
        private final LinkedHashMap<Object, Object> map;
        private Linked<Object, Object> next, current;
        private final int kind;
        private final boolean back;
        private int count;

        LinkedHashIterator(LinkedHashMap<?, ?> m, int kind, boolean back) {
            map = (LinkedHashMap<Object, Object>) m;
            this.kind = kind;
            this.back = back;
            count = map.modCount;
            next = back ? map.last : map.first;
        }
        public boolean hasNext() {
            return next != null;
        }
        public Object next() {
            if (map.modCount != count) Fail.raise(new ConcurrentModificationException(), trace(kind, false));
            if (next == null) Fail.raise(new NoSuchElementException(), trace(kind, true));
            current = next;
            next = back ? current.before : current.after;
            return kind == 0 ? current.key : kind == 1 ? current.value : current;
        }
        public void remove() {
            if (current == null) Fail.raise(new IllegalStateException(),
                "java.util.LinkedHashMap$LinkedHashIterator.remove(LinkedHashMap.java:1035)");
            if (map.modCount != count) Fail.raise(new ConcurrentModificationException(),
                "java.util.LinkedHashMap$LinkedHashIterator.remove(LinkedHashMap.java:1037)");
            Linked<Object, Object> e = current;
            current = null;
            map.removeNode(e.hash, e.key, null, true, true);
            count = map.modCount;
        }
    }

    static final class LinkedKeySet<K> extends AbstractSet<K> implements SequencedSet<K> {
        private final LinkedHashMap<Object, Object> map;
        private final boolean back;
        private final LinkedKeySet<K> root;

        LinkedKeySet(LinkedHashMap<?, ?> m) {
            map = (LinkedHashMap<Object, Object>) m;
            back = false;
            root = null;
        }
        LinkedKeySet(LinkedHashMap<?, ?> m, LinkedKeySet<K> r) {
            map = (LinkedHashMap<Object, Object>) m;
            back = true;
            root = r;
        }
        Source source() {
            return new Source.Walk((Collection<Object>) (Object) this);
        }
        public int size() {
            return map.size;
        }
        public void clear() {
            map.clear();
        }
        public Iterator<K> iterator() {
            return (Iterator<K>) (Iterator<?>) new LinkedHashIterator(map, 0, back);
        }
        public boolean contains(Object o) {
            return map.containsKey(o); //@703
        }
        public boolean remove(Object o) {
            return map.removeNode(HashMap.hash(o), o, null, true, false) != null; //@705
        }
        public Object[] toArray() {
            return (back ? map.last : map.first) == null ? new Object[0] : map.array(0, back, new Object[map.size]);
        }
        public <T> T[] toArray(T[] a) {
            return (T[]) (back ? map.array(0, back, map.prepareArray(a)) : map.keysToArray(map.prepareArray(a))); //@718
        }
        public void forEach(Consumer<? super K> action) {
            if (action == null) Fail.nothing(null); //@723
            int count = map.modCount;
            for (Linked<Object, Object> x = back ? map.last : map.first; x != null; x = back ? x.before : x.after)
                action.accept((K) x.key);
            if (map.modCount != count) Fail.changed(); //@733
        }
        public void addFirst(K e) {
            Fail.unsupported(null); //@735
        }
        public void addLast(K e) {
            Fail.unsupported(null); //@736
        }
        public K getFirst() {
            if (map.first == null) return LinkedHashMap.<K>nsee(); //@737
            return (K) (back ? map.last.key : map.first.key);
        }
        public K getLast() {
            if (map.first == null) return LinkedHashMap.<K>nsee(); //@738
            return (K) (back ? map.first.key : map.last.key);
        }
        public K removeFirst() {
            Linked<Object, Object> x = back ? map.last : map.first;
            if (x == null) return LinkedHashMap.<K>nsee(); //@740
            K k = (K) x.key;
            map.removeNode(x.hash, k, null, true, false);
            return k;
        }
        public K removeLast() {
            Linked<Object, Object> x = back ? map.first : map.last;
            if (x == null) return LinkedHashMap.<K>nsee(); //@745
            K k = (K) x.key;
            map.removeNode(x.hash, k, null, true, false);
            return k;
        }
        public SequencedSet<K> reversed() {
            if (back) return root;
            return new LinkedKeySet<K>(map, this);
        }
    }

    static final class LinkedValues<V> extends AbstractCollection<V> implements SequencedCollection<V> {
        private final LinkedHashMap<Object, Object> map;
        private final boolean back;
        private final LinkedValues<V> root;

        LinkedValues(LinkedHashMap<?, ?> m) {
            map = (LinkedHashMap<Object, Object>) m;
            back = false;
            root = null;
        }
        LinkedValues(LinkedHashMap<?, ?> m, LinkedValues<V> r) {
            map = (LinkedHashMap<Object, Object>) m;
            back = true;
            root = r;
        }
        Source source() {
            return new Source.Walk((Collection<Object>) (Object) this);
        }
        public int size() {
            return map.size;
        }
        public void clear() {
            map.clear();
        }
        public Iterator<V> iterator() {
            return (Iterator<V>) (Iterator<?>) new LinkedHashIterator(map, 1, back);
        }
        public boolean contains(Object o) {
            return back ? map.containsValue(o, true) : map.containsValue(o); //@811
        }
        public Object[] toArray() {
            return (back ? map.last : map.first) == null ? new Object[0] : map.array(1, back, new Object[map.size]);
        }
        public <T> T[] toArray(T[] a) {
            return (T[]) (back ? map.array(1, back, map.prepareArray(a)) : map.valuesToArray(map.prepareArray(a))); //@822
        }
        public void forEach(Consumer<? super V> action) {
            if (action == null) Fail.nothing(null); //@827
            int count = map.modCount;
            for (Linked<Object, Object> x = back ? map.last : map.first; x != null; x = back ? x.before : x.after)
                action.accept((V) x.value);
            if (map.modCount != count) Fail.changed(); //@837
        }
        public void addFirst(V e) {
            Fail.unsupported(null); //@839
        }
        public void addLast(V e) {
            Fail.unsupported(null); //@840
        }
        public V getFirst() {
            if (map.first == null) return LinkedHashMap.<V>nsee(); //@841
            return (V) (back ? map.last.value : map.first.value);
        }
        public V getLast() {
            if (map.first == null) return LinkedHashMap.<V>nsee(); //@842
            return (V) (back ? map.first.value : map.last.value);
        }
        public V removeFirst() {
            Linked<Object, Object> x = back ? map.last : map.first;
            if (x == null) return LinkedHashMap.<V>nsee(); //@844
            V v = (V) x.value;
            map.removeNode(x.hash, x.key, null, true, false);
            return v;
        }
        public V removeLast() {
            Linked<Object, Object> x = back ? map.first : map.last;
            if (x == null) return LinkedHashMap.<V>nsee(); //@849
            V v = (V) x.value;
            map.removeNode(x.hash, x.key, null, true, false);
            return v;
        }
        public SequencedCollection<V> reversed() {
            if (back) return root;
            return new LinkedValues<V>(map, this);
        }
    }

    static final class LinkedEntrySet<K, V> extends AbstractSet<Map.Entry<K, V>> implements SequencedSet<Map.Entry<K, V>> { //@908
        private final LinkedHashMap<Object, Object> map;
        private final boolean back;
        private final LinkedEntrySet<K, V> root;

        LinkedEntrySet(LinkedHashMap<?, ?> m) {
            map = (LinkedHashMap<Object, Object>) m;
            back = false;
            root = null;
        }
        LinkedEntrySet(LinkedHashMap<?, ?> m, LinkedEntrySet<K, V> r) {
            map = (LinkedHashMap<Object, Object>) m;
            back = true;
            root = r;
        }
        Source source() {
            return new Source.Walk((Collection<Object>) (Object) this);
        }
        public int size() {
            return map.size;
        }
        public void clear() {
            map.clear();
        }
        public Iterator<Map.Entry<K, V>> iterator() {
            return (Iterator<Map.Entry<K, V>>) (Iterator<?>) new LinkedHashIterator(map, 2, back);
        }
        public boolean contains(Object o) {
            if (!(o instanceof Map.Entry)) return false;
            Map.Entry<?, ?> e = (Map.Entry<?, ?>) o;
            Object key = e.getKey();
            Node<Object, Object> x = map.getNode(key); //@921
            return x != null && x.equals(e);
        }
        public boolean remove(Object o) {
            if (!(o instanceof Map.Entry)) return false;
            Map.Entry<?, ?> e = (Map.Entry<?, ?>) o;
            Object key = e.getKey();
            Object value = e.getValue();
            return map.removeNode(HashMap.hash(key), key, value, false, false) != null; //@928
        }
        public void forEach(Consumer<? super Map.Entry<K, V>> action) {
            if (action == null) Fail.nothing(null); //@939
            int count = map.modCount;
            for (Linked<Object, Object> x = back ? map.last : map.first; x != null; x = back ? x.before : x.after)
                action.accept((Map.Entry<K, V>) x);
            if (map.modCount != count) Fail.changed(); //@949
        }
        private static <T> T nsee() {
            Fail.element(); //@953
            return null;
        }
        public void addFirst(Map.Entry<K, V> e) {
            Fail.unsupported(null); //@957
        }
        public void addLast(Map.Entry<K, V> e) {
            Fail.unsupported(null); //@958
        }
        public Map.Entry<K, V> getFirst() {
            if (map.first == null) return nsee(); //@959
            return (Map.Entry<K, V>) (back ? map.last : map.first);
        }
        public Map.Entry<K, V> getLast() {
            if (map.first == null) return nsee(); //@960
            return (Map.Entry<K, V>) (back ? map.first : map.last);
        }
        public Map.Entry<K, V> removeFirst() {
            Linked<Object, Object> x = back ? map.last : map.first;
            if (x == null) return nsee(); //@962
            map.removeNode(x.hash, x.key, null, true, false);
            return (Map.Entry<K, V>) x;
        }
        public Map.Entry<K, V> removeLast() {
            Linked<Object, Object> x = back ? map.first : map.last;
            if (x == null) return nsee(); //@967
            map.removeNode(x.hash, x.key, null, true, false);
            return (Map.Entry<K, V>) x;
        }
        public SequencedSet<Map.Entry<K, V>> reversed() {
            if (back) return root;
            return new LinkedEntrySet<K, V>(map, this);
        }
    }
}
