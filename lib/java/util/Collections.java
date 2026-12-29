package java.util;

public final class Collections {
    private Collections() { }
    public static final List EMPTY_LIST = new EmptyList<Object>();
    public static final Set EMPTY_SET = new EmptySet<Object>();
    public static final Map EMPTY_MAP = new EmptyMap<Object, Object>();
    static final Object REVERSE = new ReverseComparator();
    private static Random sharedRandom;

    static Random shared() {
        if (sharedRandom == null) sharedRandom = new Random();
        return sharedRandom;
    }
    public static void shuffle(List<?> list) {
        shuffle(list, shared());
    }
    public static void shuffle(List<?> list, Random rnd) {
        shuffle(list, (RandomGenerator) rnd);
    }
    public static void shuffle(List<?> list, RandomGenerator rnd) {
        int size = list.size();
        if (size < 5 || list instanceof RandomAccess) {
            for (int i = size; i > 1; i--) swap(list, i - 1, rnd.nextInt(i));
        } else {
            Object[] a = list.toArray();
            for (int i = size; i > 1; i--) {
                int j = rnd.nextInt(i);
                Object x = a[i - 1];
                a[i - 1] = a[j];
                a[j] = x;
            }
            ListIterator<?> it = list.listIterator();
            for (int i = 0; i < a.length; i++) {
                it.next();
                ((ListIterator<Object>) it).set(a[i]);
            }
        }
    }

    static boolean eq(Object a, Object b) {
        return a == null ? b == null : a.equals(b); //@5833
    }
    // Is it fine to ask for elements by their index? With few elements it always is.
    private static boolean direct(List<?> l, int size, int few) {
        return size < few || l instanceof RandomAccess;
    }

    public static <T> boolean addAll(Collection<? super T> c, T... elements) {
        boolean changed = false;
        for (T e : elements) //@5982
            changed |= c.add(e); //@5983
        return changed;
    }
    public static <T> int binarySearch(List<? extends Comparable<? super T>> list, T key) {
        if (!(list instanceof RandomAccess)) list.size(); //@215
        return indexedBinarySearch(list, key); //@216
    }
    private static <T> int indexedBinarySearch(List<? extends Comparable<? super T>> list, T key) {
        int from = 0, to = list.size() - 1; //@224
        while (from <= to) {
            int m = (from + to) >>> 1;
            Comparable<? super T> midVal = list.get(m); //@228
            int c = midVal.compareTo(key); //@229
            if (c < 0) from = m + 1;
            else if (c > 0) to = m - 1;
            else return m;
        }
        return ~from;
    }
    public static <T> int binarySearch(List<? extends T> list, T key, Comparator<? super T> c) {
        if (c == null) return binarySearch((List<Comparable<Object>>) list, (Object) key); //@320
        if (!(list instanceof RandomAccess)) list.size(); //@322
        return indexedBinarySearch(list, key, c); //@323
    }
    private static <T> int indexedBinarySearch(List<? extends T> list, T key, Comparator<? super T> c) {
        int from = 0, to = list.size() - 1; //@330
        while (from <= to) {
            int m = (from + to) >>> 1;
            T x = list.get(m); //@334
            int r = c.compare(x, key); //@335
            if (r < 0) from = m + 1;
            else if (r > 0) to = m - 1;
            else return m;
        }
        return ~from;
    }
    public static <T> void copy(List<? super T> dest, List<? extends T> src) {
        int n = src.size(); //@583
        if (n > dest.size()) //@584
            Fail.bounds("Source does not fit in dest"); //@585
        if (n < 10 || src instanceof RandomAccess && dest instanceof RandomAccess) {
            for (int i = 0; i < n; i++) dest.set(i, src.get(i)); //@590
        } else {
            ListIterator<? super T> to = dest.listIterator();
            ListIterator<? extends T> from = src.listIterator();
            for (int i = 0; i < n; i++) {
                to.next();
                ((ListIterator<Object>) to).set(from.next());
            }
        }
    }
    public static boolean disjoint(Collection<?> c1, Collection<?> c2) {
        Collection<?> in = c2, all = c1;
        boolean turn = c1 instanceof Set;
        if (!turn && !(c2 instanceof Set)) {
            int n1 = c1.size(); //@5929
            int n2 = c2.size(); //@5930
            if (n1 == 0 || n2 == 0) return true;
            turn = n1 > n2;
        }
        if (turn) {
            in = c1;
            all = c2;
        }
        for (Object e : all) //@5942
            if (in.contains(e)) return false; //@5943
        return true;
    }
    public static <T> Iterator<T> emptyIterator() {
        return new EmptyIterator<T>();
    }
    public static final <T> List<T> emptyList() {
        return (List<T>) EMPTY_LIST;
    }
    public static <T> ListIterator<T> emptyListIterator() {
        return new EmptyListIterator<T>();
    }
    public static <T> void fill(List<? super T> list, T v) {
        int n = list.size(); //@550
        if (direct(list, n, 25)) {
            for (int i = 0; i < n; i++) list.set(i, v); //@554
        } else {
            ListIterator<? super T> it = list.listIterator();
            for (int i = 0; i < n; i++) {
                it.next();
                it.set(v);
            }
        }
    }
    public static int frequency(Collection<?> c, Object o) {
        int n = 0;
        if (o == null) {
            for (Object e : c) //@5852
                if (e == null) n++;
        } else {
            for (Object e : c) //@5856
                if (o.equals(e)) n++; //@5857
        }
        return n;
    }
    public static int indexOfSubList(List<?> source, List<?> target) {
        int n = source.size(); //@928
        int m = target.size(); //@929
        outer:
        for (int at = 0; at <= n - m; at++) {
            for (int i = 0; i < m; i++)
                if (!eq(target.get(i), source.get(at + i))) continue outer; //@937
            return at;
        }
        return -1;
    }
    public static int lastIndexOfSubList(List<?> source, List<?> target) {
        int n = source.size(); //@981
        int m = target.size(); //@982
        outer:
        for (int at = n - m; at >= 0; at--) {
            for (int i = 0; i < m; i++)
                if (!eq(target.get(i), source.get(at + i))) continue outer; //@990
            return at;
        }
        return -1;
    }
    public static <T extends Object & Comparable<? super T>> T max(Collection<? extends T> coll) {
        Iterator<? extends T> it = coll.iterator(); //@697
        T best = it.next(); //@698
        while (it.hasNext()) { //@700
            T next = it.next(); //@701
            if (next.compareTo(best) > 0) best = next; //@702
        }
        return best;
    }
    public static <T> T max(Collection<? extends T> coll, Comparator<? super T> comp) {
        if (comp == null) return (T) max((Collection<Integer>) coll); //@734
        Iterator<? extends T> it = coll.iterator(); //@736
        T best = it.next(); //@737
        while (it.hasNext()) { //@739
            T next = it.next(); //@740
            if (comp.compare(next, best) > 0) best = next; //@741
        }
        return best;
    }
    public static <T extends Object & Comparable<? super T>> T min(Collection<? extends T> coll) {
        Iterator<? extends T> it = coll.iterator(); //@624
        T best = it.next(); //@625
        while (it.hasNext()) { //@627
            T next = it.next(); //@628
            if (next.compareTo(best) < 0) best = next; //@629
        }
        return best;
    }
    public static <T> T min(Collection<? extends T> coll, Comparator<? super T> comp) {
        if (comp == null) return (T) min((Collection<Integer>) coll); //@661
        Iterator<? extends T> it = coll.iterator(); //@663
        T best = it.next(); //@664
        while (it.hasNext()) { //@666
            T next = it.next(); //@667
            if (comp.compare(next, best) < 0) best = next; //@668
        }
        return best;
    }
    public static <T> List<T> nCopies(int n, T o) {
        if (n < 0) Fail.argument("List length = " + n); //@5473
        return new CopiesList<T>(n, o);
    }
    public static <T> boolean replaceAll(List<T> list, T from, T to) {
        boolean changed = false;
        int n = list.size(); //@869
        if (from == null) {
            for (int i = 0; i < n; i++) {
                if (list.get(i) == null) { //@873
                    list.set(i, to); //@874
                    changed = true;
                }
            }
        } else {
            for (int i = 0; i < n; i++) {
                if (from.equals(list.get(i))) { //@880
                    list.set(i, to); //@881
                    changed = true;
                }
            }
        }
        return changed;
    }
    public static void reverse(List<?> list) {
        int n = list.size(); //@384
        if (direct(list, n, 18)) {
            for (int i = 0, j = n - 1; i < n >> 1; i++, j--) swap(list, i, j); //@387
        } else {
            ListIterator<Object> a = (ListIterator<Object>) list.listIterator(), b = (ListIterator<Object>) list.listIterator(n);
            for (int i = 0; i < n >> 1; i++) {
                Object x = a.next();
                a.set(b.previous());
                b.set(x);
            }
        }
    }
    public static <T> Comparator<T> reverseOrder() {
        return (Comparator<T>) REVERSE;
    }
    public static <T> Comparator<T> reverseOrder(Comparator<T> c) {
        if (c == null || c == Comparators.NATURAL) return (Comparator<T>) REVERSE;
        if (c == REVERSE) return (Comparator<T>) Comparators.NATURAL;
        return c instanceof ReverseComparator2 ? ((ReverseComparator2<T>) c).cmp : new ReverseComparator2<T>(c);
    }
    public static void rotate(List<?> list, int distance) {
        if (list instanceof RandomAccess || list.size() < 100) //@803
            rotate1(list, distance); //@804
        else
            rotate2(list, distance);
    }
    private static <T> void rotate1(List<T> list, int distance) {
        int n = list.size(); //@810
        if (n == 0) return;
        distance %= n;
        if (distance < 0) distance += n;
        if (distance == 0) return;
        for (int start = 0, moved = 0; moved != n; start++) {
            T x = list.get(start); //@821
            int i = start;
            do {
                i += distance;
                if (i >= n) i -= n;
                x = list.set(i, x); //@827
                moved++;
            } while (i != start);
        }
    }
    private static void rotate2(List<?> list, int distance) {
        int n = list.size(), mid = -distance % n;
        if (mid < 0) mid += n;
        if (mid == 0) return;
        reverse(list.subList(0, mid));
        reverse(list.subList(mid, n));
        reverse(list);
    }
    public static <T> List<T> singletonList(T o) {
        return new SingletonList<T>(o);
    }
    public static <T extends Comparable<? super T>> void sort(List<T> list) {
        list.sort(null); //@145
    }
    public static <T> void sort(List<T> list, Comparator<? super T> c) {
        list.sort(c); //@178
    }
    public static void swap(List<?> list, int i, int j) {
        List<Object> l = (List<Object>) list;
        l.set(i, l.set(j, l.get(i))); //@525
    }
    public static <T> Collection<T> unmodifiableCollection(Collection<? extends T> c) {
        c.getClass(); //@1044
        return new UnmodifiableCollection<T>(c);
    }
    public static <T> List<T> unmodifiableList(List<? extends T> list) {
        list.getClass(); //@1476
        if (list instanceof UnmodifiableList) return (List<T>) list;
        return list instanceof RandomAccess ? new UnmodifiableRandomAccessList<T>(list) : new UnmodifiableList<T>(list);
    }
    public static final <T> Set<T> emptySet() {
        return (Set<T>) EMPTY_SET;
    }
    public static final <K, V> Map<K, V> emptyMap() {
        return (Map<K, V>) EMPTY_MAP;
    }
    public static <T> Set<T> singleton(T o) {
        return new SingletonSet<T>(o);
    }
    public static <K, V> Map<K, V> singletonMap(K key, V value) {
        return new SingletonMap<K, V>(key, value);
    }
    public static <T> Set<T> unmodifiableSet(Set<? extends T> s) {
        s.getClass(); //@1239
        return s instanceof UnmodifiableSet ? (Set<T>) s : new UnmodifiableSet<T>(s);
    }
    public static <K, V> Map<K, V> unmodifiableMap(Map<? extends K, ? extends V> m) {
        m.getClass(); //@1634
        return m instanceof UnmodifiableMap ? (Map<K, V>) m : new UnmodifiableMap<K, V>(m);
    }
    public static <T> Collection<T> synchronizedCollection(Collection<T> c) {
        return new SynchronizedCollection<T>(c); //@2277
    }
    public static <T> List<T> synchronizedList(List<T> list) {
        return list instanceof RandomAccess ? new SynchronizedRandomAccessList<T>(list) : new SynchronizedList<T>(list); //@2688
    }
    public static <T> Set<T> synchronizedSet(Set<T> s) {
        return new SynchronizedSet<T>(s); //@2411
    }
    public static <K, V> Map<K, V> synchronizedMap(Map<K, V> m) {
        return new SynchronizedMap<K, V>(m); //@2948
    }
    public static <T> Queue<T> asLifoQueue(Deque<T> deque) {
        Objects.requireNonNull(deque); //@6195
        return new AsLIFOQueue<T>(deque);
    }
    public static <E> Set<E> newSetFromMap(Map<E, Boolean> map) {
        if (!map.isEmpty()) Fail.argument("Map is non-empty");
        return new SetFromMap<E>(map);
    }
    public static <E> SequencedSet<E> newSequencedSetFromMap(SequencedMap<E, Boolean> map) {
        if (!map.isEmpty()) Fail.argument("Map is non-empty"); //@6130
        return new SequencedSetFromMap<E>(map);
    }
    public static <T> SequencedCollection<T> unmodifiableSequencedCollection(SequencedCollection<? extends T> c) {
        c.getClass(); //@1166
        return c instanceof UnmodifiableSequencedCollection ? (SequencedCollection<T>) c : new UnmodifiableSequencedCollection<T>(c);
    }
    public static <T> SequencedSet<T> unmodifiableSequencedSet(SequencedSet<? extends T> s) {
        s.getClass(); //@1277
        return s instanceof UnmodifiableSequencedSet ? (SequencedSet<T>) s : new UnmodifiableSequencedSet<T>(s);
    }
    public static <K, V> SequencedMap<K, V> unmodifiableSequencedMap(SequencedMap<? extends K, ? extends V> m) {
        m.getClass(); //@1993
        return m instanceof UnmodifiableSequencedMap ? (SequencedMap<K, V>) m : new UnmodifiableSequencedMap<K, V>(m);
    }

    static class AsLIFOQueue<E> extends AbstractQueue<E> {
        private final Deque<E> queue;

        AsLIFOQueue(Deque<E> q) {
            queue = q;
        }
        public Iterator<E> iterator() {
            return queue.iterator();
        }
        public int size() {
            return queue.size();
        }
        public boolean isEmpty() {
            return queue.isEmpty();
        }
        public boolean contains(Object o) {
            return queue.contains(o);
        }
        public boolean remove(Object o) {
            return queue.remove(o);
        }
        public void clear() {
            queue.clear();
        }
        public boolean add(E e) {
            queue.addFirst(e);
            return true;
        }
        public boolean offer(E e) {
            return queue.offerFirst(e);
        }
        public E poll() {
            return queue.pollFirst();
        }
        public E peek() {
            return queue.peekFirst();
        }
        public E remove() {
            return queue.removeFirst();
        }
        public E element() {
            return queue.getFirst();
        }
        public Object[] toArray() {
            return queue.toArray();
        }
        public <T> T[] toArray(T[] a) {
            return queue.toArray(a);
        }
        public String toString() {
            return queue.toString();
        }
    }
    static class SetFromMap<E> extends AbstractSet<E> {
        private final Map<E, Boolean> m;
        private final Set<E> s;

        SetFromMap(Map<E, Boolean> map) {
            m = map;
            s = map.keySet();
        }
        public void clear() {
            m.clear();
        }
        public boolean contains(Object o) {
            return m.containsKey(o);
        }
        public boolean containsAll(Collection<?> c) {
            return s.containsAll(c);
        }
        public boolean isEmpty() {
            return m.isEmpty();
        }
        public Iterator<E> iterator() {
            return s.iterator();
        }
        public boolean remove(Object o) {
            return m.remove(o) != null;
        }
        public boolean removeAll(Collection<?> c) {
            return s.removeAll(c);
        }
        public boolean retainAll(Collection<?> c) {
            return s.retainAll(c);
        }
        public int size() {
            return m.size();
        }
        public boolean add(E e) {
            return m.put(e, Boolean.TRUE) == null;
        }
        public Object[] toArray() {
            return s.toArray();
        }
        public <T> T[] toArray(T[] a) {
            return s.toArray(a);
        }
        public String toString() {
            return s.toString();
        }
        public int hashCode() {
            return s.hashCode();
        }
        public boolean equals(Object o) {
            return o == this || s.equals(o);
        }
    }
    static class SequencedSetFromMap<E> extends SetFromMap<E> implements SequencedSet<E> {
        private final SequencedMap<E, Boolean> map;

        SequencedSetFromMap(SequencedMap<E, Boolean> m) {
            super(m);
            map = m;
        }
        private E key(Map.Entry<E, Boolean> e) {
            if (e == null) Fail.raise(new NoSuchElementException(), ""); //@6141
            return e.getKey();
        }
        public SequencedSet<E> reversed() {
            return new SequencedSetFromMap<E>(map.reversed());
        }
        public void addFirst(E e) {
            map.putFirst(e, Boolean.TRUE); //@6160
        }
        public void addLast(E e) {
            map.putLast(e, Boolean.TRUE); //@6161
        }
        public E getFirst() {
            return key(map.firstEntry()); //@6162
        }
        public E getLast() {
            return key(map.lastEntry()); //@6163
        }
        public E removeFirst() {
            return key(map.pollFirstEntry()); //@6164
        }
        public E removeLast() {
            return key(map.pollLastEntry()); //@6165
        }
    }
    public static <K, V> SortedMap<K, V> unmodifiableSortedMap(SortedMap<K, ? extends V> m) {
        m.getClass();
        return m instanceof UnmodifiableSortedMap ? (SortedMap<K, V>) m : new UnmodifiableSortedMap<K, V>(m);
    }
    public static <K, V> NavigableMap<K, V> unmodifiableNavigableMap(NavigableMap<K, ? extends V> m) {
        m.getClass();
        return m instanceof UnmodifiableNavigableMap ? (NavigableMap<K, V>) m : new UnmodifiableNavigableMap<K, V>(m);
    }
    public static <E> SortedSet<E> unmodifiableSortedSet(SortedSet<E> s) {
        s.getClass();
        return s instanceof UnmodifiableSortedSet ? (SortedSet<E>) s : new UnmodifiableSortedSet<E>(s);
    }
    public static <E> NavigableSet<E> unmodifiableNavigableSet(NavigableSet<E> s) {
        s.getClass();
        return s instanceof UnmodifiableNavigableSet ? (NavigableSet<E>) s : new UnmodifiableNavigableSet<E>(s);
    }
    private static final SortedMap EMPTY_SORTED_MAP = new UnmodifiableSortedMap<Object, Object>(new TreeMap<Object, Object>());
    private static final NavigableMap EMPTY_NAVIGABLE_MAP = new UnmodifiableNavigableMap<Object, Object>(new TreeMap<Object, Object>());
    private static final SortedSet EMPTY_SORTED_SET = new UnmodifiableSortedSet<Object>(new TreeSet<Object>());
    private static final NavigableSet EMPTY_NAVIGABLE_SET = new UnmodifiableNavigableSet<Object>(new TreeSet<Object>());
    public static final <K, V> SortedMap<K, V> emptySortedMap() {
        return (SortedMap<K, V>) EMPTY_SORTED_MAP;
    }
    public static final <K, V> NavigableMap<K, V> emptyNavigableMap() {
        return (NavigableMap<K, V>) EMPTY_NAVIGABLE_MAP;
    }
    public static <E> SortedSet<E> emptySortedSet() {
        return (SortedSet<E>) EMPTY_SORTED_SET;
    }
    public static <E> NavigableSet<E> emptyNavigableSet() {
        return (NavigableSet<E>) EMPTY_NAVIGABLE_SET;
    }

    private static class EmptyIterator<E> implements Iterator<E> {
        public boolean hasNext() {
            return false;
        }
        public E next() {
            Fail.element(); //@4640
            return null;
        }
        public void remove() {
            Fail.state(); //@4641
        }
        public void forEachRemaining(Consumer<? super E> action) {
            Objects.requireNonNull(action); //@4644
        }
    }
    private static class EmptyListIterator<E> extends EmptyIterator<E> implements ListIterator<E> {
        public boolean hasPrevious() {
            return false;
        }
        public E previous() {
            Fail.element(); //@4687
            return null;
        }
        public int nextIndex() {
            return 0;
        }
        public int previousIndex() {
            return -1;
        }
        public void set(E e) {
            Fail.state(); //@4690
        }
        public void add(E e) {
            Fail.unsupported(null); //@4691
        }
    }
    private static class EmptyList<E> extends AbstractList<E> implements RandomAccess, java.io.Serializable {
        public Iterator<E> iterator() {
            return emptyIterator();
        }
        public ListIterator<E> listIterator() {
            return emptyListIterator();
        }
        public int size() {
            return 0;
        }
        public boolean isEmpty() {
            return true;
        }
        public void clear() { }
        public boolean contains(Object o) {
            return false;
        }
        public boolean containsAll(Collection<?> c) {
            return c.isEmpty(); //@4905
        }
        public <T> T[] toArray(T[] a) {
            if (a.length > 0) a[0] = null; //@4910
            return a;
        }
        public E get(int i) {
            Fail.bounds("Index: " + i); //@4916
            return null;
        }
        public boolean equals(Object o) {
            return o instanceof List && ((List<?>) o).isEmpty(); //@4920
        }
        public int hashCode() {
            return 1;
        }
        public boolean removeIf(Predicate<? super E> filter) {
            Objects.requireNonNull(filter); //@4927
            return false;
        }
        public void replaceAll(UnaryOperator<E> operator) {
            Objects.requireNonNull(operator); //@4932
        }
        public void forEach(Consumer<? super E> action) {
            Objects.requireNonNull(action); //@4941
        }
        public void sort(Comparator<? super E> c) { }
    }

    private static class SingletonList<E> extends AbstractList<E> implements RandomAccess, java.io.Serializable {
        private final E element;

        SingletonList(E e) {
            element = e;
        }
        public Iterator<E> iterator() {
            return new Collections$1<E>(element);
        }
        public int size() {
            return 1;
        }
        public boolean contains(Object o) {
            return eq(o, element); //@5286
        }
        public E get(int i) {
            if (i != 0) Fail.bounds("Index: " + i + ", Size: 1"); //@5290
            return element;
        }
        public void sort(Comparator<? super E> c) { }
        public void forEach(Consumer<? super E> action) {
            action.accept(element); //@5297
        }
        public boolean removeIf(Predicate<? super E> filter) {
            Fail.unsupported(null); //@5301
            return false;
        }
        public void replaceAll(UnaryOperator<E> operator) {
            Fail.unsupported(null); //@5305
        }
        public int hashCode() {
            return 31 + Objects.hashCode(element); //@5316
        }
    }

    private static class CopiesList<E> extends AbstractList<E> implements RandomAccess, java.io.Serializable {
        private final int n;
        private final E element;

        CopiesList(int count, E e) {
            n = count;
            element = e;
        }
        public int size() {
            return n;
        }
        public boolean contains(Object o) {
            return n != 0 && eq(o, element); //@5504
        }
        public int indexOf(Object o) {
            return contains(o) ? 0 : -1; //@5508
        }
        public int lastIndexOf(Object o) {
            return contains(o) ? n - 1 : -1; //@5512
        }
        public E get(int i) {
            Objects.checkIndex(i, n); //@5516
            return element;
        }
        public void forEach(Consumer<? super E> action) {
            Objects.requireNonNull(action); //@5522
            int n = this.n;
            for (int i = 0; i < n; i++)
                action.accept(element); //@5526
        }
        public Object[] toArray() {
            Object[] a = new Object[n];
            if (element != null) Arrays.fill(a, element);
            return a;
        }
        public <T> T[] toArray(T[] a) {
            if (a.length < n) { //@5540
                a = (T[]) Mem.array(Mem.number(a), n);
                if (element != null) Arrays.fill(a, 0, n, element); //@5544
            } else {
                Arrays.fill(a, 0, n, element); //@5546
                if (a.length > n) a[n] = null;
            }
            return a;
        }
        public List<E> subList(int a, int b) {
            if (a < 0) Fail.bounds("fromIndex = " + a); //@5555
            if (b > n) Fail.bounds("toIndex = " + b); //@5557
            if (a > b) Fail.argument("fromIndex(" + a + ") > toIndex(" + b + ")"); //@5559
            return new CopiesList<E>(b - a, element);
        }
        public int hashCode() {
            if (n == 0) return 1;
            int e = element == null ? 0 : element.hashCode(); //@5580
            int h = 1;
            for (int i = 0; i < n; i++) h = 31 * h + e;
            return h;
        }
        public boolean equals(Object o) {
            if (o == this) return true;
            if (o instanceof CopiesList) {
                CopiesList<?> c = (CopiesList<?>) o;
                return n == c.n && (n == 0 || eq(element, c.element)); //@5587
            }
            if (!(o instanceof List)) return false;
            int left = n;
            Iterator<?> it = ((List<?>) o).iterator(); //@5595
            if (element == null) {
                while (it.hasNext() && left-- > 0) //@5597
                    if (it.next() != null) return false; //@5598
            } else {
                while (it.hasNext() && left-- > 0) //@5602
                    if (!element.equals(it.next())) return false; //@5603
            }
            return left == 0 && !it.hasNext(); //@5607
        }
    }

    private static class ReverseComparator implements Comparator<Object>, java.io.Serializable {
        public int compare(Object a, Object b) {
            return compare((Comparable) a, (Comparable) b); //@5669
        }
        private int compare(Comparable<Object> c1, Comparable<Object> c2) {
            return c2.compareTo(c1); //@5679
        }
        public Comparator<Object> reversed() {
            return (Comparator<Object>) Comparators.NATURAL;
        }
    }
    private static class ReverseComparator2<T> implements Comparator<T>, java.io.Serializable {
        final Comparator<T> cmp;

        ReverseComparator2(Comparator<T> c) {
            cmp = c;
        }
        public int compare(T a, T b) {
            return cmp.compare(b, a); //@5756
        }
        public boolean equals(Object o) {
            return o == this || o instanceof ReverseComparator2 && cmp.equals(((ReverseComparator2<?>) o).cmp); //@5762
        }
        public int hashCode() {
            return cmp.hashCode() ^ Integer.MIN_VALUE; //@5766
        }
        public Comparator<T> reversed() {
            return cmp;
        }
    }

    static class UnmodifiableCollection<E> implements Collection<E>, java.io.Serializable {
        final Collection<? extends E> c;

        UnmodifiableCollection(Collection<? extends E> x) {
            c = x;
        }
        public int size() {
            return c.size(); //@1067
        }
        public boolean isEmpty() {
            return c.isEmpty(); //@1068
        }
        public boolean contains(Object o) {
            return c.contains(o); //@1069
        }
        public Object[] toArray() {
            return c.toArray(); //@1070
        }
        public <T> T[] toArray(T[] a) {
            return c.toArray(a); //@1071
        }
        public <T> T[] toArray(IntFunction<T[]> generator) {
            return c.toArray(generator); //@1072
        }
        public String toString() {
            return c.toString(); //@1073
        }
        public Iterator<E> iterator() {
            return new UnmodifiableCollection$1<E>(c); //@1076
        }
        public boolean add(E e) {
            Fail.unsupported(null); //@1093
            return false;
        }
        public boolean remove(Object o) {
            Fail.unsupported(null); //@1096
            return false;
        }
        public boolean containsAll(Collection<?> x) {
            return c.containsAll(x); //@1100
        }
        public boolean addAll(Collection<? extends E> x) {
            Fail.unsupported(null); //@1103
            return false;
        }
        public boolean removeAll(Collection<?> x) {
            Fail.unsupported(null); //@1106
            return false;
        }
        public boolean retainAll(Collection<?> x) {
            Fail.unsupported(null); //@1109
            return false;
        }
        public void clear() {
            Fail.unsupported(null); //@1112
        }
        public void forEach(Consumer<? super E> action) {
            c.forEach(action); //@1118
        }
        public Stream<E> stream() {
            return (Stream<E>) (Object) c.stream();
        }
        public Spliterator<E> spliterator() {
            return (Spliterator<E>) (Object) c.spliterator();
        }
        public boolean removeIf(Predicate<? super E> filter) {
            Fail.unsupported(null); //@1122
            return false;
        }
    }
    private static class UnmodifiableCollection$1<E> implements Iterator<E> {
        private final Iterator<? extends E> i;

        UnmodifiableCollection$1(Collection<? extends E> c) {
            i = c.iterator(); //@1077
        }
        public boolean hasNext() {
            return i.hasNext(); //@1079
        }
        public E next() {
            return i.next(); //@1080
        }
        public void remove() {
            Fail.unsupported(null); //@1082
        }
        public void forEachRemaining(Consumer<? super E> action) {
            i.forEachRemaining(action); //@1087
        }
    }
    static class UnmodifiableList<E> extends UnmodifiableCollection<E> implements List<E> {
        final List<? extends E> list;

        UnmodifiableList(List<? extends E> l) {
            super(l);
            list = l;
        }
        public boolean equals(Object o) {
            return o == this || list.equals(o); //@1502
        }
        public int hashCode() {
            return list.hashCode(); //@1503
        }
        public E get(int i) {
            return list.get(i); //@1505
        }
        public E set(int i, E e) {
            Fail.unsupported(null); //@1507
            return null;
        }
        public void add(int i, E e) {
            Fail.unsupported(null); //@1510
        }
        public E remove(int i) {
            Fail.unsupported(null); //@1513
            return null;
        }
        public int indexOf(Object o) {
            return list.indexOf(o); //@1515
        }
        public int lastIndexOf(Object o) {
            return list.lastIndexOf(o); //@1516
        }
        public boolean addAll(int i, Collection<? extends E> x) {
            Fail.unsupported(null); //@1518
            return false;
        }
        public void replaceAll(UnaryOperator<E> operator) {
            Fail.unsupported(null); //@1523
        }
        public void sort(Comparator<? super E> c) {
            Fail.unsupported(null); //@1527
        }
        public ListIterator<E> listIterator() {
            return listIterator(0); //@1530
        }
        public ListIterator<E> listIterator(int i) {
            return new UnmodifiableList$1<E>(list, i); //@1533
        }
        public List<E> subList(int a, int b) {
            return new UnmodifiableList<E>(list.subList(a, b)); //@1562
        }
    }
    private static class UnmodifiableList$1<E> implements ListIterator<E> {
        private final ListIterator<? extends E> i;

        UnmodifiableList$1(List<? extends E> l, int at) {
            i = l.listIterator(at); //@1535
        }
        public boolean hasNext() {
            return i.hasNext(); //@1537
        }
        public E next() {
            return i.next(); //@1538
        }
        public boolean hasPrevious() {
            return i.hasPrevious(); //@1539
        }
        public E previous() {
            return i.previous(); //@1540
        }
        public int nextIndex() {
            return i.nextIndex(); //@1541
        }
        public int previousIndex() {
            return i.previousIndex(); //@1542
        }
        public void remove() {
            Fail.unsupported(null); //@1545
        }
        public void set(E e) {
            Fail.unsupported(null); //@1548
        }
        public void add(E e) {
            Fail.unsupported(null); //@1551
        }
        public void forEachRemaining(Consumer<? super E> action) {
            i.forEachRemaining(action); //@1556
        }
    }
    static class UnmodifiableRandomAccessList<E> extends UnmodifiableList<E> implements RandomAccess {
        UnmodifiableRandomAccessList(List<? extends E> l) {
            super(l);
        }
        public List<E> subList(int a, int b) {
            return new UnmodifiableRandomAccessList<E>(list.subList(a, b)); //@1597
        }
    }
    static class UnmodifiableSet<E> extends UnmodifiableCollection<E> implements Set<E>, java.io.Serializable {
        UnmodifiableSet(Set<? extends E> s) {
            super(s);
        }
        public boolean equals(Object o) {
            return o == this || c.equals(o); //@1254
        }
        public int hashCode() {
            return c.hashCode(); //@1255
        }
    }
    static class UnmodifiableMap<K, V> implements Map<K, V>, java.io.Serializable {
        final Map<K, V> m;
        Set<K> keySet;
        Set<Map.Entry<K, V>> entrySet;
        Collection<V> values;

        UnmodifiableMap(Map<? extends K, ? extends V> m) {
            this.m = (Map<K, V>) m;
        }
        public int size() {
            return m.size(); //@1657
        }
        public boolean isEmpty() {
            return m.isEmpty(); //@1658
        }
        public boolean containsKey(Object key) {
            return m.containsKey(key); //@1659
        }
        public boolean containsValue(Object val) {
            return m.containsValue(val); //@1660
        }
        public V get(Object key) {
            return m.get(key); //@1661
        }
        public V put(K key, V value) {
            Fail.unsupported(null); //@1664
            return null;
        }
        public V remove(Object key) {
            Fail.unsupported(null); //@1667
            return null;
        }
        public void putAll(Map<? extends K, ? extends V> m) {
            Fail.unsupported(null); //@1670
        }
        public void clear() {
            Fail.unsupported(null); //@1673
        }
        public Set<K> keySet() {
            Set<K> ks = keySet;
            if (ks == null) {
                ks = unmodifiableSet(m.keySet()); //@1682
                keySet = ks;
            }
            return ks;
        }
        public Set<Map.Entry<K, V>> entrySet() {
            Set<Map.Entry<K, V>> es = entrySet;
            if (es == null) {
                es = new UnmodifiableMap$UnmodifiableEntrySet<K, V>(m.entrySet()); //@1688
                entrySet = es;
            }
            return es;
        }
        public Collection<V> values() {
            Collection<V> vs = values;
            if (vs == null) {
                vs = new UnmodifiableCollection<V>(m.values()); //@1694
                values = vs;
            }
            return vs;
        }
        public boolean equals(Object o) {
            return o == this || m.equals(o); //@1698
        }
        public int hashCode() {
            return m.hashCode(); //@1699
        }
        public String toString() {
            return m.toString(); //@1700
        }
        public V getOrDefault(Object key, V defaultValue) {
            return m.getOrDefault(key, defaultValue); //@1707
        }
        public void forEach(BiConsumer<? super K, ? super V> action) {
            m.forEach(action); //@1712
        }
        public void replaceAll(BiFunction<? super K, ? super V, ? extends V> function) {
            Fail.unsupported(null); //@1717
        }
        public V putIfAbsent(K key, V value) {
            Fail.unsupported(null); //@1722
            return null;
        }
        public boolean remove(Object key, Object value) {
            Fail.unsupported(null); //@1727
            return false;
        }
        public boolean replace(K key, V oldValue, V newValue) {
            Fail.unsupported(null); //@1732
            return false;
        }
        public V replace(K key, V value) {
            Fail.unsupported(null); //@1737
            return null;
        }
        public V computeIfAbsent(K key, Function<? super K, ? extends V> mappingFunction) {
            Fail.unsupported(null); //@1742
            return null;
        }
        public V computeIfPresent(K key, BiFunction<? super K, ? super V, ? extends V> remappingFunction) {
            Fail.unsupported(null); //@1748
            return null;
        }
        public V compute(K key, BiFunction<? super K, ? super V, ? extends V> remappingFunction) {
            Fail.unsupported(null); //@1754
            return null;
        }
        public V merge(K key, V value, BiFunction<? super V, ? super V, ? extends V> remappingFunction) {
            Fail.unsupported(null); //@1760
            return null;
        }
    }
    static class UnmodifiableMap$UnmodifiableEntrySet<K, V> extends UnmodifiableSet<Map.Entry<K, V>> {
        UnmodifiableMap$UnmodifiableEntrySet(Set<Map.Entry<K, V>> s) {
            super(s);
        }
        public void forEach(Consumer<? super Map.Entry<K, V>> action) {
            Objects.requireNonNull(action); //@1787
            c.forEach(entryConsumer(action)); //@1788
        }
        public Stream<Map.Entry<K, V>> stream() {
            Function<Object, Object> wrap = e -> new UnmodifiableMap$UnmodifiableEntrySet$UnmodifiableEntry<K, V>((Map.Entry<K, V>) e);
            return (Stream<Map.Entry<K, V>>) (Object) ((Stream<Object>) (Object) c.stream()).<Object>map(wrap);
        }
        public Spliterator<Map.Entry<K, V>> spliterator() {
            return Spliterators.spliterator(this, Spliterator.DISTINCT);
        }
        static <K, V> Consumer<Map.Entry<K, V>> entryConsumer(Consumer<? super Map.Entry<K, V>> action) {
            return e -> action.accept(new UnmodifiableMap$UnmodifiableEntrySet$UnmodifiableEntry<K, V>(e)); //@1783
        }
        public Iterator<Map.Entry<K, V>> iterator() {
            return new UnmodifiableMap$UnmodifiableEntrySet$1<K, V>(c); //@1862
        }
        public Object[] toArray() {
            Object[] a = c.toArray(); //@1883
            int size = a.length;
            for (int i = 0; i < size; i++)
                a[i] = new UnmodifiableMap$UnmodifiableEntrySet$UnmodifiableEntry<K, V>((Map.Entry<K, V>) a[i]);
            return a;
        }
        public <T> T[] toArray(T[] a) {
            int size = c.size();
            T[] r = c.toArray(a); //@1894
            for (int i = 0; i < size; i++)
                r[i] = (T) new UnmodifiableMap$UnmodifiableEntrySet$UnmodifiableEntry<K, V>((Map.Entry<K, V>) r[i]);
            return r;
        }
        public boolean contains(Object o) {
            if (o instanceof Map.Entry) {
                return c.contains(new UnmodifiableMap$UnmodifiableEntrySet$UnmodifiableEntry<K, V>((Map.Entry<? extends K, ? extends V>) o)); //@1917
            }
            return false;
        }
        public boolean containsAll(Collection<?> coll) {
            for (Object e : coll) if (!contains(e)) return false; //@1927
            return true;
        }
        public boolean equals(Object o) {
            if (o == this) return true;
            if (!(o instanceof Set)) return false;
            Collection<?> coll = (Collection<?>) o;
            if (coll.size() != size()) return false; //@1938
            try {
                return containsAll(coll);
            } catch (ClassCastException e) {
                return false;
            } catch (NullPointerException e) {
                return false;
            }
        }
    }
    static class UnmodifiableMap$UnmodifiableEntrySet$1<K, V> implements Iterator<Map.Entry<K, V>> { //@1862
        private final Iterator<? extends Map.Entry<? extends K, ? extends V>> i;
        UnmodifiableMap$UnmodifiableEntrySet$1(Collection<? extends Map.Entry<? extends K, ? extends V>> c) {
            this.i = c.iterator(); //@1863
        }
        public boolean hasNext() {
            return i.hasNext(); //@1866
        }
        public Map.Entry<K, V> next() {
            return new UnmodifiableMap$UnmodifiableEntrySet$UnmodifiableEntry<K, V>(i.next()); //@1869
        }
        public void remove() {
            Fail.unsupported(null); //@1872
        }
        public void forEachRemaining(Consumer<? super Map.Entry<K, V>> action) {
            Objects.requireNonNull(action); //@1875
            Iterator<Map.Entry<K, V>> it = (Iterator<Map.Entry<K, V>>) (Iterator) i;
            it.forEachRemaining(UnmodifiableMap$UnmodifiableEntrySet.entryConsumer(action)); //@1876
        }
    }
    static class UnmodifiableMap$UnmodifiableEntrySet$UnmodifiableEntry<K, V> implements Map.Entry<K, V> {
        private final Map.Entry<? extends K, ? extends V> e;
        UnmodifiableMap$UnmodifiableEntrySet$UnmodifiableEntry(Map.Entry<? extends K, ? extends V> e) {
            this.e = e;
        }
        public K getKey() {
            return e.getKey(); //@1955
        }
        public V getValue() {
            return e.getValue(); //@1956
        }
        public V setValue(V value) {
            Fail.unsupported(null); //@1958
            return null;
        }
        public int hashCode() {
            return e.hashCode(); //@1960
        }
        public boolean equals(Object o) {
            if (o == this) return true;
            if (o instanceof Map.Entry) return e.equals(o); //@1965
            return false;
        }
        public String toString() {
            return e.toString(); //@1968
        }
    }
    static class UnmodifiableSequencedCollection<E> extends UnmodifiableCollection<E> implements SequencedCollection<E> {
        UnmodifiableSequencedCollection(SequencedCollection<? extends E> x) {
            super(x);
        }
        public SequencedCollection<E> reversed() {
            return new UnmodifiableSequencedCollection<E>(((SequencedCollection<E>) c).reversed());
        }
        public E getFirst() {
            return ((SequencedCollection<E>) c).getFirst(); //@1206
        }
        public E getLast() {
            return ((SequencedCollection<E>) c).getLast(); //@1210
        }
        public E removeFirst() {
            Fail.unsupported(null); //@1214
            return null;
        }
        public E removeLast() {
            Fail.unsupported(null); //@1218
            return null;
        }
    }
    static class UnmodifiableSequencedSet<E> extends UnmodifiableSequencedCollection<E> implements SequencedSet<E> {
        UnmodifiableSequencedSet(SequencedSet<? extends E> s) {
            super(s);
        }
        public SequencedSet<E> reversed() {
            return new UnmodifiableSequencedSet<E>(((SequencedSet<E>) c).reversed());
        }
        public boolean equals(Object o) {
            return o == this || c.equals(o);
        }
        public int hashCode() {
            return c.hashCode();
        }
    }
    static class UnmodifiableSequencedMap<K, V> extends UnmodifiableMap<K, V> implements SequencedMap<K, V> {
        private final SequencedMap<K, V> sm;

        UnmodifiableSequencedMap(SequencedMap<? extends K, ? extends V> m) {
            super(m);
            sm = (SequencedMap<K, V>) m;
        }
        public SequencedMap<K, V> reversed() {
            return new UnmodifiableSequencedMap<K, V>(sm.reversed());
        }
        public Map.Entry<K, V> pollFirstEntry() {
            Fail.unsupported(null); //@2023
            return null;
        }
        public Map.Entry<K, V> pollLastEntry() {
            Fail.unsupported(null); //@2027
            return null;
        }
    }
    static class UnmodifiableSortedMap<K, V> extends UnmodifiableMap<K, V> implements SortedMap<K, V> {
        final SortedMap<K, V> sm;
        UnmodifiableSortedMap(SortedMap<K, ? extends V> m) {
            super(m);
            sm = (SortedMap<K, V>) m;
        }
        public Comparator<? super K> comparator() {
            return sm.comparator();
        }
        public K firstKey() {
            return sm.firstKey(); //@2087
        }
        public K lastKey() {
            return sm.lastKey(); //@2088
        }
        public SortedMap<K, V> subMap(K fromKey, K toKey) {
            return unmodifiableSortedMap(sm.subMap(fromKey, toKey));
        }
        public SortedMap<K, V> headMap(K toKey) {
            return unmodifiableSortedMap(sm.headMap(toKey));
        }
        public SortedMap<K, V> tailMap(K fromKey) {
            return unmodifiableSortedMap(sm.tailMap(fromKey));
        }
        public SortedMap<K, V> reversed() {
            return unmodifiableSortedMap(sm.reversed());
        }
        public V putFirst(K k, V v) {
            Fail.unsupported(null);
            return null;
        }
        public V putLast(K k, V v) {
            Fail.unsupported(null);
            return null;
        }
    }
    static class UnmodifiableNavigableMap<K, V> extends UnmodifiableSortedMap<K, V> implements NavigableMap<K, V> {
        final NavigableMap<K, V> nm;
        UnmodifiableNavigableMap(NavigableMap<K, ? extends V> m) {
            super(m);
            nm = (NavigableMap<K, V>) m;
        }
        public Map.Entry<K, V> lowerEntry(K key) {
            return nm.lowerEntry(key);
        }
        public K lowerKey(K key) {
            return nm.lowerKey(key);
        }
        public Map.Entry<K, V> floorEntry(K key) {
            return nm.floorEntry(key);
        }
        public K floorKey(K key) {
            return nm.floorKey(key);
        }
        public Map.Entry<K, V> ceilingEntry(K key) {
            return nm.ceilingEntry(key);
        }
        public K ceilingKey(K key) {
            return nm.ceilingKey(key);
        }
        public Map.Entry<K, V> higherEntry(K key) {
            return nm.higherEntry(key);
        }
        public K higherKey(K key) {
            return nm.higherKey(key);
        }
        public Map.Entry<K, V> firstEntry() {
            return nm.firstEntry();
        }
        public Map.Entry<K, V> lastEntry() {
            return nm.lastEntry();
        }
        public Map.Entry<K, V> pollFirstEntry() {
            Fail.unsupported(null);
            return null;
        }
        public Map.Entry<K, V> pollLastEntry() {
            Fail.unsupported(null);
            return null;
        }
        public NavigableMap<K, V> descendingMap() {
            return unmodifiableNavigableMap(nm.descendingMap());
        }
        public NavigableMap<K, V> reversed() {
            return unmodifiableNavigableMap((NavigableMap<K, V>) nm.reversed());
        }
        public NavigableSet<K> navigableKeySet() {
            return unmodifiableNavigableSet(nm.navigableKeySet());
        }
        public NavigableSet<K> descendingKeySet() {
            return unmodifiableNavigableSet(nm.descendingKeySet());
        }
        public NavigableMap<K, V> subMap(K fromKey, boolean fromInclusive, K toKey, boolean toInclusive) {
            return unmodifiableNavigableMap(nm.subMap(fromKey, fromInclusive, toKey, toInclusive));
        }
        public NavigableMap<K, V> headMap(K toKey, boolean inclusive) {
            return unmodifiableNavigableMap(nm.headMap(toKey, inclusive));
        }
        public NavigableMap<K, V> tailMap(K fromKey, boolean inclusive) {
            return unmodifiableNavigableMap(nm.tailMap(fromKey, inclusive));
        }
        public NavigableMap<K, V> subMap(K fromKey, K toKey) {
            return unmodifiableNavigableMap((NavigableMap<K, V>) nm.subMap(fromKey, toKey));
        }
        public NavigableMap<K, V> headMap(K toKey) {
            return unmodifiableNavigableMap((NavigableMap<K, V>) nm.headMap(toKey));
        }
        public NavigableMap<K, V> tailMap(K fromKey) {
            return unmodifiableNavigableMap((NavigableMap<K, V>) nm.tailMap(fromKey));
        }
        public SequencedSet<K> sequencedKeySet() {
            return new SequencedViews.KeySet<K>(this);
        }
        public SequencedCollection<V> sequencedValues() {
            return new SequencedViews.Values<V>(this);
        }
        public SequencedSet<Map.Entry<K, V>> sequencedEntrySet() {
            return new SequencedViews.EntrySet<K, V>(this);
        }
    }
    static class UnmodifiableSortedSet<E> extends UnmodifiableSet<E> implements SortedSet<E> {
        final SortedSet<E> ss;
        UnmodifiableSortedSet(SortedSet<E> s) {
            super(s);
            ss = s;
        }
        public Comparator<? super E> comparator() {
            return ss.comparator();
        }
        public E first() {
            return ss.first(); //@1359
        }
        public E last() {
            return ss.last(); //@1360
        }
        public SortedSet<E> subSet(E fromElement, E toElement) {
            return unmodifiableSortedSet(ss.subSet(fromElement, toElement));
        }
        public SortedSet<E> headSet(E toElement) {
            return unmodifiableSortedSet(ss.headSet(toElement));
        }
        public SortedSet<E> tailSet(E fromElement) {
            return unmodifiableSortedSet(ss.tailSet(fromElement));
        }
        public SortedSet<E> reversed() {
            return unmodifiableSortedSet(ss.reversed());
        }
        public void addFirst(E e) {
            Fail.unsupported(null);
        }
        public void addLast(E e) {
            Fail.unsupported(null);
        }
    }
    static class UnmodifiableNavigableSet<E> extends UnmodifiableSortedSet<E> implements NavigableSet<E> {
        final NavigableSet<E> ns;
        UnmodifiableNavigableSet(NavigableSet<E> s) {
            super(s);
            ns = s;
        }
        public E lower(E e) {
            return ns.lower(e);
        }
        public E floor(E e) {
            return ns.floor(e);
        }
        public E ceiling(E e) {
            return ns.ceiling(e);
        }
        public E higher(E e) {
            return ns.higher(e);
        }
        public E pollFirst() {
            Fail.unsupported(null);
            return null;
        }
        public E pollLast() {
            Fail.unsupported(null);
            return null;
        }
        public Iterator<E> descendingIterator() {
            return new UnmodifiableCollection$1<E>(ns.descendingSet());
        }
        public NavigableSet<E> descendingSet() {
            return unmodifiableNavigableSet(ns.descendingSet());
        }
        public NavigableSet<E> reversed() {
            return unmodifiableNavigableSet((NavigableSet<E>) ns.reversed());
        }
        public NavigableSet<E> subSet(E fromElement, boolean fromInclusive, E toElement, boolean toInclusive) {
            return unmodifiableNavigableSet(ns.subSet(fromElement, fromInclusive, toElement, toInclusive));
        }
        public NavigableSet<E> headSet(E toElement, boolean inclusive) {
            return unmodifiableNavigableSet(ns.headSet(toElement, inclusive));
        }
        public NavigableSet<E> tailSet(E fromElement, boolean inclusive) {
            return unmodifiableNavigableSet(ns.tailSet(fromElement, inclusive));
        }
        public NavigableSet<E> subSet(E fromElement, E toElement) {
            return unmodifiableNavigableSet((NavigableSet<E>) ns.subSet(fromElement, toElement));
        }
        public NavigableSet<E> headSet(E toElement) {
            return unmodifiableNavigableSet((NavigableSet<E>) ns.headSet(toElement));
        }
        public NavigableSet<E> tailSet(E fromElement) {
            return unmodifiableNavigableSet((NavigableSet<E>) ns.tailSet(fromElement));
        }
    }
    static class EmptyMap<K, V> extends AbstractMap<K, V> implements java.io.Serializable {
        public int size() {
            return 0;
        }
        public boolean isEmpty() {
            return true;
        }
        public void clear() { }
        public boolean containsKey(Object key) {
            return false;
        }
        public boolean containsValue(Object value) {
            return false;
        }
        public V get(Object key) {
            return null;
        }
        public Set<K> keySet() {
            return emptySet();
        }
        public Collection<V> values() {
            return (Collection<V>) emptySet();
        }
        public Set<Map.Entry<K, V>> entrySet() {
            return (Set<Map.Entry<K, V>>) (Set<?>) emptySet();
        }
        public boolean equals(Object o) {
            return o == this || (o instanceof Map && ((Map<?, ?>) o).isEmpty()); //@5049
        }
        public V getOrDefault(Object key, V defaultValue) {
            return defaultValue;
        }
        public void forEach(BiConsumer<? super K, ? super V> action) {
            Objects.requireNonNull(action); //@5062
        }
        public void replaceAll(BiFunction<? super K, ? super V, ? extends V> function) {
            Objects.requireNonNull(function); //@5067
        }
        public V putIfAbsent(K key, V value) {
            Fail.unsupported(null); //@5072
            return null;
        }
        public boolean remove(Object key, Object value) {
            Fail.unsupported(null); //@5077
            return false;
        }
        public boolean replace(K key, V oldValue, V newValue) {
            Fail.unsupported(null); //@5082
            return false;
        }
        public V replace(K key, V value) {
            Fail.unsupported(null); //@5087
            return null;
        }
        public V computeIfAbsent(K key, Function<? super K, ? extends V> mappingFunction) {
            Fail.unsupported(null); //@5093
            return null;
        }
        public V computeIfPresent(K key, BiFunction<? super K, ? super V, ? extends V> remappingFunction) {
            Fail.unsupported(null); //@5099
            return null;
        }
        public V compute(K key, BiFunction<? super K, ? super V, ? extends V> remappingFunction) {
            Fail.unsupported(null); //@5105
            return null;
        }
        public V merge(K key, V value, BiFunction<? super V, ? super V, ? extends V> remappingFunction) {
            Fail.unsupported(null); //@5111
            return null;
        }
    }
    static class EmptySet<E> extends AbstractSet<E> implements java.io.Serializable {
        public Iterator<E> iterator() {
            return new EmptyIterator<E>();
        }
        public int size() {
            return 0;
        }
        public boolean isEmpty() {
            return true;
        }
        public void clear() { }
        public boolean contains(Object o) {
            return false;
        }
        public boolean containsAll(Collection<?> c) {
            return c.isEmpty(); //@4774
        }
        public Object[] toArray() {
            return new Object[0];
        }
        public <T> T[] toArray(T[] a) {
            if (a.length > 0) a[0] = null;
            return a;
        }
        public void forEach(Consumer<? super E> action) {
            Objects.requireNonNull(action); //@4787
        }
        public boolean removeIf(Predicate<? super E> filter) {
            Objects.requireNonNull(filter); //@4791
            return false;
        }
        public int hashCode() {
            return 0;
        }
    }
    static class SingletonSet<E> extends AbstractSet<E> implements java.io.Serializable {
        private final E element;
        SingletonSet(E e) {
            element = e;
        }
        public Iterator<E> iterator() {
            return new Collections$1<E>(element);
        }
        public int size() {
            return 1;
        }
        public boolean contains(Object o) {
            return Collections.eq(o, element); //@5230
        }
        public void forEach(Consumer<? super E> action) {
            action.accept(element); //@5235
        }
        public boolean removeIf(Predicate<? super E> filter) {
            Fail.unsupported(null); //@5243
            return false;
        }
        public int hashCode() {
            return Objects.hashCode(element); //@5247
        }
    }
    static class SingletonMap<K, V> extends AbstractMap<K, V> implements java.io.Serializable {
        private final K k;
        private final V v;
        private Set<K> keySet;
        private Set<Map.Entry<K, V>> entrySet;
        private Collection<V> values;
        SingletonMap(K key, V value) {
            k = key;
            v = value;
        }
        public int size() {
            return 1;
        }
        public boolean isEmpty() {
            return false;
        }
        public boolean containsKey(Object key) {
            return Collections.eq(key, k);
        }
        public boolean containsValue(Object value) {
            return Collections.eq(value, v); //@5360
        }
        public V get(Object key) {
            return Collections.eq(key, k) ? v : null; //@5361
        }
        public Set<K> keySet() {
            if (keySet == null) keySet = new SingletonSet<K>(k);
            return keySet;
        }
        public Set<Map.Entry<K, V>> entrySet() {
            if (entrySet == null) entrySet = new SingletonSet<Map.Entry<K, V>>(new AbstractMap.SimpleImmutableEntry<K, V>(k, v));
            return entrySet;
        }
        public Collection<V> values() {
            if (values == null) values = new SingletonSet<V>(v);
            return values;
        }
        public V getOrDefault(Object key, V defaultValue) {
            return Collections.eq(key, k) ? v : defaultValue; //@5389
        }
        public void forEach(BiConsumer<? super K, ? super V> action) {
            action.accept(k, v); //@5394
        }
        public void replaceAll(BiFunction<? super K, ? super V, ? extends V> function) {
            Fail.unsupported(null); //@5399
        }
        public V putIfAbsent(K key, V value) {
            Fail.unsupported(null); //@5404
            return null;
        }
        public boolean remove(Object key, Object value) {
            Fail.unsupported(null); //@5409
            return false;
        }
        public boolean replace(K key, V oldValue, V newValue) {
            Fail.unsupported(null); //@5414
            return false;
        }
        public V replace(K key, V value) {
            Fail.unsupported(null); //@5419
            return null;
        }
        public V computeIfAbsent(K key, Function<? super K, ? extends V> mappingFunction) {
            Fail.unsupported(null); //@5425
            return null;
        }
        public V computeIfPresent(K key, BiFunction<? super K, ? super V, ? extends V> remappingFunction) {
            Fail.unsupported(null); //@5431
            return null;
        }
        public V compute(K key, BiFunction<? super K, ? super V, ? extends V> remappingFunction) {
            Fail.unsupported(null); //@5437
            return null;
        }
        public V merge(K key, V value, BiFunction<? super V, ? super V, ? extends V> remappingFunction) {
            Fail.unsupported(null); //@5443
            return null;
        }
        public int hashCode() {
            return Objects.hashCode(k) ^ Objects.hashCode(v); //@5448
        }
    }
    static class SynchronizedCollection<E> implements Collection<E>, java.io.Serializable {
        final Collection<E> c;

        SynchronizedCollection(Collection<E> c) {
            this.c = Objects.requireNonNull(c); //@2299
        }
        public int size() {
            return c.size();
        }
        public boolean isEmpty() {
            return c.isEmpty();
        }
        public boolean contains(Object o) {
            return c.contains(o);
        }
        public Object[] toArray() {
            return c.toArray();
        }
        public <T> T[] toArray(T[] a) {
            return c.toArray(a);
        }
        public <T> T[] toArray(IntFunction<T[]> generator) {
            return c.toArray(generator);
        }
        public String toString() {
            return c.toString();
        }
        public Iterator<E> iterator() {
            return c.iterator();
        }
        public boolean add(E e) {
            return c.add(e);
        }
        public boolean remove(Object o) {
            return c.remove(o);
        }
        public boolean containsAll(Collection<?> x) {
            return c.containsAll(x);
        }
        public boolean addAll(Collection<? extends E> x) {
            return c.addAll(x);
        }
        public boolean removeAll(Collection<?> x) {
            return c.removeAll(x);
        }
        public boolean retainAll(Collection<?> x) {
            return c.retainAll(x);
        }
        public void clear() {
            c.clear();
        }
        public void forEach(Consumer<? super E> action) {
            c.forEach(action);
        }
        public boolean removeIf(Predicate<? super E> filter) {
            return c.removeIf(filter);
        }
        public Spliterator<E> spliterator() {
            return c.spliterator();
        }
        public Stream<E> stream() {
            return c.stream();
        }
        public Stream<E> parallelStream() {
            return c.parallelStream();
        }
    }
    static class SynchronizedList<E> extends SynchronizedCollection<E> implements List<E> {
        final List<E> list;

        SynchronizedList(List<E> list) {
            super(list); //@2715
            this.list = list;
        }
        public boolean equals(Object o) {
            return o == this || list.equals(o);
        }
        public int hashCode() {
            return list.hashCode();
        }
        public E get(int i) {
            return list.get(i);
        }
        public E set(int i, E e) {
            return list.set(i, e);
        }
        public void add(int i, E e) {
            list.add(i, e);
        }
        public E remove(int i) {
            return list.remove(i);
        }
        public int indexOf(Object o) {
            return list.indexOf(o);
        }
        public int lastIndexOf(Object o) {
            return list.lastIndexOf(o);
        }
        public boolean addAll(int i, Collection<? extends E> x) {
            return list.addAll(i, x);
        }
        public ListIterator<E> listIterator() {
            return list.listIterator();
        }
        public ListIterator<E> listIterator(int i) {
            return list.listIterator(i);
        }
        public List<E> subList(int a, int b) {
            return new SynchronizedList<E>(list.subList(a, b));
        }
        public void replaceAll(UnaryOperator<E> operator) {
            list.replaceAll(operator);
        }
        public void sort(Comparator<? super E> c) {
            list.sort(c);
        }
        public E getFirst() {
            return list.getFirst();
        }
        public E getLast() {
            return list.getLast();
        }
        public void addFirst(E e) {
            list.addFirst(e);
        }
        public void addLast(E e) {
            list.addLast(e);
        }
        public E removeFirst() {
            return list.removeFirst();
        }
        public E removeLast() {
            return list.removeLast();
        }
        public List<E> reversed() {
            return new SynchronizedList<E>(list.reversed());
        }
    }
    static class SynchronizedRandomAccessList<E> extends SynchronizedList<E> implements RandomAccess {
        SynchronizedRandomAccessList(List<E> list) {
            super(list);
        }
        public List<E> subList(int a, int b) {
            return new SynchronizedRandomAccessList<E>(list.subList(a, b));
        }
        public List<E> reversed() {
            return new SynchronizedRandomAccessList<E>(list.reversed());
        }
    }
    static class SynchronizedSet<E> extends SynchronizedCollection<E> implements Set<E> {
        SynchronizedSet(Set<E> s) {
            super(s); //@2428
        }
        public boolean equals(Object o) {
            return o == this || c.equals(o);
        }
        public int hashCode() {
            return c.hashCode();
        }
    }
    static class SynchronizedMap<K, V> implements Map<K, V>, java.io.Serializable {
        final Map<K, V> m;
        Set<K> keySet;
        Set<Map.Entry<K, V>> entrySet;
        Collection<V> values;

        SynchronizedMap(Map<K, V> m) {
            this.m = Objects.requireNonNull(m); //@2967
        }
        public int size() {
            return m.size();
        }
        public boolean isEmpty() {
            return m.isEmpty();
        }
        public boolean containsKey(Object key) {
            return m.containsKey(key);
        }
        public boolean containsValue(Object value) {
            return m.containsValue(value);
        }
        public V get(Object key) {
            return m.get(key);
        }
        public V put(K key, V value) {
            return m.put(key, value);
        }
        public V remove(Object key) {
            return m.remove(key);
        }
        public void putAll(Map<? extends K, ? extends V> map) {
            m.putAll(map);
        }
        public void clear() {
            m.clear();
        }
        public Set<K> keySet() {
            if (keySet == null) keySet = new SynchronizedSet<K>(m.keySet());
            return keySet;
        }
        public Set<Map.Entry<K, V>> entrySet() {
            if (entrySet == null) entrySet = new SynchronizedSet<Map.Entry<K, V>>(m.entrySet());
            return entrySet;
        }
        public Collection<V> values() {
            if (values == null) values = new SynchronizedCollection<V>(m.values());
            return values;
        }
        public boolean equals(Object o) {
            return o == this || m.equals(o);
        }
        public int hashCode() {
            return m.hashCode();
        }
        public String toString() {
            return m.toString();
        }
        public V getOrDefault(Object key, V defaultValue) {
            return m.getOrDefault(key, defaultValue);
        }
        public void forEach(BiConsumer<? super K, ? super V> action) {
            m.forEach(action);
        }
        public void replaceAll(BiFunction<? super K, ? super V, ? extends V> function) {
            m.replaceAll(function);
        }
        public V putIfAbsent(K key, V value) {
            return m.putIfAbsent(key, value);
        }
        public boolean remove(Object key, Object value) {
            return m.remove(key, value);
        }
        public boolean replace(K key, V oldValue, V newValue) {
            return m.replace(key, oldValue, newValue);
        }
        public V replace(K key, V value) {
            return m.replace(key, value);
        }
        public V computeIfAbsent(K key, Function<? super K, ? extends V> mappingFunction) {
            return m.computeIfAbsent(key, mappingFunction);
        }
        public V computeIfPresent(K key, BiFunction<? super K, ? super V, ? extends V> remappingFunction) {
            return m.computeIfPresent(key, remappingFunction);
        }
        public V compute(K key, BiFunction<? super K, ? super V, ? extends V> remappingFunction) {
            return m.compute(key, remappingFunction);
        }
        public V merge(K key, V value, BiFunction<? super V, ? super V, ? extends V> remappingFunction) {
            return m.merge(key, value, remappingFunction);
        }
    }
}
