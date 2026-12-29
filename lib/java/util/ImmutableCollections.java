package java.util;

class ImmutableCollections {
    // Stands for "no second element" in a List12.
    static final Object EMPTY = new Object();
    static final List<?> EMPTY_LIST = new ListN<Object>(new Object[0]);

    static void uoe() {
        Fail.unsupported(null); //@159
    }
    static <E> List<E> listFromTrustedArray(Object... a) {
        for (int i = 0; i < a.length; i++) Objects.requireNonNull(a[i]); //@232
        return new ListN<E>((E[]) a);
    }
    // For Stream.toList: the elements can be null.
    static List<Object> listOfAny(Object[] a) {
        ListN<Object> l = new ListN<Object>(a);
        l.nulls = true;
        return l;
    }
    static <E> List<E> listFromArray(E[] a) {
        E[] b = (E[]) new Object[a.length];
        for (int i = 0; i < a.length; i++) b[i] = Objects.requireNonNull(a[i]); //@209
        return new ListN<E>(b);
    }
    static <E> List<E> listCopy(Collection<? extends E> coll) {
        if (coll instanceof List12 || coll instanceof ListN && !((ListN<?>) coll).nulls) return (List<E>) coll;
        if (coll.isEmpty()) return List.of(); //@188
        return (List<E>) List.of(coll.toArray()); //@191
    }

    abstract static class AbstractImmutableCollection<E> extends AbstractCollection<E> {
        public boolean add(E e) {
            uoe(); //@164
            return false;
        }
        public boolean addAll(Collection<? extends E> c) {
            uoe(); //@165
            return false;
        }
        public void clear() {
            uoe(); //@166
        }
        public boolean remove(Object o) {
            uoe(); //@167
            return false;
        }
        public boolean removeAll(Collection<?> c) {
            uoe(); //@168
            return false;
        }
        public boolean removeIf(Predicate<? super E> filter) {
            uoe(); //@169
            return false;
        }
        public boolean retainAll(Collection<?> c) {
            uoe(); //@170
            return false;
        }
    }

    abstract static class AbstractImmutableList<E> extends AbstractImmutableCollection<E> implements List<E>, RandomAccess {
        public void add(int i, E e) {
            uoe(); //@275
        }
        public boolean addAll(int i, Collection<? extends E> c) {
            uoe(); //@276
            return false;
        }
        public E remove(int i) {
            uoe(); //@277
            return null;
        }
        public E removeFirst() {
            uoe(); //@278
            return null;
        }
        public E removeLast() {
            uoe(); //@279
            return null;
        }
        public void replaceAll(UnaryOperator<E> operator) {
            uoe(); //@280
        }
        public E set(int i, E e) {
            uoe(); //@281
            return null;
        }
        public void sort(Comparator<? super E> c) {
            uoe(); //@282
        }
        public List<E> subList(int a, int b) {
            subListRangeCheck(a, b, size()); //@287
            return new SubList<E>(this, 0, a, b);
        }
        public List<E> reversed() {
            return ReverseOrderListView.of(this, false);
        }
        static void subListRangeCheck(int a, int b, int n) {
            if (a < 0) Fail.bounds("fromIndex = " + a); //@293
            if (b > n) Fail.bounds("toIndex = " + b); //@295
            if (a > b) Fail.argument("fromIndex(" + a + ") > toIndex(" + b + ")"); //@297
        }
        public Iterator<E> iterator() {
            return new ListItr<E>(this, size(), 0);
        }
        public ListIterator<E> listIterator() {
            return listIterator(0);
        }
        public ListIterator<E> listIterator(int i) {
            int n = size();
            if (i < 0 || i > n) outOfBounds(i); //@315
            return new ListItr<E>(this, n, i);
        }
        public boolean equals(Object o) {
            if (o == this) return true;
            if (!(o instanceof List)) return false;
            Iterator<?> it = ((List<?>) o).iterator(); //@330
            for (int i = 0, n = size(); i < n; i++)
                if (!it.hasNext() || !Objects.equals(get(i), it.next())) return false; //@332
            return !it.hasNext(); //@336
        }
        public int hashCode() {
            int h = 1;
            for (int i = 0, n = size(); i < n; i++) h = 31 * h + Objects.hashCode(get(i)); //@343
            return h;
        }
        public boolean contains(Object o) {
            return indexOf(o) >= 0; //@350
        }
        void outOfBounds(int i) {
            Fail.bounds("Index: " + i + " Size: " + size()); //@359
        }
    }

    static class ListItr<E> implements ListIterator<E> {
        private final List<E> list;
        private final int size;
        private int cursor;

        ListItr(List<E> l, int n, int i) {
            list = l;
            size = n;
            cursor = i;
        }
        public boolean hasNext() {
            return cursor != size;
        }
        public E next() {
            if (cursor >= size) Fail.element(); //@401
            return list.get(cursor++);
        }
        public void remove() {
            uoe(); //@406
        }
        public boolean hasPrevious() {
            return cursor != 0;
        }
        public E previous() {
            if (cursor <= 0) Fail.element(); //@426
            return list.get(--cursor);
        }
        public int nextIndex() {
            return cursor;
        }
        public int previousIndex() {
            return cursor - 1;
        }
        public void set(E e) {
            uoe(); //@445
        }
        public void add(E e) {
            uoe(); //@449
        }
    }

    static final class SubList<E> extends AbstractImmutableList<E> {
        private final AbstractImmutableList<E> root;
        private final int offset, size;

        SubList(AbstractImmutableList<E> r, int o, int a, int b) {
            root = r;
            offset = o + a;
            size = b - a;
        }
        public E get(int i) {
            Objects.checkIndex(i, size); //@488
            return root.get(offset + i);
        }
        public int size() {
            return size;
        }
        public ListIterator<E> listIterator(int i) {
            rangeCheck(i); //@501
            return new ListItr<E>(this, size, i);
        }
        public List<E> subList(int a, int b) {
            subListRangeCheck(a, b, size); //@506
            return new SubList<E>(root, offset, a, b);
        }
        private void rangeCheck(int i) {
            if (i < 0 || i > size) outOfBounds(i); //@512
        }
        public int indexOf(Object o) {
            if (o == null && !(root instanceof ListN && ((ListN<?>) root).nulls)) Fail.nothing(null); //@523
            for (int i = 0; i < size; i++)
                if (Objects.equals(o, get(i))) return i; //@526
            return -1;
        }
        public int lastIndexOf(Object o) {
            if (o == null && !(root instanceof ListN && ((ListN<?>) root).nulls)) Fail.nothing(null); //@536
            for (int i = size - 1; i >= 0; i--)
                if (Objects.equals(o, get(i))) return i; //@539
            return -1;
        }
        public Object[] toArray() {
            return toArray(new Object[size]);
        }
        public <T> T[] toArray(T[] a) {
            if (a.length < size) //@558
                a = (T[]) Mem.array(Mem.number(a), size);
            for (int i = 0; i < size; i++)
                a[i] = (T) get(i); //@562
            if (a.length > size) a[size] = null;
            return a;
        }
    }

    static final class List12<E> extends AbstractImmutableList<E> {
        private final E e0;
        private final Object e1;

        List12(E a) {
            e0 = Objects.requireNonNull(a); //@583
            e1 = EMPTY;
        }
        List12(E a, E b) {
            e0 = Objects.requireNonNull(a); //@590
            e1 = Objects.requireNonNull(b); //@591
        }
        Source source() {
            return e1 == EMPTY ? new Source.Single(e0) : new Source.Places(this);
        }
        public int size() {
            return e1 != EMPTY ? 2 : 1;
        }
        public E get(int i) {
            if (i == 0) return e0;
            if (i == 1 && e1 != EMPTY) return (E) e1;
            outOfBounds(i); //@612
            return null;
        }
        public int indexOf(Object o) {
            Objects.requireNonNull(o); //@617
            if (o.equals(e0)) return 0; //@618
            if (e1 != EMPTY && o.equals(e1)) return 1; //@620
            return -1;
        }
        public int lastIndexOf(Object o) {
            Objects.requireNonNull(o); //@629
            if (e1 != EMPTY && o.equals(e1)) return 1; //@630
            if (o.equals(e0)) return 0; //@632
            return -1;
        }
        public Object[] toArray() {
            return toArray(new Object[size()]);
        }
        public <T> T[] toArray(T[] a) {
            int n = size();
            if (a.length < n) //@666
                a = (T[]) Mem.array(Mem.number(a), n);
            a[0] = (T) e0; //@668
            if (n == 2) a[1] = (T) e1; //@670
            if (a.length > n) a[n] = null;
            return a;
        }
        public void forEach(Consumer<? super E> action) {
            action.accept(e0); //@681
            if (e1 != EMPTY)
                action.accept((E) e1); //@683
        }
    }

    static final class ListN<E> extends AbstractImmutableList<E> {
        private final E[] elements;
        // Are null elements allowed?
        boolean nulls;

        ListN(E[] a) {
            elements = a;
        }
        public int size() {
            return elements.length;
        }
        public E get(int i) {
            return elements[i]; //@725
        }
        public Object[] toArray() {
            return Copy.part(elements, 0, elements.length, elements.length);
        }
        public <T> T[] toArray(T[] a) {
            int n = elements.length;
            if (a.length < n) //@747
                return (T[]) Arrays.copyOf(elements, n, a.getClass()); //@749
            System.arraycopy(elements, 0, a, 0, n); //@751
            if (a.length > n) a[n] = null;
            return a;
        }
        public int indexOf(Object o) {
            if (o == null && !nulls) Fail.nothing(null); //@761
            for (int i = 0; i < elements.length; i++)
                if (Objects.equals(o, elements[i])) return i; //@765
            return -1;
        }
        public int lastIndexOf(Object o) {
            if (o == null && !nulls) Fail.nothing(null); //@775
            for (int i = elements.length - 1; i >= 0; i--)
                if (Objects.equals(o, elements[i])) return i; //@779
            return -1;
        }
    }

    abstract static class AbstractImmutableSet<E> extends AbstractImmutableCollection<E> implements Set<E> {
        public boolean equals(Object o) {
            if (o == this) return true;
            if (!(o instanceof Set)) return false;
            Collection<?> c = (Collection<?>) o;
            if (c.size() != size()) return false; //@983
            for (Object e : c)
                if (e == null || !contains(e)) return false; //@987
            return true; //@987
        }
        public abstract int hashCode();
    }

    abstract static class AbstractImmutableMap<K, V> extends AbstractMap<K, V> {
        public void clear() {
            uoe(); //@1313
        }
        public V compute(K key, BiFunction<? super K, ? super V, ? extends V> rf) {
            uoe(); //@1314
            return null;
        }
        public V computeIfAbsent(K key, Function<? super K, ? extends V> mf) {
            uoe(); //@1315
            return null;
        }
        public V computeIfPresent(K key, BiFunction<? super K, ? super V, ? extends V> rf) {
            uoe(); //@1316
            return null;
        }
        public V merge(K key, V value, BiFunction<? super V, ? super V, ? extends V> rf) {
            uoe(); //@1317
            return null;
        }
        public V put(K key, V value) {
            uoe(); //@1318
            return null;
        }
        public void putAll(Map<? extends K, ? extends V> m) {
            uoe(); //@1319
        }
        public V putIfAbsent(K key, V value) {
            uoe(); //@1320
            return null;
        }
        public V remove(Object key) {
            uoe(); //@1321
            return null;
        }
        public boolean remove(Object key, Object value) {
            uoe(); //@1322
            return false;
        }
        public V replace(K key, V value) {
            uoe(); //@1323
            return null;
        }
        public boolean replace(K key, V oldValue, V newValue) {
            uoe(); //@1324
            return false;
        }
        public void replaceAll(BiFunction<? super K, ? super V, ? extends V> f) {
            uoe(); //@1325
        }
        public V getOrDefault(Object key, V defaultValue) {
            V v = get(key); //@1336
            return v != null ? v : defaultValue;
        }
    }

    static final class Map1<K, V> extends AbstractImmutableMap<K, V> implements java.io.Serializable {
        private final K k0;
        private final V v0;
        Map1(K k0, V v0) {
            this.k0 = Objects.requireNonNull(k0); //@1350
            this.v0 = Objects.requireNonNull(v0); //@1351
        }
        public boolean containsKey(Object o) {
            return o.equals(k0); //@1366
        }
        public boolean containsValue(Object o) {
            return o.equals(v0); //@1371
        }
        public V get(Object o) {
            return o.equals(k0) ? v0 : null; //@1361
        }
        public int size() {
            return 1;
        }
        public boolean isEmpty() {
            return false;
        }
        public int hashCode() {
            return k0.hashCode() ^ v0.hashCode(); //@1396
        }
        public Set<Map.Entry<K, V>> entrySet() {
            return new Set12<Map.Entry<K, V>>(new KeyValueHolder<K, V>(k0, v0));
        }
        public void forEach(BiConsumer<? super K, ? super V> action) {
            action.accept(k0, v0); //@1401
        }
    }

    static final class MapN<K, V> extends AbstractImmutableMap<K, V> implements java.io.Serializable {
        private final Object[] keys;
        private final Object[] vals;
        private final int size;
        MapN(Object[] input) {
            int n = input.length / 2;
            Object[] ks = new Object[input.length];
            Object[] vs = new Object[input.length];
            keys = ks;
            vals = vs;
            size = n;
            for (int i = 0; i < input.length; i += 2) {
                K k = (K) input[i];
                V v = (V) input[i + 1];
                Objects.requireNonNull(k); //@1435
                Objects.requireNonNull(v); //@1437
                int idx = probe(k); //@1438
                if (idx >= 0) {
                    Fail.argument("duplicate key: " + k); //@1440
                }
                ks[~idx] = k;
                vs[~idx] = v;
            }
        }
        int probe(Object pk) {
            if (keys.length == 0) return -1;
            int idx = Math.floorMod(pk.hashCode(), keys.length); //@1572
            while (keys[idx] != null) {
                if (pk.equals(keys[idx])) return idx; //@1578
                if (++idx == keys.length) idx = 0;
            }
            return ~idx;
        }
        public boolean containsKey(Object o) {
            Objects.requireNonNull(o); //@1451
            return probe(o) >= 0; //@1452
        }
        public boolean containsValue(Object o) {
            Objects.requireNonNull(o); //@1457
            for (int i = 0; i < vals.length; i++)
                if (vals[i] != null && o.equals(vals[i])) return true; //@1460
            return false;
        }
        public V get(Object o) {
            if (size == 0) Objects.requireNonNull(o); //@1483
            int i = probe(o); //@1486
            return i < 0 ? null : (V) vals[i];
        }
        public int size() {
            return size;
        }
        public boolean isEmpty() {
            return size == 0;
        }
        public int hashCode() {
            int h = 0;
            for (int i = 0; i < keys.length; i++)
                if (keys[i] != null) h += keys[i].hashCode() ^ vals[i].hashCode(); //@1473
            return h;
        }
        public Set<Map.Entry<K, V>> entrySet() {
            return new MapN$1<K, V>(this);
        }
    }

    static class MapN$1<K, V> extends AbstractSet<Map.Entry<K, V>> {
        private final MapN<K, V> map;
        MapN$1(MapN<K, V> map) {
            this.map = map;
        }
        public int size() {
            return map.size();
        }
        public Iterator<Map.Entry<K, V>> iterator() {
            return new MapN$MapNIterator<K, V>(map);
        }
    }

    static class MapN$MapNIterator<K, V> implements Iterator<Map.Entry<K, V>> { //@1504
        private final MapN<K, V> map;
        private int idx;
        MapN$MapNIterator(MapN<K, V> map) {
            this.map = map;
            idx = 0;
        }
        private void advance() {
            while (idx < map.keys.length && map.keys[idx] == null) idx++;
        }
        public boolean hasNext() {
            advance();
            return idx < map.keys.length;
        }
        public Map.Entry<K, V> next() {
            advance();
            if (idx >= map.keys.length) Fail.element(); //@1547
            int i = idx++;
            return new KeyValueHolder<K, V>((K) map.keys[i], (V) map.vals[i]);
        }
    }

    static final class Set12<E> extends AbstractImmutableSet<E> implements java.io.Serializable {
        private final E e0;
        private final E e1;
        Set12(E e0) {
            this.e0 = Objects.requireNonNull(e0); //@1009
            this.e1 = null;
        }
        Set12(E e0, E e1) {
            if (e0.equals(Objects.requireNonNull(e1))) //@1016
                Fail.argument("duplicate element: " + e0); //@1017
            this.e0 = e0;
            this.e1 = e1;
        }
        public int size() {
            return e1 == null ? 1 : 2;
        }
        public boolean isEmpty() {
            return false;
        }
        public boolean contains(Object o) {
            return o.equals(e0) || (e1 != null && e1.equals(o)); //@1036
        }
        public Iterator<E> iterator() {
            return new Set12$1<E>(this);
        }
        public int hashCode() {
            int h = e0.hashCode(); //@1041
            return e1 == null ? h : h + e1.hashCode(); //@1041
        }
        public Object[] toArray() {
            if (e1 == null) return new Object[] { e0 };
            return new Object[] { e0, e1 };
        }
        public <T> T[] toArray(T[] a) {
            int n = e1 == null ? 1 : 2;
            T[] r = a.length >= n ? a : Arrays.copyOf(a, n);
            r[0] = (T) e0; //@1102
            if (n == 2) r[1] = (T) e1; //@1104
            if (r.length > n) r[n] = null;
            return r;
        }
        public void forEach(Consumer<? super E> action) {
            action.accept(e0); //@1120
            if (e1 != null) action.accept(e1); //@1123
        }
    }

    static class Set12$1<E> implements Iterator<E> {
        private final Set12<E> set;
        private int idx;
        Set12$1(Set12<E> set) {
            this.set = set;
        }
        public boolean hasNext() {
            return idx < set.size();
        }
        public E next() {
            if (idx >= set.size()) Fail.element(); //@1064
            return idx++ == 0 ? set.e0 : set.e1;
        }
    }

    static final class SetN<E> extends AbstractImmutableSet<E> implements java.io.Serializable {
        private final Object[] table;
        SetN(Object[] input) {
            int size = input.length;
            Object[] table = new Object[size * 2];
            this.table = table;
            for (int i = 0; i < size; i++) {
                Object pe = input[i];
                int idx = probe(pe); //@1162
                if (idx >= 0) {
                    Fail.argument("duplicate element: " + pe); //@1164
                }
                table[~idx] = pe;
            }
        }
        int probe(Object pe) {
            int idx = Math.floorMod(pe.hashCode(), table.length); //@1253
            while (table[idx] != null) {
                if (pe.equals(table[idx])) return idx; //@1258
                if (++idx == table.length) idx = 0;
            }
            return ~idx;
        }
        public int size() {
            return table.length / 2;
        }
        public boolean isEmpty() {
            return table.length == 0;
        }
        public boolean contains(Object o) {
            Objects.requireNonNull(o); //@1183
            if (table.length == 0) return false;
            return probe(o) >= 0; //@1184
        }
        public Iterator<E> iterator() {
            return new SetN$SetNIterator<E>(this);
        }
        public int hashCode() {
            int h = 0;
            for (int i = 0; i < table.length; i++)
                if (table[i] != null) h += table[i].hashCode(); //@1242
            return h;
        }
        public Object[] toArray() {
            Object[] a = new Object[size()];
            int j = 0;
            for (int i = 0; i < table.length; i++)
                if (table[i] != null) a[j++] = table[i];
            return a;
        }
        public <T> T[] toArray(T[] a) {
            int n = size();
            T[] r = a.length >= n ? a : Arrays.copyOf(a, n);
            int j = 0;
            for (int i = 0; i < table.length; i++)
                if (table[i] != null) r[j++] = (T) table[i]; //@1300
            if (r.length > n) r[n] = null;
            return r;
        }
    }

    static final class SetN$SetNIterator<E> implements Iterator<E> {
        private final SetN<E> set;
        private int idx;
        SetN$SetNIterator(SetN<E> set) {
            this.set = set;
        }
        private void advance() {
            while (idx < set.table.length && set.table[idx] == null) idx++;
        }
        public boolean hasNext() {
            advance();
            return idx < set.table.length;
        }
        public E next() {
            advance();
            if (idx >= set.table.length) Fail.element(); //@1227
            return (E) set.table[idx++];
        }
    }
}
