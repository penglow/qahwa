package java.util;

public class TreeMap<K, V> extends AbstractMap<K, V> implements NavigableMap<K, V>, Cloneable, java.io.Serializable {
    final Comparator<? super K> comparator;
    Entry<K, V> root;
    int size, modCount;
    private KeySet<K> navigableKeySet, descendingKeySet;
    private Values<V> values;
    private EntrySet<K, V> entrySet;
    private Part<K, V> descendingMap;

    public TreeMap() {
        comparator = null;
    }
    public TreeMap(Comparator<? super K> comparator) {
        this.comparator = comparator;
    }
    public TreeMap(Map<? extends K, ? extends V> m) {
        comparator = null;
        putAll(m);
    }
    public TreeMap(SortedMap<K, ? extends V> m) {
        comparator = m.comparator();
        int n = m.size();
        if (n > 0) {
            root = buildFrom(m.entrySet().iterator(), n, null);
            size = n;
        }
    }

    int compare(Object k1, Object k2) {
        if (comparator != null) return comparator.compare((K) k1, (K) k2); //@1606
        if (k1 == null) Fail.nothing("Cannot invoke \"java.lang.Comparable.compareTo(Object)\" because \"k1\" is null"); //@1605
        return ((Comparable<Object>) k1).compareTo(k2); //@1605
    }

    // The same for a key that was compared before, so that it is known to be Comparable.
    static int compare(Comparable<Object> k1, Object k2) {
        return k1.compareTo(k2); //@1605
    }

    static final class Entry<K, V> implements Map.Entry<K, V> {
        K key;
        V value;
        Entry<K, V> left, right, up;
        boolean red;

        Entry(K key, V value, Entry<K, V> up) {
            this.key = key;
            this.value = value;
            this.up = up;
        }
        public K getKey() {
            return key;
        }
        public V getValue() {
            return value;
        }
        public V setValue(V newValue) {
            V old = value;
            value = newValue;
            return old;
        }
        public boolean equals(Object o) {
            if (!(o instanceof Map.Entry)) return false;
            Map.Entry<?, ?> e = (Map.Entry<?, ?>) o;
            return eq(key, e.getKey()) && eq(value, e.getValue());
        }
        public int hashCode() {
            return (key == null ? 0 : key.hashCode()) ^ (value == null ? 0 : value.hashCode());
        }
        public String toString() {
            return AbstractMap.text(key, value);
        }
        private static boolean eq(Object a, Object b) {
            return a == null ? b == null : a.equals(b);
        }
    }

    static boolean red(Entry<?, ?> x) {
        return x != null && x.red;
    }
    static <K, V> Entry<K, V> firstNode(Entry<K, V> x) {
        if (x == null) return null;
        while (x.left != null) x = x.left;
        return x;
    }
    static <K, V> Entry<K, V> lastNode(Entry<K, V> x) {
        if (x == null) return null;
        while (x.right != null) x = x.right;
        return x;
    }
    static <K, V> Entry<K, V> successor(Entry<K, V> x) {
        if (x.right != null) return firstNode(x.right);
        Entry<K, V> p = x.up;
        while (p != null && x == p.right) {
            x = p;
            p = p.up;
        }
        return p;
    }
    static <K, V> Entry<K, V> predecessor(Entry<K, V> x) {
        if (x.left != null) return lastNode(x.left);
        Entry<K, V> p = x.up;
        while (p != null && x == p.left) {
            x = p;
            p = p.up;
        }
        return p;
    }

    Entry<K, V> getEntry(Object key) {
        if (comparator != null) return getEntryUsingComparator(key); //@380
        Objects.requireNonNull(key); //@381
        Comparable<Object> k = (Comparable<Object>) key; //@383
        Entry<K, V> x = root;
        while (x != null) {
            int c = k.compareTo(x.key); //@386
            if (c == 0) return x;
            x = c < 0 ? x.left : x.right;
        }
        return null;
    }
    Entry<K, V> getEntryUsingComparator(Object key) {
        Entry<K, V> x = root;
        while (x != null) {
            int c = comparator.compare((K) key, x.key); //@410
            if (c == 0) return x;
            x = c < 0 ? x.left : x.right;
        }
        return null;
    }
    Entry<K, V> near(Object key, boolean below, boolean equal) {
        Entry<K, V> x = root, best = null;
        if (x == null) return null;
        int c = compare(key, x.key);
        Comparable<Object> k = comparator == null ? (Comparable<Object>) key : null;
        while (true) {
            if (c == 0 && equal) return x;
            if (c == 0 ? below : c < 0) {
                if (c != 0 && !below) best = x;
                x = x.left;
            } else {
                if (c != 0 && below) best = x;
                x = x.right;
            }
            if (x == null) return best;
            c = k != null ? compare(k, x.key) : compare(key, x.key);
        }
    }

    void replace(Entry<K, V> old, Entry<K, V> y) {
        Entry<K, V> p = old.up;
        if (p == null) root = y;
        else if (old == p.left) p.left = y;
        else p.right = y;
        if (y != null) y.up = p;
    }
    void rotate(Entry<K, V> x, boolean toLeft) {
        Entry<K, V> y = toLeft ? x.right : x.left;
        Entry<K, V> inner = toLeft ? y.left : y.right;
        replace(x, y);
        if (toLeft) {
            x.right = inner;
            y.left = x;
        } else {
            x.left = inner;
            y.right = x;
        }
        if (inner != null) inner.up = x;
        x.up = y;
    }
    void added(Entry<K, V> x) {
        x.red = true;
        while (red(x.up)) {
            Entry<K, V> top = x.up.up;
            boolean left = top.left == x.up;
            Entry<K, V> uncle = left ? top.right : top.left;
            if (red(uncle)) {
                x.up.red = false;
                uncle.red = false;
                top.red = true;
                x = top;
            } else {
                if (x == (left ? x.up.right : x.up.left)) {
                    x = x.up;
                    rotate(x, left);
                }
                x.up.red = false;
                top.red = true;
                rotate(top, !left);
            }
        }
        root.red = false;
    }
    // Adds `x` under `parent` on `right`.
    void insert(Entry<K, V> parent, boolean right, Entry<K, V> x) {
        if (parent == null) root = x;
        else if (right) parent.right = x;
        else parent.left = x;
        x.up = parent;
        size++;
        modCount++;
        added(x);
    }
    V addEntryToEmptyMap(K key, V value) {
        compare(key, key); //@810
        root = new Entry<K, V>(key, value, null);
        size = 1;
        modCount++;
        return null;
    }
    private V put(K key, V value, boolean replaceOld) {
        Entry<K, V> t = root;
        if (t == null) return addEntryToEmptyMap(key, value); //@819
        Entry<K, V> parent = null;
        boolean right = false;
        int c;
        if (comparator != null) {
            while (t != null) {
                parent = t;
                c = comparator.compare(key, t.key); //@829
                if (c == 0) {
                    V old = t.value;
                    if (replaceOld || old == null) t.value = value;
                    return old;
                }
                right = c > 0;
                t = right ? t.right : t.left;
            }
        } else {
            if (key == null) Objects.requireNonNull(key); //@843
            Comparable<Object> k = (Comparable<Object>) key; //@845
            while (t != null) {
                parent = t;
                c = k.compareTo(t.key); //@848
                if (c == 0) {
                    V old = t.value;
                    if (replaceOld || old == null) t.value = value;
                    return old;
                }
                right = c > 0;
                t = right ? t.right : t.left;
            }
        }
        insert(parent, right, new Entry<K, V>(key, value, null));
        return null;
    }
    boolean tooLow(Part<K, V> p, Object key) {
        if (p.fromStart) return false;
        int c = compare(key, p.low);
        return c < 0 || c == 0 && !p.lowIn;
    }
    boolean tooHigh(Part<K, V> p, Object key) {
        if (p.toEnd) return false;
        int c = compare(key, p.high);
        return c > 0 || c == 0 && !p.highIn;
    }
    boolean inRange(Part<K, V> p, Object key) {
        if (!p.fromStart) {
            int c = compare(key, p.low);
            if (c < 0 || c == 0 && !p.lowIn) return false;
        }
        if (!p.toEnd) {
            int c = compare(key, p.high);
            if (c > 0 || c == 0 && !p.highIn) return false;
        }
        return true;
    }

    void deleteNode(Entry<K, V> p) {
        modCount++;
        size--;
        if (p.left != null && p.right != null) {
            Entry<K, V> s = firstNode(p.right);
            p.key = s.key;
            p.value = s.value;
            p = s;
        }
        Entry<K, V> child = p.left != null ? p.left : p.right;
        Entry<K, V> parent = p.up;
        boolean black = !p.red;
        if (child != null) {
            replace(p, child);
        } else if (parent != null) {
            if (p == parent.left) parent.left = null;
            else parent.right = null;
        } else {
            root = null;
        }
        if (black) missing(child, parent);
        p.left = p.right = p.up = null;
    }
    void missing(Entry<K, V> x, Entry<K, V> above) {
        while (x != root && !red(x)) {
            boolean left = above.left == x;
            Entry<K, V> other = left ? above.right : above.left;
            if (other != null && red(other)) {
                other.red = false;
                above.red = true;
                rotate(above, left);
                other = left ? above.right : above.left;
            }
            if (other == null) {
                x = above;
                above = x.up;
                continue;
            }
            Entry<K, V> near = left ? other.left : other.right;
            Entry<K, V> far = left ? other.right : other.left;
            if (!red(near) && !red(far)) {
                other.red = true;
                x = above;
                above = x.up;
                continue;
            }
            if (!red(far)) {
                near.red = false;
                other.red = true;
                rotate(other, !left);
                far = other;
                other = near;
            }
            other.red = above.red;
            above.red = false;
            far.red = false;
            rotate(above, left);
            return;
        }
        if (x != null) x.red = false;
    }

    Entry<K, V> buildFrom(Iterator<? extends Map.Entry<? extends K, ? extends V>> it, int n, Entry<K, V> up) {
        int h = 0;
        while ((1L << (h + 1)) <= n) h++;
        boolean full = n == (1L << (h + 1)) - 1;
        return build(it, 0, n - 1, 0, full ? -1 : h, up);
    }
    Entry<K, V> build(Iterator<? extends Map.Entry<? extends K, ? extends V>> it, int lo, int hi, int level, int redLevel, Entry<K, V> up) {
        if (lo > hi) return null;
        int mid = (lo + hi) >>> 1;
        Entry<K, V> left = build(it, lo, mid - 1, level + 1, redLevel, null);
        Map.Entry<? extends K, ? extends V> me = it.next();
        Entry<K, V> e = new Entry<K, V>(me.getKey(), me.getValue(), null);
        e.left = left;
        if (left != null) left.up = e;
        e.right = build(it, mid + 1, hi, level + 1, redLevel, null);
        if (e.right != null) e.right.up = e;
        e.up = up;
        e.red = level == redLevel;
        return e;
    }

    public int size() {
        return size;
    }
    public boolean containsKey(Object key) {
        return getEntry(key) != null;
    }
    public boolean containsValue(Object value) {
        for (Entry<K, V> x = firstNode(root); x != null; x = successor(x))
            if (eq(value, x.value)) return true;
        return false;
    }
    static boolean eq(Object a, Object b) {
        return a == null ? b == null : a.equals(b);
    }
    static boolean valEq(Object a, Object b) {
        return a == b || a != null && a.equals(b);
    }
    public V get(Object key) {
        Entry<K, V> e = getEntry(key); //@291
        return e == null ? null : e.value;
    }
    public Comparator<? super K> comparator() {
        return comparator;
    }
    K key(Entry<K, V> e) {
        if (e == null) Fail.element(); //@1638
        return e.key;
    }
    public K firstKey() {
        return key(firstNode(root)); //@303
    }
    public K lastKey() {
        return key(lastNode(root)); //@310
    }
    public void putAll(Map<? extends K, ? extends V> m) {
        if (m == null) Fail.nothing("Cannot invoke \"java.util.Map.size()\" because \"map\" is null"); //@350
        int n = m.size();
        if (n == 0) return;
        if (size == 0 && m instanceof SortedMap && ((SortedMap<?, ?>) m).comparator() == comparator) {
            root = buildFrom(((SortedMap<K, ? extends V>) m).entrySet().iterator(), n, null);
            size = n;
            modCount++;
            return;
        }
        for (Map.Entry<? extends K, ? extends V> e : m.entrySet())
            put(e.getKey(), e.getValue());
    }
    public void forEach(BiConsumer<? super K, ? super V> action) {
        if (action == null) Fail.nothing(null);
        int count = modCount;
        for (Entry<K, V> e = firstNode(root); e != null; ) {
            Entry<K, V> next = successor(e);
            action.accept(e.key, e.value);
            if (modCount != count) Fail.changed();
            e = next;
        }
    }
    public void replaceAll(BiFunction<? super K, ? super V, ? extends V> function) {
        if (function == null) Fail.nothing(null);
        int count = modCount;
        for (Entry<K, V> e = firstNode(root); e != null; ) {
            Entry<K, V> next = successor(e);
            e.value = function.apply(e.key, e.value);
            if (modCount != count) Fail.changed();
            e = next;
        }
    }
    public V put(K key, V value) {
        return put(key, value, true); //@568
    }
    public V putIfAbsent(K key, V value) {
        return put(key, value, false);
    }
    public V remove(Object key) {
        Entry<K, V> e = getEntry(key);
        if (e == null) return null;
        V old = e.value;
        deleteNode(e);
        return old;
    }
    public boolean replace(K key, V oldValue, V newValue) {
        Entry<K, V> e = getEntry(key);
        if (e == null || !valEq(oldValue, e.value)) return false;
        e.value = newValue;
        return true;
    }
    public V replace(K key, V value) {
        Entry<K, V> e = getEntry(key);
        if (e == null) return null;
        V old = e.value;
        e.value = value;
        return old;
    }
    public void clear() {
        modCount++;
        size = 0;
        root = null;
    }
    public Object clone() {
        TreeMap<K, V> copy = (TreeMap<K, V>) Mem.copyObject(this);
        copy.root = null;
        copy.modCount = 0;
        copy.navigableKeySet = copy.descendingKeySet = null;
        copy.values = null;
        copy.entrySet = null;
        copy.descendingMap = null;
        if (size > 0) copy.root = copy.buildFrom(entrySet().iterator(), size, null);
        return copy;
    }

    public V computeIfAbsent(K key, Function<? super K, ? extends V> mappingFunction) {
        Objects.requireNonNull(mappingFunction); //@588
        Entry<K, V> t = root, parent = null;
        boolean right = false;
        if (t != null) {
            if (comparator == null) Objects.requireNonNull(key);
            while (t != null) {
                parent = t;
                int c = compare(key, t.key);
                if (c == 0) {
                    if (t.value != null) return t.value;
                    int count = modCount;
                    V v = mappingFunction.apply(key);
                    if (count != modCount) Fail.changed();
                    if (v == null) return null;
                    t.value = v;
                    return v;
                }
                right = c > 0;
                t = right ? t.right : t.left;
            }
        }
        int count = modCount;
        V v = mappingFunction.apply(key);
        if (count != modCount) Fail.changed();
        if (v == null) return null;
        if (root == null) {
            compare(key, key);
            root = new Entry<K, V>(key, v, null);
            size = 1;
            modCount++;
        } else {
            insert(parent, right, new Entry<K, V>(key, v, null));
        }
        return v;
    }
    public V computeIfPresent(K key, BiFunction<? super K, ? super V, ? extends V> remappingFunction) {
        if (remappingFunction == null) Fail.nothing(null);
        Entry<K, V> e = getEntry(key);
        if (e == null || e.value == null) return null;
        int count = modCount;
        V v = remappingFunction.apply(key, e.value);
        if (count != modCount) Fail.changed();
        if (v == null) deleteNode(e);
        else e.value = v;
        return v;
    }
    public V compute(K key, BiFunction<? super K, ? super V, ? extends V> remappingFunction) {
        if (remappingFunction == null) Fail.nothing(null);
        Entry<K, V> t = root, parent = null, found = null;
        boolean right = false;
        if (t != null) {
            if (comparator == null) Objects.requireNonNull(key);
            while (t != null) {
                parent = t;
                int c = compare(key, t.key);
                if (c == 0) {
                    found = t;
                    break;
                }
                right = c > 0;
                t = right ? t.right : t.left;
            }
        }
        int count = modCount;
        V v = remappingFunction.apply(key, found == null ? null : found.value);
        if (count != modCount) Fail.changed();
        if (v == null) {
            if (found != null) deleteNode(found);
            return null;
        }
        if (found != null) found.value = v;
        else if (root == null) {
            compare(key, key);
            root = new Entry<K, V>(key, v, null);
            size = 1;
            modCount++;
        } else {
            insert(parent, right, new Entry<K, V>(key, v, null));
        }
        return v;
    }
    public V merge(K key, V value, BiFunction<? super V, ? super V, ? extends V> remappingFunction) {
        Objects.requireNonNull(remappingFunction); //@741
        Objects.requireNonNull(value); //@742
        Entry<K, V> t = root, parent = null;
        boolean right = false;
        if (t == null) {
            compare(key, key);
        } else {
            if (comparator == null) Objects.requireNonNull(key);
            while (t != null) {
                parent = t;
                int c = compare(key, t.key);
                if (c == 0) {
                    if (t.value != null) {
                        int count = modCount;
                        V v = remappingFunction.apply(t.value, value);
                        if (count != modCount) Fail.changed();
                        if (v == null) deleteNode(t);
                        else t.value = v;
                        return v;
                    }
                    t.value = value;
                    return value;
                }
                right = c > 0;
                t = right ? t.right : t.left;
            }
        }
        int count = modCount;
        if (root == null) {
            root = new Entry<K, V>(key, value, null);
            size = 1;
            modCount++;
        } else {
            insert(parent, right, new Entry<K, V>(key, value, null));
        }
        return value;
    }

    public Map.Entry<K, V> lowerEntry(K key) {
        return export(near(key, true, false));
    }
    public K lowerKey(K key) {
        Entry<K, V> e = near(key, true, false);
        return e == null ? null : e.key;
    }
    public Map.Entry<K, V> floorEntry(K key) {
        return export(near(key, true, true));
    }
    public K floorKey(K key) {
        Entry<K, V> e = near(key, true, true);
        return e == null ? null : e.key;
    }
    public Map.Entry<K, V> ceilingEntry(K key) {
        return export(near(key, false, true));
    }
    public K ceilingKey(K key) {
        Entry<K, V> e = near(key, false, true);
        return e == null ? null : e.key;
    }
    public Map.Entry<K, V> higherEntry(K key) {
        return export(near(key, false, false));
    }
    public K higherKey(K key) {
        Entry<K, V> e = near(key, false, false);
        return e == null ? null : e.key;
    }
    static <K, V> Map.Entry<K, V> export(Entry<K, V> e) {
        return e == null ? null : new AbstractMap.SimpleImmutableEntry<K, V>(e.key, e.value);
    }
    public Map.Entry<K, V> firstEntry() {
        return export(firstNode(root));
    }
    public Map.Entry<K, V> lastEntry() {
        return export(lastNode(root));
    }
    public Map.Entry<K, V> pollFirstEntry() {
        Entry<K, V> e = firstNode(root);
        if (e == null) return null;
        Map.Entry<K, V> r = new AbstractMap.SimpleImmutableEntry<K, V>(e.key, e.value);
        deleteNode(e);
        return r;
    }
    public Map.Entry<K, V> pollLastEntry() {
        Entry<K, V> e = lastNode(root);
        if (e == null) return null;
        Map.Entry<K, V> r = new AbstractMap.SimpleImmutableEntry<K, V>(e.key, e.value);
        deleteNode(e);
        return r;
    }

    public NavigableMap<K, V> descendingMap() {
        if (descendingMap == null)
            descendingMap = new Part<K, V>(this, true, null, false, true, null, false, true);
        return descendingMap;
    }
    public Set<K> keySet() {
        return navigableKeySet();
    }
    public NavigableSet<K> navigableKeySet() {
        if (navigableKeySet == null) navigableKeySet = new KeySet<K>(this);
        return navigableKeySet;
    }
    public NavigableSet<K> descendingKeySet() {
        if (descendingKeySet == null) descendingKeySet = new KeySet<K>(descendingMap());
        return descendingKeySet;
    }
    public Collection<V> values() {
        if (values == null) values = new Values<V>(this);
        return values;
    }
    public Set<Map.Entry<K, V>> entrySet() {
        if (entrySet == null) entrySet = new EntrySet<K, V>(this);
        return entrySet;
    }
    public SortedMap<K, V> subMap(K fromKey, K toKey) {
        return subMap(fromKey, true, toKey, false);
    }
    public NavigableMap<K, V> subMap(K fromKey, boolean fromInclusive, K toKey, boolean toInclusive) {
        return new Part<K, V>(this, false, fromKey, fromInclusive, false, toKey, toInclusive, false);
    }
    public SortedMap<K, V> headMap(K toKey) {
        return headMap(toKey, false);
    }
    public NavigableMap<K, V> headMap(K toKey, boolean inclusive) {
        return new Part<K, V>(this, true, null, false, false, toKey, inclusive, false);
    }
    public SortedMap<K, V> tailMap(K fromKey) {
        return tailMap(fromKey, true);
    }
    public NavigableMap<K, V> tailMap(K fromKey, boolean inclusive) {
        return new Part<K, V>(this, false, fromKey, inclusive, true, null, false, false);
    }

    // ----- views and iterator -----------------------------------------------------------------------------

    static class PrivateEntryIterator<K, V> {
        final TreeMap<K, V> map;
        TreeMap.Entry<K, V> next, last;
        // The key where this stops. A deletion can give the node of the end another key, which is then found out.
        final Object end;
        final boolean down;
        final int kind;
        int expected;

        PrivateEntryIterator(TreeMap<K, V> map, TreeMap.Entry<K, V> next, TreeMap.Entry<K, V> end, boolean down, int kind) {
            this.map = map;
            this.next = next;
            this.end = end == null ? this : end.key;
            this.down = down;
            this.kind = kind;
            expected = map.modCount;
        }
        public boolean hasNext() {
            return next != null && next.key != end;
        }
        TreeMap.Entry<K, V> nextEntry() {
            if (next == null || next.key == end) Fail.element(); //@1520
            if (map.modCount != expected) Fail.changed(); //@1522
            TreeMap.Entry<K, V> e = next;
            last = e;
            next = down ? predecessor(e) : successor(e);
            return e;
        }
        Object nextValue0() {
            return nextEntry();
        }
        public void remove() {
            if (last == null) Fail.state();
            if (map.modCount != expected) Fail.changed();
            TreeMap.Entry<K, V> dead = last;
            boolean two = dead.left != null && dead.right != null;
            map.deleteNode(dead);
            if (!down && two) next = dead;
            last = null;
            expected = map.modCount;
        }
    }
    static final class KeyIterator<K, V> extends PrivateEntryIterator<K, V> implements Iterator<K> {
        KeyIterator(TreeMap<K, V> map, TreeMap.Entry<K, V> next, TreeMap.Entry<K, V> end, boolean down) {
            super(map, next, end, down, 0);
        }
        public K next() {
            return nextEntry().key; //@1576
        }
    }
    static final class ValueIterator<K, V> extends PrivateEntryIterator<K, V> implements Iterator<V> {
        ValueIterator(TreeMap<K, V> map, TreeMap.Entry<K, V> next, TreeMap.Entry<K, V> end, boolean down) {
            super(map, next, end, down, 1);
        }
        public V next() {
            return nextEntry().value; //@1567
        }
    }
    static final class EntryIterator<K, V> extends PrivateEntryIterator<K, V> implements Iterator<Map.Entry<K, V>> { //@1553
        EntryIterator(TreeMap<K, V> map, TreeMap.Entry<K, V> next, TreeMap.Entry<K, V> end, boolean down) {
            super(map, next, end, down, 2);
        }
        public Map.Entry<K, V> next() {
            return nextEntry(); //@1558
        }
    }

    Iterator<Entry<K, V>> rawWalk(int kind, boolean down) {
        Entry<K, V> start = down ? lastNode(root) : firstNode(root);
        return makeWalk(kind, this, start, null, down);
    }
    static <K, V> Iterator makeWalk(int kind, TreeMap<K, V> map, TreeMap.Entry<K, V> start, TreeMap.Entry<K, V> end, boolean down) {
        if (kind == 0) return (Iterator) new KeyIterator<K, V>(map, start, end, down);
        if (kind == 1) return (Iterator) new ValueIterator<K, V>(map, start, end, down);
        return (Iterator) new EntryIterator<K, V>(map, start, end, down);
    }

    // For the keys (0), values (1) or entries (2) of a map or a view of one.
    static Source streamSource(Collection<?> c, NavigableMap<?, ?> view, int kind) {
        if (view instanceof TreeMap) return new Elements((TreeMap<Object, Object>) view, kind, false);
        Part<Object, Object> part = (Part<Object, Object>) view;
        if (kind != 0) return new Source.Walk(c);
        return part.fromStart && part.toEnd && part.down ? new Elements(part.map, 0, true) : new Source.Walk(c, false);
    }
    private static class Elements extends Source {
        final TreeMap<Object, Object> map;
        final int kind;
        final boolean down;
        Entry<Object, Object> next;
        int expected, total;

        Elements(TreeMap<Object, Object> map, int kind, boolean down) {
            this.map = map;
            this.kind = kind;
            this.down = down;
            flags = Pipe.SIZED;
            if (kind != 1) flags |= Pipe.DISTINCT;
            if (kind == 0 && !down && map.comparator == null) flags |= Pipe.SORTED;
        }
        void snapshot() {
            expected = map.modCount;
            total = map.size;
            next = down ? lastNode(map.root) : firstNode(map.root);
        }
        long size() {
            return total;
        }
        private void send(Sink s, Entry<Object, Object> e) {
            s.accept(kind == 0 ? e.key : kind == 1 ? e.value : e);
        }
        boolean one(Sink s) {
            if (next == null) return false;
            Entry<Object, Object> e = next;
            next = down ? predecessor(e) : successor(e);
            send(s, e);
            if (map.modCount != expected) Fail.changed();
            return true;
        }
        void all(Sink s) {
            Entry<Object, Object> e = next;
            if (e == null) return;
            while (e != null) {
                send(s, e);
                e = down ? predecessor(e) : successor(e);
            }
            next = null;
            if (map.modCount != expected) Fail.changed();
        }
    }
    static class KeySet<E> extends AbstractSet<E> implements NavigableSet<E> {
        final NavigableMap<E, ?> map;

        KeySet(NavigableMap<E, ?> m) {
            map = m;
        }
        Source source() {
            return TreeMap.streamSource(this, map, 0);
        }
        public int size() {
            return map.size();
        }
        public boolean isEmpty() {
            return map.isEmpty();
        }
        public boolean contains(Object o) {
            return map.containsKey(o);
        }
        public boolean remove(Object o) {
            int old = map.size();
            map.remove(o);
            return map.size() != old;
        }
        public void clear() {
            map.clear();
        }
        public Iterator<E> iterator() {
            return TreeMap.walkOf(map, 0, false);
        }
        public Iterator<E> descendingIterator() {
            return TreeMap.walkOf(map, 0, true);
        }
        public Comparator<? super E> comparator() {
            return map.comparator();
        }
        public E first() {
            return map.firstKey();
        }
        public E last() {
            return map.lastKey();
        }
        public E lower(E e) {
            return map.lowerKey(e);
        }
        public E floor(E e) {
            return map.floorKey(e);
        }
        public E ceiling(E e) {
            return map.ceilingKey(e);
        }
        public E higher(E e) {
            return map.higherKey(e);
        }
        public E pollFirst() {
            Map.Entry<E, ?> e = map.pollFirstEntry();
            return e == null ? null : e.getKey();
        }
        public E pollLast() {
            Map.Entry<E, ?> e = map.pollLastEntry();
            return e == null ? null : e.getKey();
        }
        public NavigableSet<E> descendingSet() {
            return new KeySet<E>(map.descendingMap());
        }
        public SortedSet<E> subSet(E fromElement, E toElement) {
            return subSet(fromElement, true, toElement, false);
        }
        public NavigableSet<E> subSet(E fromElement, boolean fromInclusive, E toElement, boolean toInclusive) {
            return new KeySet<E>(map.subMap(fromElement, fromInclusive, toElement, toInclusive));
        }
        public SortedSet<E> headSet(E toElement) {
            return headSet(toElement, false);
        }
        public NavigableSet<E> headSet(E toElement, boolean inclusive) {
            return new KeySet<E>(map.headMap(toElement, inclusive));
        }
        public SortedSet<E> tailSet(E fromElement) {
            return tailSet(fromElement, true);
        }
        public NavigableSet<E> tailSet(E fromElement, boolean inclusive) {
            return new KeySet<E>(map.tailMap(fromElement, inclusive));
        }
    }
    static class Values<V> extends AbstractCollection<V> {
        final NavigableMap<?, V> map;

        Values(NavigableMap<?, V> m) {
            map = m;
        }
        Source source() {
            return TreeMap.streamSource(this, map, 1);
        }
        public int size() {
            return map.size();
        }
        public boolean isEmpty() {
            return map.isEmpty();
        }
        public boolean contains(Object o) {
            return map.containsValue(o);
        }
        public Iterator<V> iterator() {
            return (Iterator) TreeMap.walkOf(map, 1, false);
        }
        public boolean remove(Object o) {
            if (map instanceof Part) return super.remove(o);
            Iterator<V> it = iterator();
            while (it.hasNext()) {
                V v = it.next();
                if (v == null ? o == null : v.equals(o)) {
                    it.remove();
                    return true;
                }
            }
            return false;
        }
        public void clear() {
            map.clear();
        }
    }
    static class EntrySet<K, V> extends AbstractSet<Map.Entry<K, V>> {
        final NavigableMap<K, V> map;

        EntrySet(NavigableMap<K, V> m) {
            map = m;
        }
        Source source() {
            return TreeMap.streamSource(this, map, 2);
        }
        public int size() {
            return map.size();
        }
        public boolean isEmpty() {
            return map.isEmpty();
        }
        public Iterator<Map.Entry<K, V>> iterator() {
            return (Iterator) TreeMap.walkOf(map, 2, false);
        }
        public boolean contains(Object o) {
            if (!(o instanceof Map.Entry)) return false;
            Map.Entry<?, ?> e = (Map.Entry<?, ?>) o;
            return partContains(map, e.getKey(), e.getValue());
        }
        public boolean remove(Object o) {
            if (!(o instanceof Map.Entry)) return false;
            Map.Entry<?, ?> e = (Map.Entry<?, ?>) o;
            return partRemove(map, e.getKey(), e.getValue());
        }
        public void clear() {
            map.clear();
        }
        public boolean add(Map.Entry<K, V> e) {
            Fail.unsupported(null);
            return false;
        }
    }
    static <E> Iterator<E> walkOf(NavigableMap<E, ?> map, int kind, boolean reverse) {
        if (map instanceof TreeMap) {
            TreeMap<E, ?> t = (TreeMap<E, ?>) map;
            Iterator it = t.rawWalk(kind, reverse);
            return it;
        }
        Part<E, ?> p = (Part<E, ?>) map;
        return (Iterator<E>) p.walk(kind, reverse);
    }
    boolean containsEntry(Object key, Object value) {
        Entry<K, V> e = getEntry(key);
        return e != null && eq(e.value, value);
    }
    boolean removeEntry(Object key, Object value) {
        Entry<K, V> e = getEntry(key);
        if (e == null || !eq(e.value, value)) return false;
        deleteNode(e);
        return true;
    }

    // ----- Part: all submap views -------------------------------------------------------------------------

    static final class NavigableSubMap {
        static void put() {
            Fail.argument("key out of range"); //@1834
        }
    }

    static final class Part<K, V> extends AbstractMap<K, V> implements NavigableMap<K, V> {
        final TreeMap<K, V> map;
        final boolean fromStart, toEnd;
        final K low, high;
        final boolean lowIn, highIn, down;
        private KeySet<K> keySet, descendingKeySet;
        private Values<V> values;
        private EntrySet<K, V> entrySet;
        private Part<K, V> descendingMap;
        private int cachedSize = -1, cachedMod;

        Part(TreeMap<K, V> map, boolean fromStart, K low, boolean lowIn, boolean toEnd, K high, boolean highIn, boolean down) {
            this.map = map;
            this.fromStart = fromStart;
            this.low = low;
            this.lowIn = lowIn;
            this.toEnd = toEnd;
            this.high = high;
            this.highIn = highIn;
            this.down = down;
            if (!fromStart && !toEnd) {
                if (map.compare(low, high) > 0) Fail.argument("fromKey > toKey");
            } else {
                if (!fromStart) map.compare(low, low);
                if (!toEnd) map.compare(high, high);
            }
        }

        boolean tooLow(Object key) {
            return map.tooLow(this, key);
        }
        boolean tooHigh(Object key) {
            return map.tooHigh(this, key);
        }
        boolean inRange(Object key) {
            return map.inRange(this, key);
        }
        K keyOf(TreeMap.Entry<K, V> e) {
            if (e == null) Fail.element();
            return e.key;
        }

        // First in view order, with the opposite bound check.
        TreeMap.Entry<K, V> firstRaw() {
            if (!down) {
                if (fromStart) return firstNode(map.root);
                return map.near(low, false, lowIn);
            }
            if (toEnd) return lastNode(map.root);
            return map.near(high, true, highIn);
        }
        TreeMap.Entry<K, V> lastRaw() {
            if (!down) {
                if (toEnd) return lastNode(map.root);
                return map.near(high, true, highIn);
            }
            if (fromStart) return firstNode(map.root);
            return map.near(low, false, lowIn);
        }
        TreeMap.Entry<K, V> firstEntry0() {
            TreeMap.Entry<K, V> e = firstRaw();
            if (e == null) return null;
            if (!down) {
                if (!toEnd && tooHigh(e.key)) return null;
            } else {
                if (!fromStart && tooLow(e.key)) return null;
            }
            return e;
        }
        TreeMap.Entry<K, V> lastEntry0() {
            TreeMap.Entry<K, V> e = lastRaw();
            if (e == null) return null;
            if (!down) {
                if (!fromStart && tooLow(e.key)) return null;
            } else {
                if (!toEnd && tooHigh(e.key)) return null;
            }
            return e;
        }
        TreeMap.Entry<K, V> fence() {
            if (!down) {
                if (toEnd) return null;
                return map.near(high, false, !highIn);
            }
            if (fromStart) return null;
            return map.near(low, true, !lowIn);
        }
        Iterator<TreeMap.Entry<K, V>> walk(int kind, boolean reverse) {
            boolean dir = down != reverse;
            TreeMap.Entry<K, V> start = reverse ? lastEntry0() : firstEntry0();
            TreeMap.Entry<K, V> end;
            if (!reverse) end = fence();
            else end = !down ? lowerFence() : upperFence();
            return TreeMap.makeWalk(kind, map, start, end, dir);
        }
        TreeMap.Entry<K, V> lowerFence() {
            if (fromStart) return null;
            return map.near(low, true, !lowIn);
        }
        TreeMap.Entry<K, V> upperFence() {
            if (toEnd) return null;
            return map.near(high, false, !highIn);
        }

        public Comparator<? super K> comparator() {
            if (!down) return map.comparator();
            return Collections.reverseOrder(map.comparator());
        }
        public int size() {
            if (fromStart && toEnd) return map.size;
            if (cachedSize >= 0 && cachedMod == map.modCount) return cachedSize;
            TreeMap.Entry<K, V> start = firstRaw();
            boolean ok = start != null;
            if (ok && !down && !toEnd && tooHigh(start.key)) ok = false;
            if (ok && down && !fromStart && tooLow(start.key)) ok = false;
            TreeMap.Entry<K, V> end = fence();
            int n = 0;
            if (ok)
                for (TreeMap.Entry<K, V> e = start; e != null && e != end; e = down ? predecessor(e) : successor(e)) n++;
            cachedSize = n;
            cachedMod = map.modCount;
            return n;
        }
        public boolean isEmpty() {
            if (fromStart && toEnd) return map.size == 0;
            TreeMap.Entry<K, V> e = fromStart ? firstNode(map.root) : map.near(low, false, lowIn);
            if (e == null) return true;
            if (!toEnd) {
                if (tooHigh(e.key)) return true;
                tooHigh(e.key);
            }
            return false;
        }
        public boolean containsKey(Object key) {
            return inRange(key) && map.containsKey(key);
        }
        public boolean containsValue(Object value) {
            TreeMap.Entry<K, V> e = firstEntry0();
            TreeMap.Entry<K, V> end = fence();
            while (e != null && e != end) {
                if (eq(value, e.value)) return true;
                e = down ? predecessor(e) : successor(e);
            }
            return false;
        }
        public V get(Object key) {
            return inRange(key) ? map.get(key) : null;
        }
        public V remove(Object key) {
            if (!inRange(key)) return null;
            return map.remove(key);
        }
        public boolean remove(Object key, Object value) {
            Object v = get(key);
            if (!valEq(v, value) || v == null && !containsKey(key)) return false;
            remove(key);
            return true;
        }
        public V put(K key, V value) {
            if (!inRange(key)) NavigableSubMap.put();
            return map.put(key, value);
        }
        public V putIfAbsent(K key, V value) {
            if (!inRange(key)) Fail.argument("key out of range");
            return map.putIfAbsent(key, value);
        }
        public V computeIfAbsent(K key, Function<? super K, ? extends V> f) {
            if (!inRange(key)) {
                if (f == null) Fail.nothing("Cannot invoke \"java.util.function.Function.apply(Object)\" because \"mappingFunction\" is null");
                V v = f.apply(key);
                if (v != null) Fail.argument("key out of range");
                return null;
            }
            return map.computeIfAbsent(key, f);
        }
        public V computeIfPresent(K key, BiFunction<? super K, ? super V, ? extends V> f) {
            if (!inRange(key)) return null;
            if (f == null) Fail.nothing(null);
            return map.computeIfPresent(key, f);
        }
        public V compute(K key, BiFunction<? super K, ? super V, ? extends V> f) {
            if (!inRange(key)) {
                if (f == null) Fail.nothing("Cannot invoke \"java.util.function.BiFunction.apply(Object, Object)\" because \"remappingFunction\" is null");
                V v = f.apply(key, null);
                if (v != null) Fail.argument("key out of range");
                return null;
            }
            return map.compute(key, f);
        }
        public V merge(K key, V value, BiFunction<? super V, ? super V, ? extends V> f) {
            if (!inRange(key)) Fail.argument("key out of range");
            return map.merge(key, value, f);
        }
        public void clear() {
            if (fromStart && toEnd) {
                map.clear();
                return;
            }
            TreeMap.Entry<K, V> e = firstEntry0();
            TreeMap.Entry<K, V> end = fence();
            while (e != null && e != end) {
                if (down) {
                    TreeMap.Entry<K, V> nx = predecessor(e);
                    if (nx == end) {
                        map.deleteNode(e);
                        return;
                    }
                    map.deleteNode(e);
                    e = nx;
                    if (e == end) return;
                } else {
                    TreeMap.Entry<K, V> nx = successor(e);
                    boolean two = e.left != null && e.right != null;
                    boolean last = nx == end;
                    map.deleteNode(e);
                    if (last) return;
                    if (!two) e = nx;
                }
            }
        }
        public Map.Entry<K, V> lowerEntry(K key) {
            return export(nav(key, true, false));
        }
        public K lowerKey(K key) {
            TreeMap.Entry<K, V> e = nav(key, true, false);
            return e == null ? null : e.key;
        }
        public Map.Entry<K, V> floorEntry(K key) {
            return export(nav(key, true, true));
        }
        public K floorKey(K key) {
            TreeMap.Entry<K, V> e = nav(key, true, true);
            return e == null ? null : e.key;
        }
        public Map.Entry<K, V> ceilingEntry(K key) {
            return export(nav(key, false, true));
        }
        public K ceilingKey(K key) {
            TreeMap.Entry<K, V> e = nav(key, false, true);
            return e == null ? null : e.key;
        }
        public Map.Entry<K, V> higherEntry(K key) {
            return export(nav(key, false, false));
        }
        public K higherKey(K key) {
            TreeMap.Entry<K, V> e = nav(key, false, false);
            return e == null ? null : e.key;
        }
        TreeMap.Entry<K, V> nav(K key, boolean below, boolean equal) {
            if (!down) return below ? navBelow(key, equal) : navAbove(key, equal);
            return below ? navAbove(key, equal) : navBelow(key, equal);
        }
        TreeMap.Entry<K, V> navBelow(K key, boolean equal) {
            Object k = key;
            boolean eq = equal;
            if (!toEnd) {
                int c = map.compare(k, high);
                if (c > 0) {
                    k = high;
                    eq = highIn;
                } else if (c == 0) {
                    if (!highIn) {
                        k = high;
                        eq = false;
                    } else {
                        eq = equal;
                    }
                }
            }
            TreeMap.Entry<K, V> e = map.near(k, true, eq);
            if (e == null) return null;
            if (!fromStart && tooLow(e.key)) return null;
            return e;
        }
        TreeMap.Entry<K, V> navAbove(K key, boolean equal) {
            Object k = key;
            boolean eq = equal;
            if (!fromStart) {
                int c = map.compare(k, low);
                if (c < 0) {
                    k = low;
                    eq = lowIn;
                } else if (c == 0) {
                    if (!lowIn) {
                        k = low;
                        eq = false;
                    } else {
                        eq = equal;
                    }
                }
            }
            TreeMap.Entry<K, V> e = map.near(k, false, eq);
            if (e == null) return null;
            if (!toEnd && tooHigh(e.key)) return null;
            return e;
        }
        public Map.Entry<K, V> firstEntry() {
            return export(firstEntry0());
        }
        public Map.Entry<K, V> lastEntry() {
            return export(lastEntry0());
        }
        public Map.Entry<K, V> pollFirstEntry() {
            TreeMap.Entry<K, V> e = firstEntry0();
            if (e == null) return null;
            Map.Entry<K, V> r = new AbstractMap.SimpleImmutableEntry<K, V>(e.key, e.value);
            map.deleteNode(e);
            return r;
        }
        public Map.Entry<K, V> pollLastEntry() {
            TreeMap.Entry<K, V> e = lastEntry0();
            if (e == null) return null;
            Map.Entry<K, V> r = new AbstractMap.SimpleImmutableEntry<K, V>(e.key, e.value);
            map.deleteNode(e);
            return r;
        }
        public K firstKey() {
            return keyOf(firstEntry0());
        }
        public K lastKey() {
            return keyOf(lastEntry0());
        }
        public NavigableMap<K, V> descendingMap() {
            if (descendingMap == null)
                descendingMap = new Part<K, V>(map, fromStart, low, lowIn, toEnd, high, highIn, !down);
            return descendingMap;
        }
        public NavigableMap<K, V> subMap(K fromKey, boolean fromInclusive, K toKey, boolean toInclusive) {
            if (!fromStart) {
                int c = map.compare(fromKey, low);
                if (c < 0 || c == 0 && fromInclusive && !lowIn)
                    Fail.argument("fromKey out of range");
            }
            if (!toEnd) {
                if (fromInclusive) {
                    int c = map.compare(fromKey, high);
                    if (c > 0 || c == 0 && !highIn) Fail.argument("fromKey out of range");
                } else {
                    int c = map.compare(high, fromKey);
                    if (c < 0) Fail.argument("fromKey out of range");
                }
            }
            if (!fromStart) {
                int c = map.compare(toKey, low);
                if (c < 0 || c == 0 && toInclusive && !lowIn)
                    Fail.argument("toKey out of range");
            }
            if (!toEnd) {
                if (toInclusive) {
                    int c = map.compare(toKey, high);
                    if (c > 0 || c == 0 && !highIn) Fail.argument("toKey out of range");
                } else {
                    int c = map.compare(high, toKey);
                    if (c < 0) Fail.argument("toKey out of range");
                }
            }
            if (!down)
                return new Part<K, V>(map, false, fromKey, fromInclusive, false, toKey, toInclusive, false);
            return new Part<K, V>(map, false, toKey, toInclusive, false, fromKey, fromInclusive, true);
        }
        public SortedMap<K, V> subMap(K fromKey, K toKey) {
            return subMap(fromKey, true, toKey, false);
        }
        public NavigableMap<K, V> headMap(K toKey, boolean inclusive) {
            if (!fromStart) {
                int c = map.compare(toKey, low);
                if (c < 0 || c == 0 && inclusive && !lowIn) Fail.argument("toKey out of range");
            }
            if (!toEnd) {
                if (inclusive) {
                    int c = map.compare(toKey, high);
                    if (c > 0 || c == 0 && !highIn) Fail.argument("toKey out of range");
                } else {
                    int c = map.compare(high, toKey);
                    if (c < 0) Fail.argument("toKey out of range");
                }
            }
            if (!down)
                return new Part<K, V>(map, fromStart, low, lowIn, false, toKey, inclusive, false);
            return new Part<K, V>(map, false, toKey, inclusive, toEnd, high, highIn, true);
        }
        public SortedMap<K, V> headMap(K toKey) {
            return headMap(toKey, false);
        }
        public NavigableMap<K, V> tailMap(K fromKey, boolean inclusive) {
            if (!fromStart) {
                int c = map.compare(fromKey, low);
                if (c < 0 || c == 0 && inclusive && !lowIn) Fail.argument("fromKey out of range");
            }
            if (!toEnd) {
                if (inclusive) {
                    int c = map.compare(fromKey, high);
                    if (c > 0 || c == 0 && !highIn) Fail.argument("fromKey out of range");
                } else {
                    int c = map.compare(high, fromKey);
                    if (c < 0) Fail.argument("fromKey out of range");
                }
            }
            if (!down)
                return new Part<K, V>(map, false, fromKey, inclusive, toEnd, high, highIn, false);
            return new Part<K, V>(map, fromStart, low, lowIn, false, fromKey, inclusive, true);
        }
        public SortedMap<K, V> tailMap(K fromKey) {
            return tailMap(fromKey, true);
        }
        public Set<K> keySet() {
            if (keySet == null) keySet = new KeySet<K>(this);
            return keySet;
        }
        public NavigableSet<K> navigableKeySet() {
            return (NavigableSet<K>) keySet();
        }
        public NavigableSet<K> descendingKeySet() {
            if (descendingKeySet == null) descendingKeySet = new KeySet<K>(descendingMap());
            return descendingKeySet;
        }
        public Collection<V> values() {
            if (values == null) values = new Values<V>(this);
            return values;
        }
        public Set<Map.Entry<K, V>> entrySet() {
            if (entrySet == null) entrySet = new EntrySet<K, V>(this);
            return entrySet;
        }
    }

    // ----- Part methods shared with EntrySet --------------------------------------------------------------

    static boolean partContains(NavigableMap<?, ?> map, Object key, Object value) {
        if (map instanceof Part) {
            Part<?, ?> p = (Part<?, ?>) map;
            if (!p.inRange(key)) return false;
            TreeMap.Entry<?, ?> e = p.map.getEntry(key);
            return e != null && eq(e.value, value);
        }
        TreeMap<?, ?> t = (TreeMap<?, ?>) map;
        TreeMap.Entry<?, ?> e = t.getEntry(key);
        return e != null && eq(e.value, value);
    }
    static boolean partRemove(NavigableMap<?, ?> map, Object key, Object value) {
        if (map instanceof Part) {
            Part<?, ?> p = (Part<?, ?>) map;
            if (!p.inRange(key)) return false;
            map = p.map;
        }
        TreeMap<?, ?> t = (TreeMap<?, ?>) map;
        TreeMap.Entry<?, ?> e = t.getEntry(key);
        if (e == null || !eq(e.value, value)) return false;
        t.deleteNode0(e);
        return true;
    }
    void deleteNode0(TreeMap.Entry<?, ?> e) {
        deleteNode((TreeMap.Entry<K, V>) e);
    }
    void buildKeys(Iterator<? extends K> it, int n, Object value) {
        root = buildKey(it, 0, n - 1, 0, redLevel(n), null, value);
        size = n;
    }
    static int redLevel(int n) {
        int h = 0;
        while ((1L << (h + 1)) <= n) h++;
        return n == (1L << (h + 1)) - 1 ? -1 : h;
    }
    TreeMap.Entry<K, V> buildKey(Iterator<? extends K> it, int lo, int hi, int level, int red, TreeMap.Entry<K, V> up, Object value) {
        if (lo > hi) return null;
        int mid = (lo + hi) >>> 1;
        TreeMap.Entry<K, V> left = buildKey(it, lo, mid - 1, level + 1, red, null, value);
        K key = it.next();
        TreeMap.Entry<K, V> e = new TreeMap.Entry<K, V>(key, (V) value, null);
        e.left = left;
        if (left != null) left.up = e;
        e.right = buildKey(it, mid + 1, hi, level + 1, red, null, value);
        if (e.right != null) e.right.up = e;
        e.up = up;
        e.red = level == red;
        return e;
    }
}
