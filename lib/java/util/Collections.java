package java.util;

public final class Collections {
    private Collections() { }
    public static final List EMPTY_LIST = new EmptyList<Object>();
    static final Object REVERSE = new ReverseComparator();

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
        int n1 = c1.size(); //@5929
        int n2 = c2.size(); //@5930
        if (n1 == 0 || n2 == 0) return true;
        Collection<?> in = c2, all = c1;
        if (n1 > n2) {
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
}
