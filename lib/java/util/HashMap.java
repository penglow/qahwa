package java.util;

// The order of the keys is the JDK's; experiments/algorithms/CrowdedProbe.java is the model that found its rules. A
// bucket is a list. One with many keys is a red-black tree as well: the list has the order, the tree finds the keys.
public class HashMap<K, V> extends AbstractMap<K, V> implements Map<K, V>, Cloneable, java.io.Serializable {
    // The most buckets that a map can have.
    private static final int MOST = 1 << 30;

    // Null until there is a key.
    Node<K, V>[] table;
    int size, modCount;
    // With more keys than this the table doubles. Without a table, the size of the first one, or 0 for the usual 16.
    int limit;
    final float load;
    private Set<Map.Entry<K, V>> entries;

    public HashMap() {
        load = 0.75f;
    }
    public HashMap(int initialCapacity) {
        this(initialCapacity, 0.75f); //@470
    }
    public HashMap(int initialCapacity, float loadFactor) {
        if (initialCapacity < 0) Fail.argument("Illegal initial capacity: " + initialCapacity); //@447
        if (!(loadFactor > 0)) Fail.argument("Illegal load factor: " + loadFactor); //@452
        load = loadFactor;
        limit = buckets(initialCapacity);
    }
    public HashMap(Map<? extends K, ? extends V> m) {
        load = 0.75f;
        putMapEntries(m, false); //@493
    }
    public static <K, V> HashMap<K, V> newHashMap(int numMappings) {
        if (numMappings < 0) Fail.argument("Negative number of mappings: " + numMappings); //@2583
        return new HashMap<K, V>(roomFor(numMappings));
    }

    // The capacity for `n` keys.
    static int roomFor(int n) {
        return (int) Math.ceil(n / 0.75);
    }
    // The next power of two.
    private static int buckets(int n) {
        int b = 1;
        while (b < n && b < MOST) b <<= 1;
        return b;
    }
    static int hash(Object key) {
        if (key == null) return 0;
        int h = key.hashCode(); //@338
        return h ^ h >>> 16;
    }

    Node<K, V> make(int h, K k, V v, Node<K, V> n) {
        return new Node<K, V>(h, k, v, n);
    }
    void placed(Node<K, V> old, Node<K, V> x) { }
    void gone(Node<K, V> x) { }
    void used(Node<K, V> x) { }
    void grown() { }

    // Makes the first table, or one that is twice as large.
    private Node<K, V>[] resize() {
        Node<K, V>[] old = table;
        int n = old == null ? 0 : old.length, length = n == 0 ? limit == 0 ? 16 : limit : n << 1, next = 0;
        if (n == MOST) {
            limit = Integer.MAX_VALUE;
            return old;
        }
        if (n == 0 && limit == 0) next = 12;
        else if (n >= 16 && length < MOST) next = limit << 1;
        if (next == 0) {
            float f = length * load;
            next = length < MOST && f < MOST ? (int) f : Integer.MAX_VALUE;
        }
        limit = next;
        Node<K, V>[] t = (Node<K, V>[]) new Node[length];
        table = t;
        for (int i = 0; i < n; i++) {
            Node<K, V> x = old[i];
            if (x == null) continue;
            old[i] = null;
            boolean tree = x instanceof TreeNode;
            // Each key stays at `i` or moves by `n`, and the order stays.
            Node<K, V> low = null, high = null;
            int lows = 0, highs = 0;
            while (x != null) {
                Node<K, V> rest = x.next;
                boolean up = (x.hash & n) != 0;
                Node<K, V> last = up ? high : low;
                x.next = null;
                if (last == null) t[up ? i + n : i] = x;
                else last.next = x;
                if (tree) ((TreeNode<K, V>) x).prev = (TreeNode<K, V>) last;
                if (up) {
                    high = x;
                    highs++;
                } else {
                    low = x;
                    lows++;
                }
                x = rest;
            }
            if (tree) {
                settle(t, i, lows, highs);
                settle(t, i + n, highs, lows);
            }
        }
        return t;
    }
    // What was one tree is now two buckets. This one has `n` of the keys, and the other one the `others`.
    private void settle(Node<K, V>[] t, int i, int n, int others) {
        if (n == 0) return;
        if (n <= 6) t[i] = plain(t[i]);
        else if (others > 0) treeify(t, i);
    }
    // The nodes of a tree as ones of a list.
    private Node<K, V> plain(Node<K, V> x) {
        Node<K, V> first = null, last = null;
        for (; x != null; x = x.next) {
            Node<K, V> y = make(x.hash, x.key, x.value, null);
            placed(x, y);
            if (last == null) first = y;
            else last.next = y;
            last = y;
        }
        return first;
    }
    // Bucket `i` got many keys.
    private void crowd(int i) {
        Node<K, V>[] t = table;
        if (t.length < 64) {
            resize();
            return;
        }
        TreeNode<K, V> last = null;
        for (Node<K, V> x = t[i]; x != null; x = x.next) {
            TreeNode<K, V> y = new TreeNode<K, V>(x.hash, x.key, x.value);
            placed(x, y);
            y.prev = last;
            if (last == null) t[i] = y;
            else last.next = y;
            last = y;
        }
        treeify(t, i);
    }
    // Builds the tree over the list in bucket `i`.
    private static <K, V> void treeify(Node<K, V>[] t, int i) {
        TreeNode<K, V> root = null;
        for (TreeNode<K, V> x = (TreeNode<K, V>) t[i]; x != null; x = (TreeNode<K, V>) x.next) {
            x.up = x.left = x.right = null;
            if (root != null) x.hang(root);
            root = x.added();
        }
        root.front(t, i);
    }

    final Node<K, V> getNode(Object key) {
        Node<K, V>[] t = table;
        if (t == null) return null;
        int h = hash(key); //@577
        Node<K, V> x = t[h & t.length - 1];
        if (x == null) return null;
        if (x.hash == h && (x.key == key || key != null && key.equals(x.key))) return x; //@579
        if (x instanceof TreeNode) return ((TreeNode<K, V>) x).getTreeNode(h, key); //@583
        while ((x = x.next) != null)
            if (x.hash == h && (x.key == key || key != null && key.equals(x.key))) return x; //@586
        return null;
    }
    // Looks for a key with this hash from the node `x` of its bucket on. The caller has the line for the trace.
    private static <K, V> Node<K, V> look(Node<K, V> x, int h, Object key) {
        if (x instanceof TreeNode) return ((TreeNode<K, V>) x).getTreeNode(h, key);
        while (x != null && !(x.hash == h && (x.key == key || key != null && key.equals(x.key)))) x = x.next;
        return x;
    }
    final V putVal(int h, K key, V value, boolean replace, boolean grow) {
        Node<K, V>[] t = table;
        if (t == null) t = resize();
        int i = h & t.length - 1, n = 1;
        Node<K, V> x = t[i];
        if (x == null) {
            Node<K, V> y = make(h, key, value, null);
            t[i] = y;
            placed(null, y);
        } else {
            if (x.hash != h || x.key != key && (key == null || !key.equals(x.key))) { //@642
                if (x instanceof TreeNode) {
                    x = ((TreeNode<K, V>) x).putTreeVal(this, t, i, h, key, value); //@645
                } else {
                    Node<K, V> last = x;
                    while ((x = last.next) != null) {
                        if (x.hash == h && (x.key == key || key != null && key.equals(x.key))) break; //@655
                        last = x;
                        n++;
                    }
                    if (x == null) {
                        Node<K, V> y = make(h, key, value, null);
                        last.next = y;
                        placed(null, y);
                        if (n >= 8) crowd(i);
                    }
                }
            }
            if (x != null) {
                V old = x.value;
                if (replace || old == null) x.value = value;
                used(x);
                return old;
            }
        }
        modCount++;
        if (++size > limit) resize();
        if (grow) grown();
        return null;
    }
    // `compute` and what is like it make room before they look, and add at the front.
    private void room() {
        if (table == null || size > limit) resize();
    }
    private void add(int h, K key, V value) {
        Node<K, V>[] t = table;
        int i = h & t.length - 1, n = 1;
        Node<K, V> x = t[i];
        if (x instanceof TreeNode) {
            ((TreeNode<K, V>) x).putTreeVal(this, t, i, h, key, value);
        } else {
            Node<K, V> y = make(h, key, value, x);
            t[i] = y;
            placed(null, y);
            for (; x != null; x = x.next) n++;
            if (n >= 8) crowd(i);
        }
        modCount++;
        size++;
        grown();
    }
    // An iterator does not change the order of what is left.
    private void unlink(Node<K, V> x, boolean iterator) {
        Node<K, V>[] t = table;
        int i = x.hash & t.length - 1;
        if (x instanceof TreeNode) {
            ((TreeNode<K, V>) x).removeTreeNode(this, t, i, iterator);
        } else {
            Node<K, V> y = t[i];
            if (y == x) {
                t[i] = x.next;
            } else {
                while (y.next != x) y = y.next;
                y.next = x.next;
            }
        }
        gone(x);
        modCount++;
        size--;
    }
    // Removes the key if it has this value, or whatever it has.
    final Node<K, V> removeNode(int h, Object key, Object value, boolean any, boolean iterator) {
        Node<K, V> x = table == null ? null : table[h & table.length - 1];
        if (x != null && (x.hash != h || x.key != key && (key == null || !key.equals(x.key)))) //@827
            x = x instanceof TreeNode ? ((TreeNode<K, V>) x).getTreeNode(h, key) //@831
                : look(x.next, h, key); //@836
        if (x == null || !any && x.value != value && (value == null || !value.equals(x.value))) return null; //@845
        unlink(x, iterator);
        return x;
    }

    // The first node from bucket `i` on.
    static <K, V> Node<K, V> from(Node<K, V>[] t, int i) {
        Node<K, V> x = null;
        while (x == null && i < t.length) x = t[i++];
        return x;
    }
    final Node<K, V> first() {
        return size == 0 ? null : from(table, 0);
    }
    // The node after `x` in `t`, which is no longer the map's table if that has grown.
    static <K, V> Node<K, V> after(Node<K, V>[] t, Node<K, V> x) {
        return x.next != null ? x.next : from(t, (x.hash & t.length - 1) + 1);
    }

    public int size() {
        return size;
    }
    public boolean isEmpty() {
        return size == 0;
    }
    public V get(Object key) {
        Node<K, V> x = getNode(key); //@565
        return x == null ? null : x.value;
    }
    public V getOrDefault(Object key, V defaultValue) {
        Node<K, V> x = getNode(key); //@1148
        return x == null ? defaultValue : x.value;
    }
    public boolean containsKey(Object key) {
        return getNode(key) != null; //@603
    }
    public boolean containsValue(Object value) {
        for (Node<K, V> x = first(); x != null; x = after(table, x))
            if (x.value == value || value != null && value.equals(x.value)) return true; //@889
        return false;
    }
    public V put(K key, V value) {
        return putVal(hash(key), key, value, true, true); //@619
    }
    public V putIfAbsent(K key, V value) {
        return putVal(hash(key), key, value, false, true); //@1153
    }
    public void putAll(Map<? extends K, ? extends V> m) {
        putMapEntries(m, true); //@792
    }
    final void putMapEntries(Map<? extends K, ? extends V> m, boolean grow) {
        if (m == null) Fail.nothing("Cannot invoke \"java.util.Map.size()\" because \"m\" is null"); //@504
        int n = m.size(); //@504
        if (n == 0) return;
        if (table == null) {
            int b = buckets((int) Math.ceil(n / (double) load));
            if (b > limit) limit = b;
        } else {
            while (n > limit && table.length < MOST) resize();
        }
        for (Map.Entry<? extends K, ? extends V> e : m.entrySet()) { //@520
            K key = e.getKey(); //@521
            V value = e.getValue(); //@522
            putVal(hash(key), key, value, true, grow); //@523
        }
    }
    public V remove(Object key) {
        Node<K, V> x = removeNode(hash(key), key, null, true, false); //@806
        return x == null ? null : x.value;
    }
    public boolean remove(Object key, Object value) {
        return removeNode(hash(key), key, value, false, false) != null; //@1158
    }
    public void clear() {
        modCount++;
        if (size == 0) return;
        size = 0;
        Node<K, V>[] t = table;
        for (int i = 0; i < t.length; i++) t[i] = null;
    }
    public boolean replace(K key, V oldValue, V newValue) {
        Node<K, V> x = getNode(key); //@1164
        if (x == null || x.value != oldValue && (x.value == null || !x.value.equals(oldValue))) return false; //@1165
        x.value = newValue;
        used(x);
        return true;
    }
    public V replace(K key, V value) {
        Node<K, V> x = getNode(key); //@1176
        if (x == null) return null;
        V old = x.setValue(value);
        used(x);
        return old;
    }
    public V computeIfAbsent(K key, Function<? super K, ? extends V> mappingFunction) {
        if (mappingFunction == null) Fail.nothing(null); //@1199
        int h = hash(key); //@1200
        room();
        Node<K, V> x = look(table[h & table.length - 1], h, key); //@1215
        if (x != null && x.value != null) {
            used(x);
            return x.value;
        }
        int count = modCount;
        V v = mappingFunction.apply(key); //@1229
        if (count != modCount) Fail.changed(); //@1230
        if (v == null) return null;
        if (x == null) add(h, key, v);
        else {
            x.value = v;
            used(x);
        }
        return v;
    }
    public V computeIfPresent(K key, BiFunction<? super K, ? super V, ? extends V> remappingFunction) {
        if (remappingFunction == null) Fail.nothing(null); //@1265
        Node<K, V> x = getNode(key); //@1267
        if (x == null || x.value == null) return null;
        int count = modCount;
        V v = remappingFunction.apply(key, x.value); //@1270
        if (count != modCount) Fail.changed(); //@1271
        put(x, v == null ? hash(key) : 0, key, v);
        return v;
    }
    public V compute(K key, BiFunction<? super K, ? super V, ? extends V> remappingFunction) {
        if (remappingFunction == null) Fail.nothing(null); //@1299
        int h = hash(key); //@1300
        room();
        Node<K, V> x = look(table[h & table.length - 1], h, key); //@1315
        int count = modCount;
        V v = remappingFunction.apply(key, x == null ? null : x.value); //@1325
        if (count != modCount) Fail.changed(); //@1326
        put(x, h, key, v);
        return v;
    }
    public V merge(K key, V value, BiFunction<? super V, ? super V, ? extends V> remappingFunction) {
        if (value == null || remappingFunction == null) Fail.nothing(null); //@1364
        int h = hash(key); //@1365
        room();
        Node<K, V> x = look(table[h & table.length - 1], h, key); //@1380
        V v = value;
        if (x != null && x.value != null) {
            int count = modCount;
            v = remappingFunction.apply(x.value, value); //@1392
            if (count != modCount) Fail.changed(); //@1394
        }
        put(x, h, key, v);
        return v;
    }
    // The key is at `x`, or nowhere. Without a value it goes.
    private void put(Node<K, V> x, int h, K key, V v) {
        if (v == null) {
            // The JDK asks the keys again.
            if (x != null) removeNode(h, key, null, true, false);
        } else if (x == null) {
            add(h, key, v);
        } else {
            x.value = v;
            used(x);
        }
    }
    public void forEach(BiConsumer<? super K, ? super V> action) {
        if (action == null) Fail.nothing(null); //@1425
        int count = modCount;
        Node<K, V>[] t = table;
        for (Node<K, V> x = first(); x != null; x = after(t, x))
            action.accept(x.key, x.value); //@1430
        if (modCount != count) Fail.changed(); //@1433
    }
    public void replaceAll(BiFunction<? super K, ? super V, ? extends V> function) {
        if (function == null) Fail.nothing(null); //@1441
        int count = modCount;
        Node<K, V>[] t = table;
        for (Node<K, V> x = first(); x != null; x = after(t, x))
            x.value = function.apply(x.key, x.value); //@1446
        if (modCount != count) Fail.changed(); //@1450
    }
    public Set<K> keySet() {
        if (keys == null) keys = new KeySet<K>(this);
        return keys;
    }
    public Collection<V> values() {
        if (values == null) values = new Values<V>(this);
        return values;
    }
    public Set<Map.Entry<K, V>> entrySet() {
        if (entries == null) entries = new EntrySet<K, V>(this);
        return entries;
    }
    public Object clone() {
        HashMap<K, V> m;
        if (this instanceof LinkedHashMap) {
            if (Mem.number(this) != Mem.number(new LinkedHashMap<Object, Object>())) {
                Fail.later("clone() of a class below LinkedHashMap");
                return null;
            }
            m = (HashMap<K, V>) new LinkedHashMap<K, V>(1, load, ((LinkedHashMap<Object, Object>) this).byAccess);
        } else if (Mem.number(this) == Mem.number(new HashMap<Object, Object>())) m = new HashMap<K, V>(1, load);
        else {
            Fail.later("clone() of a class below HashMap");
            return null;
        }
        m.limit = 0;
        m.putMapEntries(this, false);
        return m;
    }

    final Object[] prepareArray(Object[] a) {
        return a.length < size ? (Object[]) Mem.array(Mem.number(a), size) : a; //@933
    }
    Object[] keysToArray(Object[] a) {
        return fill(a, true); //@959
    }
    Object[] valuesToArray(Object[] a) {
        return fill(a, false); //@982
    }
    private Object[] fill(Object[] a, boolean keys) {
        int i = 0;
        for (Node<K, V> x = first(); x != null; x = after(table, x)) a[i++] = keys ? x.key : x.value;
        if (i < a.length) a[i] = null;
        return a;
    }

    static class HashIterator {
        private final HashMap<Object, Object> map;
        private Node<Object, Object> next, last;
        private int count, at;

        HashIterator(HashMap<?, ?> m) {
            map = (HashMap<Object, Object>) m;
            count = m.modCount;
            if (m.size > 0) advance();
        }
        private void advance() {
            Node<Object, Object>[] t = map.table;
            while (next == null && at < t.length) next = t[at++];
        }
        public final boolean hasNext() {
            return next != null;
        }
        final Node<Object, Object> nextNode() {
            if (map.modCount != count) Fail.changed(); //@1606
            if (next == null) Fail.element(); //@1608
            last = next;
            next = last.next;
            advance();
            return last;
        }
        public final void remove() {
            if (last == null) Fail.state(); //@1618
            if (map.modCount != count) Fail.changed(); //@1620
            map.removeNode(last.hash, last.key, null, true, true); //@1622
            last = null;
            count = map.modCount;
        }
    }
    static final class KeyIterator<K> extends HashIterator implements Iterator<K> {
        KeyIterator(HashMap<?, ?> m) {
            super(m);
        }
        public K next() {
            return (K) nextNode().key; //@1629
        }
    }
    static final class ValueIterator<V> extends HashIterator implements Iterator<V> {
        ValueIterator(HashMap<?, ?> m) {
            super(m);
        }
        public V next() {
            return (V) nextNode().value; //@1634
        }
    }
    static final class EntryIterator<K, V> extends HashIterator implements Iterator<Map.Entry<K, V>> { //@1637
        EntryIterator(HashMap<?, ?> m) {
            super(m);
        }
        public Map.Entry<K, V> next() {
            return (Map.Entry<K, V>) nextNode(); //@1639
        }
    }

    static class Elements extends Source {
        final HashMap<Object, Object> map;
        // 0 for keys, 1 for values, 2 for entries.
        final int kind;
        Node<Object, Object> next;
        // The next row of the table, and their number at the start.
        int at, rows;
        int n, expected;

        Elements(HashMap<?, ?> map, int kind) {
            this.map = (HashMap<Object, Object>) map;
            this.kind = kind;
            flags = kind == 1 ? Pipe.SIZED : Pipe.SIZED | Pipe.DISTINCT;
        }
        void snapshot() {
            expected = map.modCount;
            n = map.size;
            rows = map.table == null ? 0 : map.table.length;
        }
        long size() {
            return map.size == n ? n : -1;
        }
        private boolean more(Node<Object, Object>[] t) {
            while (next == null && at < rows) next = t[at++];
            return next != null;
        }
        private void send(Sink s) {
            Node<Object, Object> x = next;
            s.accept(kind == 0 ? x.key : kind == 1 ? x.value : x);
            next = x.next;
        }
        boolean one(Sink s) {
            if (!more(map.table)) return false;
            send(s);
            if (map.modCount != expected) Fail.changed();
            return true;
        }
        void all(Sink s) {
            if (next == null && at >= rows) return;
            // Growing the map empties this table.
            Node<Object, Object>[] t = map.table;
            while (more(t)) send(s);
            if (map.modCount != expected) Fail.changed();
        }
    }
    static final class KeySet<K> extends AbstractSet<K> {
        private final HashMap<K, Object> map;

        KeySet(HashMap<K, ?> m) {
            map = (HashMap<K, Object>) m;
        }
        Source source() {
            return new Elements(map, 0);
        }
        public int size() {
            return map.size;
        }
        public void clear() {
            map.clear();
        }
        public Iterator<K> iterator() {
            return new KeyIterator<K>(map);
        }
        public boolean contains(Object o) {
            return map.containsKey(o); //@993
        }
        public boolean remove(Object key) {
            return map.removeNode(hash(key), key, null, true, false) != null; //@995
        }
        public Object[] toArray() {
            return map.keysToArray(new Object[map.size]);
        }
        public <T> T[] toArray(T[] a) {
            return (T[]) map.keysToArray(map.prepareArray(a)); //@1006
        }
        public void forEach(Consumer<? super K> action) {
            if (action == null) Fail.nothing(null); //@1012
            int count = map.modCount;
            Node<K, Object>[] t = map.table;
            for (Node<K, Object> x = map.first(); x != null; x = after(t, x))
                action.accept(x.key); //@1017
            if (map.modCount != count) Fail.changed(); //@1020
        }
    }
    static final class Values<V> extends AbstractCollection<V> {
        private final HashMap<Object, V> map;

        Values(HashMap<?, V> m) {
            map = (HashMap<Object, V>) m;
        }
        Source source() {
            return new Elements(map, 1);
        }
        public int size() {
            return map.size;
        }
        public void clear() {
            map.clear();
        }
        public Iterator<V> iterator() {
            return new ValueIterator<V>(map);
        }
        public boolean contains(Object o) {
            return map.containsValue(o); //@1053
        }
        public Object[] toArray() {
            return map.valuesToArray(new Object[map.size]);
        }
        public <T> T[] toArray(T[] a) {
            return (T[]) map.valuesToArray(map.prepareArray(a)); //@1063
        }
        public void forEach(Consumer<? super V> action) {
            if (action == null) Fail.nothing(null); //@1069
            int count = map.modCount;
            Node<Object, V>[] t = map.table;
            for (Node<Object, V> x = map.first(); x != null; x = after(t, x))
                action.accept(x.value); //@1074
            if (map.modCount != count) Fail.changed(); //@1077
        }
    }
    static final class EntrySet<K, V> extends AbstractSet<Map.Entry<K, V>> {
        private final HashMap<K, V> map;

        EntrySet(HashMap<K, V> m) {
            map = m;
        }
        Source source() {
            return new Elements(map, 2);
        }
        public int size() {
            return map.size;
        }
        public void clear() {
            map.clear();
        }
        public Iterator<Map.Entry<K, V>> iterator() {
            return new EntryIterator<K, V>(map);
        }
        public boolean contains(Object o) {
            if (!(o instanceof Map.Entry)) return false;
            Map.Entry<?, ?> e = (Map.Entry<?, ?>) o;
            Object key = e.getKey(); //@1112
            Node<K, V> x = map.getNode(key); //@1113
            return x != null && x.equals(e); //@1114
        }
        public boolean remove(Object o) {
            if (!(o instanceof Map.Entry)) return false;
            Map.Entry<?, ?> e = (Map.Entry<?, ?>) o;
            Object key = e.getKey(); //@1118
            Object value = e.getValue(); //@1119
            return map.removeNode(hash(key), key, value, false, false) != null; //@1120
        }
        public void forEach(Consumer<? super Map.Entry<K, V>> action) {
            if (action == null) Fail.nothing(null); //@1130
            int count = map.modCount;
            Node<K, V>[] t = map.table;
            for (Node<K, V> x = map.first(); x != null; x = after(t, x))
                action.accept(x); //@1135
            if (map.modCount != count) Fail.changed(); //@1138
        }
    }

    static class Node<K, V> implements Map.Entry<K, V> {
        final int hash;
        final K key;
        V value;
        Node<K, V> next;

        Node(int h, K k, V v, Node<K, V> n) {
            hash = h;
            key = k;
            value = v;
            next = n;
        }
        public final K getKey() {
            return key;
        }
        public final V getValue() {
            return value;
        }
        public final V setValue(V newValue) {
            V old = value;
            value = newValue;
            return old;
        }
        public final boolean equals(Object o) {
            if (o == this) return true;
            if (!(o instanceof Map.Entry)) return false;
            Map.Entry<?, ?> e = (Map.Entry<?, ?>) o;
            return Objects.equals(key, e.getKey()) && Objects.equals(value, e.getValue()); //@313
        }
        public final int hashCode() {
            return Objects.hashCode(key) ^ Objects.hashCode(value); //@299
        }
        public final String toString() {
            return text(key, value); //@296
        }
    }

    static class Linked<K, V> extends Node<K, V> {
        Linked<K, V> before, after;

        Linked(int h, K k, V v, Node<K, V> n) {
            super(h, k, v, n);
        }
    }

    // In a tree smaller hashes are to the left, and of equal ones the smaller keys.
    static final class TreeNode<K, V> extends Linked<K, V> {
        TreeNode<K, V> up, left, right, prev;
        boolean red;

        TreeNode(int h, K k, V v) {
            super(h, k, v, null);
        }
        static boolean red(TreeNode<?, ?> x) {
            return x != null && x.red;
        }
        private TreeNode<K, V> root() {
            TreeNode<K, V> x = this;
            while (x.up != null) x = x.up;
            return x;
        }
        // Below 0 if a key belongs to the left of this node, and 0 if nothing says where.
        private int side(int h, Object k) {
            if (h != hash) return h < hash ? -1 : 1;
            return compareComparables(k, key);
        }
        private static int compareComparables(Object k, Object x) {
            return k instanceof Comparable && x != null && Mem.number(k) == Mem.number(x) ? ((Comparable<Object>) k).compareTo(x) : 0; //@371
        }
        TreeNode<K, V> getTreeNode(int h, Object k) {
            return root().find(h, k); //@2049
        }
        private TreeNode<K, V> find(int h, Object k) {
            TreeNode<K, V> x = this;
            while (x != null) {
                if (x.hash == h && (x.key == k || k != null && k.equals(x.key))) return x; //@2027
                // The key is only asked if there are two ways.
                int side = h != x.hash ? h < x.hash ? -1 : 1 : x.left == null ? 1 : x.right == null ? -1 : x.side(h, k); //@2035
                if (side == 0) {
                    TreeNode<K, V> y = x.right.find(h, k); //@2037
                    if (y != null) return y;
                }
                x = side > 0 ? x.right : x.left;
            }
            return null;
        }
        // Finds the key, or adds it and returns null.
        TreeNode<K, V> putTreeVal(HashMap<K, V> owner, Node<K, V>[] t, int i, int h, K k, V v) {
            TreeNode<K, V> x = root(), y = x;
            int side = 0;
            boolean searched = false;
            while (x != null) {
                y = x;
                if (x.hash == h && (x.key == k || k != null && k.equals(x.key))) return x; //@2145
                side = x.side(h, k); //@2149
                if (side == 0) {
                    if (!searched) {
                        searched = true;
                        TreeNode<K, V> found = x.left == null ? null : x.left.find(h, k); //@2154
                        if (found == null && x.right != null) found = x.right.find(h, k); //@2156
                        if (found != null) return found;
                    }
                    side = tieBreakOrder(k, x.key);
                }
                x = side > 0 ? x.right : x.left;
            }
            x = new TreeNode<K, V>(h, k, v);
            x.up = y;
            if (side > 0) y.right = x;
            else y.left = x;
            TreeNode<K, V> after = (TreeNode<K, V>) y.next;
            y.next = x;
            x.prev = y;
            x.next = after;
            if (after != null) after.prev = x;
            x.added().front(t, i);
            owner.placed(null, x);
            return null;
        }
        // Hangs this node below the last one on its way down from `x`.
        void hang(TreeNode<K, V> x) {
            while (true) {
                int side = x.side(hash, key); //@2095
                if (side == 0) side = tieBreakOrder(key, x.key);
                TreeNode<K, V> y = side > 0 ? x.right : x.left;
                if (y == null) {
                    up = x;
                    if (side > 0) x.right = this;
                    else x.left = this;
                    return;
                }
                x = y;
            }
        }
        private static int tieBreakOrder(Object a, Object b) {
            int c = a == null || b == null ? 0 : a.getClass().getName().compareTo(b.getClass().getName());
            return c != 0 ? c : System.identityHashCode(a) <= System.identityHashCode(b) ? -1 : 1;
        }
        // Puts `y` where this node is.
        private void replace(TreeNode<K, V> y) {
            if (up != null) {
                if (up.left == this) up.left = y;
                else up.right = y;
            }
            if (y != null) y.up = up;
        }
        // Moves this node down to one side, and its child from the other side up.
        private void rotate(boolean toLeft) {
            TreeNode<K, V> y = toLeft ? right : left, inner = toLeft ? y.left : y.right;
            replace(y);
            if (toLeft) {
                right = inner;
                y.left = this;
            } else {
                left = inner;
                y.right = this;
            }
            if (inner != null) inner.up = this;
            up = y;
        }
        // This node is new. Repairs the colours and returns the root.
        TreeNode<K, V> added() {
            TreeNode<K, V> x = this;
            red = true;
            while (red(x.up)) {
                TreeNode<K, V> top = x.up.up;
                boolean isLeft = top.left == x.up;
                TreeNode<K, V> uncle = isLeft ? top.right : top.left;
                if (red(uncle)) {
                    x.up.red = uncle.red = false;
                    top.red = true;
                    x = top;
                } else {
                    if (x == (isLeft ? x.up.right : x.up.left)) {
                        x = x.up;
                        x.rotate(isLeft);
                    }
                    x.up.red = false;
                    top.red = true;
                    top.rotate(!isLeft);
                }
            }
            x = root();
            x.red = false;
            return x;
        }
        // This is the root: it becomes the first of the list.
        void front(Node<K, V>[] t, int i) {
            if (prev == null) return;
            TreeNode<K, V> first = (TreeNode<K, V>) t[i], after = (TreeNode<K, V>) next;
            prev.next = after;
            if (after != null) after.prev = prev;
            prev = null;
            next = first;
            first.prev = this;
            t[i] = this;
        }
        void removeTreeNode(HashMap<K, V> owner, Node<K, V>[] t, int i, boolean iterator) {
            TreeNode<K, V> after = (TreeNode<K, V>) next, root = root();
            if (prev == null) t[i] = after;
            else prev.next = after;
            if (after != null) after.prev = prev;
            if (t[i] == null) return;
            // Its shape says whether the tree is small.
            if (!iterator && (root.left == null || root.right == null || root.left.left == null)) {
                t[i] = owner.plain(t[i]);
                return;
            }
            // `x` takes the place that becomes free. It can be null, so `above` is its parent.
            TreeNode<K, V> x, above = up;
            boolean black = !red;
            if (left == null || right == null) {
                x = left == null ? right : left;
                replace(x);
            } else {
                // The next larger key takes the place of this one.
                TreeNode<K, V> y = right;
                while (y.left != null) y = y.left;
                black = !y.red;
                x = y.right;
                above = y;
                if (y.up != this) {
                    above = y.up;
                    y.replace(x);
                    y.right = right;
                    right.up = y;
                }
                replace(y);
                y.left = left;
                left.up = y;
                y.red = red;
            }
            if (black) missing(x, above);
            if (iterator) return;
            root = ((TreeNode<K, V>) t[i]).root();
            root.front(t, i);
        }
        // The ways through `x` have one black node too few.
        private static <K, V> void missing(TreeNode<K, V> x, TreeNode<K, V> above) {
            while (above != null && !red(x)) {
                boolean isLeft = above.left == x;
                TreeNode<K, V> other = isLeft ? above.right : above.left;
                if (other.red) {
                    other.red = false;
                    above.red = true;
                    above.rotate(isLeft);
                    other = isLeft ? above.right : above.left;
                }
                TreeNode<K, V> near = isLeft ? other.left : other.right, far = isLeft ? other.right : other.left;
                if (!red(near) && !red(far)) {
                    other.red = true;
                    x = above;
                    above = x.up;
                    continue;
                }
                if (!red(far)) {
                    near.red = false;
                    other.red = true;
                    other.rotate(!isLeft);
                    far = other;
                    other = near;
                }
                other.red = above.red;
                above.red = far.red = false;
                above.rotate(isLeft);
                return;
            }
            if (x != null) x.red = false;
        }
    }
}
