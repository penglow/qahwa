package java.util;

public class ArrayList<E> extends AbstractList<E> implements List<E>, RandomAccess, Cloneable, java.io.Serializable {
    transient Object[] elementData;
    private int size;

    public ArrayList() {
        elementData = NONE;
    }
    public ArrayList(int n) {
        if (n < 0) Fail.argument("Illegal Capacity: " + n); //@161
        elementData = n == 0 ? NONE : new Object[n];
    }
    public ArrayList(Collection<? extends E> c) {
        Object[] a = c.toArray(); //@182
        size = a.length;
        elementData = own(c) ? a : Copy.part(a, 0, size, size);
    }
    private static final Object[] NONE = { };

    // Is this an ArrayList and not a class below it?
    private static boolean own(Object o) {
        return Mem.number(o) == Mem.number(new ArrayList<Object>());
    }
    private void room(int n) {
        int old = elementData.length;
        if (n > old || n < 0) elementData = Copy.part(elementData, 0, size, Math.max(Math.max(n, 10), n < 0 ? n : old + (old >> 1)));
    }

    public boolean add(E e) {
        modCount++;
        int n = size;
        if (n == elementData.length) room(n + 1);
        elementData[n] = e;
        size = n + 1;
        return true;
    }
    public void add(int i, E e) {
        rangeCheckForAdd(i); //@511
        modCount++;
        if (size == elementData.length) room(size + 1);
        Mem.copy(elementData, i + 1, elementData, i, size - i);
        elementData[i] = e;
        size++;
    }
    public boolean addAll(Collection<? extends E> c) {
        Object[] a = c.toArray(); //@753
        return put(size, a);
    }
    public boolean addAll(int i, Collection<? extends E> c) {
        rangeCheckForAdd(i); //@783
        Object[] a = c.toArray(); //@785
        return put(i, a);
    }
    private boolean put(int i, Object[] a) {
        modCount++;
        int n = a.length;
        if (n == 0) return false;
        room(size + n);
        Mem.copy(elementData, i + n, elementData, i, size - i);
        Mem.copy(elementData, i, a, 0, n);
        size += n;
        return true;
    }
    public void addFirst(E e) {
        add(0, e); //@530
    }
    public void addLast(E e) {
        add(e); //@539
    }
    public void clear() {
        modCount++;
        cut(0);
    }
    // Forgets the elements from `n` on.
    private void cut(int n) {
        for (int i = n; i < size; i++) elementData[i] = null;
        size = n;
    }
    public Object clone() {
        ArrayList<E> c = (ArrayList<E>) Mem.copyObject(this);
        c.elementData = size == 0 ? NONE : Copy.part(elementData, 0, size, size);
        c.modCount = 0;
        return c;
    }
    public boolean contains(Object o) {
        return indexOf(o) >= 0; //@276
    }
    public void ensureCapacity(int n) {
        if (n > elementData.length && (elementData != NONE || n > 10)) {
            modCount++;
            room(n);
        }
    }
    public boolean equals(Object o) {
        if (o == this) return true;
        if (!(o instanceof List)) return false;
        int count = modCount;
        boolean same;
        if (own(o))
            same = equalsArrayList((ArrayList<?>) o); //@612
        else
            same = equalsRange((List<?>) o, 0, size); //@613
        checkForComodification(count); //@615
        return same;
    }
    private boolean equalsArrayList(ArrayList<?> o) {
        int count = o.modCount, n = size;
        boolean same = n == o.size;
        for (int i = 0; same && i < n; i++)
            same = Objects.equals(elementData[i], o.elementData[i]); //@644
        o.checkForComodification(count); //@650
        return same;
    }
    boolean equalsRange(List<?> o, int from, int to) {
        Object[] a = elementData;
        Iterator<?> it = o.iterator(); //@624
        for (; from < to; from++)
            if (!it.hasNext() || !Objects.equals(a[from], it.next())) return false; //@626
        return !it.hasNext(); //@630
    }
    private void checkForComodification(int count) {
        if (modCount != count) Fail.changed(); //@656
    }
    public E get(int i) {
        Objects.checkIndex(i, size); //@428
        return (E) elementData[i];
    }
    public E getFirst() {
        if (size == 0) Fail.element(); //@440
        return (E) elementData[0];
    }
    public E getLast() {
        if (size == 0) Fail.element(); //@455
        return (E) elementData[size - 1];
    }
    public int hashCode() {
        int count = modCount;
        int h = hashCodeRange(0, size); //@665
        checkForComodification(count); //@666
        return h;
    }
    int hashCodeRange(int from, int to) {
        Object[] a = elementData;
        int h = 1;
        for (int i = from; i < to; i++) {
            Object e = a[i];
            h = 31 * h + (e == null ? 0 : e.hashCode()); //@678
        }
        return h;
    }
    public int indexOf(Object o) {
        return indexOfRange(o, 0, size); //@287
    }
    int indexOfRange(Object o, int from, int to) {
        Object[] a = elementData;
        for (int i = from; i < to; i++)
            if (o == null ? a[i] == null : o.equals(a[i])) return i; //@300
        return -1;
    }
    public boolean isEmpty() {
        return size == 0;
    }
    public Iterator<E> iterator() {
        return new Itr<E>(this, 0);
    }
    public int lastIndexOf(Object o) {
        return lastIndexOfRange(o, 0, size); //@316
    }
    int lastIndexOfRange(Object o, int from, int to) {
        Object[] a = elementData;
        for (int i = to - 1; i >= from; i--)
            if (o == null ? a[i] == null : o.equals(a[i])) return i; //@329
        return -1;
    }
    public ListIterator<E> listIterator() {
        return new ListItr<E>(this, 0);
    }
    public ListIterator<E> listIterator(int i) {
        rangeCheckForAdd(i); //@1006
        return new ListItr<E>(this, i);
    }
    public E remove(int i) {
        Objects.checkIndex(i, size); //@552
        return take(i);
    }
    private E take(int i) {
        E e = (E) elementData[i];
        modCount++;
        Mem.copy(elementData, i, elementData, i + 1, size - i - 1);
        elementData[--size] = null;
        return e;
    }
    public boolean remove(Object o) {
        for (int i = 0; i < size; i++) {
            if (o == null ? elementData[i] == null : o.equals(elementData[i])) { //@707
                take(i);
                return true;
            }
        }
        return false;
    }
    public boolean removeAll(Collection<?> c) {
        return batchRemove(c, false, 0, size); //@874
    }
    public boolean retainAll(Collection<?> c) {
        return batchRemove(c, true, 0, size); //@894
    }
    boolean batchRemove(Collection<?> c, boolean keep, int from, int to) {
        Objects.requireNonNull(c); //@899
        Object[] a = elementData;
        int r = from;
        while (true) {
            if (r == to) return false;
            if (c.contains(a[r]) != keep) break; //@906
            r++;
        }
        int w = r++;
        for (; r < to; r++) {
            Object e = a[r];
            if (c.contains(e) == keep) a[w++] = e; //@912
        }
        modCount += to - w;
        close(w, to);
        return true;
    }
    // Moves what is after `to` down to `from`.
    private void close(int from, int to) {
        Mem.copy(elementData, from, elementData, to, size - to);
        cut(size - to + from);
    }
    public E removeFirst() {
        if (size == 0) Fail.element(); //@569
        return take(0);
    }
    public E removeLast() {
        if (size == 0) Fail.element(); //@587
        return take(size - 1);
    }
    protected void removeRange(int from, int to) {
        if (from > to) Fail.bounds("From Index: " + from + " > To Index: " + to); //@821
        modCount++;
        shiftTailOverGap(elementData, from, to); //@824
        cut(size - to + from);
    }
    private void shiftTailOverGap(Object[] a, int from, int to) {
        System.arraycopy(a, to, a, from, size - to); //@829
    }
    Source source() {
        return new Elements(this);
    }
    // Looks for changes of the list only at the end, or after each element that is sent alone.
    private static class Elements extends Source.Indexed {
        final ArrayList<?> list;

        Elements(ArrayList<?> list) {
            this.list = list;
        }
        Object[] array() {
            return list.elementData;
        }
        int start() {
            return 0;
        }
        int end() {
            return list.size;
        }
        int changes() {
            return list.modCount;
        }
    }
    public void forEach(Consumer<? super E> action) {
        Objects.requireNonNull(action); //@1599
        int expected = modCount;
        Object[] a = elementData;
        int n = size;
        for (int i = 0; modCount == expected && i < n; i++)
            action.accept((E) a[i]); //@1604
        if (modCount != expected) Fail.changed(); //@1606
    }
    public boolean removeIf(Predicate<? super E> filter) {
        return removeIf(filter, 0, size); //@1751
    }
    boolean removeIf(Predicate<? super E> filter, int from, int to) {
        Objects.requireNonNull(filter); //@1759
        int expected = modCount;
        Object[] a = elementData;
        int i = from;
        while (i < to && !filter.test((E) a[i])) //@1763
            i++;
        if (i >= to) {
            if (modCount != expected) Fail.changed(); //@1786
            return false;
        }
        boolean[] remove = new boolean[to - from];
        remove[i - from] = true;
        for (i++; i < to; i++)
            if (filter.test((E) a[i])) //@1773
                remove[i - from] = true;
        if (modCount != expected) Fail.changed(); //@1776
        int w = from;
        for (int j = from; j < to; j++)
            if (!remove[j - from]) a[w++] = a[j];
        close(w, to);
        modCount += to - w;
        return true;
    }
    public void replaceAll(UnaryOperator<E> operator) {
        replaceAllRange(operator, 0, size); //@1793
        modCount++;
    }
    void replaceAllRange(UnaryOperator<E> operator, int from, int to) {
        Objects.requireNonNull(operator); //@1799
        int expected = modCount;
        Object[] a = elementData;
        for (int i = from; i < to; i++) {
            a[i] = operator.apply((E) a[i]); //@1803
            if (modCount != expected) Fail.changed(); //@1805
        }
    }
    public E set(int i, E e) {
        Objects.checkIndex(i, size); //@471
        E old = (E) elementData[i];
        elementData[i] = e;
        return old;
    }
    public int size() {
        return size;
    }
    public void sort(Comparator<? super E> c) {
        sortRange(c, 0, size); //@1810
        modCount++;
    }
    void sortRange(Comparator<? super E> c, int from, int to) {
        int count = modCount;
        Arrays.sort((E[]) elementData, from, to, c); //@1817
        if (modCount != count) Fail.changed(); //@1819
    }
    public List<E> subList(int from, int to) {
        subListRangeCheck(from, to, size); //@1191
        return new SubList<E>(this, null, from, to);
    }
    public Object[] toArray() {
        return Copy.part(elementData, 0, size, size);
    }
    public <T> T[] toArray(T[] a) {
        if (a.length < size) //@399
            return (T[]) Arrays.copyOf(elementData, size, a.getClass()); //@401
        System.arraycopy(elementData, 0, a, 0, size); //@402
        if (a.length > size) a[size] = null;
        return a;
    }
    public void trimToSize() {
        modCount++;
        if (size < elementData.length) elementData = Copy.part(elementData, 0, size, size);
    }
    private void rangeCheckForAdd(int i) {
        if (i > size || i < 0) Fail.place(i, size); //@839
    }

    private static class Itr<E> implements Iterator<E> {
        final ArrayList<E> list;
        int cursor, last = -1, count;

        Itr(ArrayList<E> l, int i) {
            list = l;
            cursor = i;
            count = l.modCount;
        }
        public boolean hasNext() {
            return cursor != list.size;
        }
        public E next() {
            checkForComodification(); //@1050
            int i = cursor;
            if (i >= list.size) Fail.element(); //@1053
            cursor = i + 1;
            last = i;
            return (E) list.elementData[i];
        }
        public void remove() {
            if (last < 0) Fail.state(); //@1063
            checkForComodification(); //@1064
            list.remove(last); //@1067
            cursor = last;
            last = -1;
            count = list.modCount;
        }
        public void forEachRemaining(Consumer<? super E> action) {
            Objects.requireNonNull(action); //@1078
            int n = list.size;
            int i = cursor;
            if (i < n) {
                Object[] a = list.elementData;
                for (; i < n && count == list.modCount; i++)
                    action.accept((E) a[i]); //@1086
                cursor = i;
                last = i - 1;
                checkForComodification(); //@1090
            }
        }
        final void checkForComodification() {
            if (list.modCount != count) Fail.changed(); //@1096
        }
    }

    private static class ListItr<E> extends Itr<E> implements ListIterator<E> {
        ListItr(ArrayList<E> l, int i) {
            super(l, i);
        }
        public void add(E e) {
            checkForComodification(); //@1147
            int i = cursor;
            list.add(i, e); //@1151
            cursor = i + 1;
            last = -1;
            count = list.modCount;
        }
        public boolean hasPrevious() {
            return cursor != 0;
        }
        public int nextIndex() {
            return cursor;
        }
        public E previous() {
            checkForComodification(); //@1123
            int i = cursor - 1;
            if (i < 0) Fail.element(); //@1126
            cursor = last = i;
            return (E) list.elementData[i];
        }
        public int previousIndex() {
            return cursor - 1;
        }
        public void set(E e) {
            if (last < 0) Fail.state(); //@1136
            checkForComodification(); //@1137
            list.set(last, e); //@1140
        }
    }

    // `SubList` alone would be the one of AbstractList here.
    private static class SubList<E> extends AbstractList<E> implements RandomAccess {
        private final ArrayList<E> root;
        private final ArrayList.SubList<E> parent;
        private final int offset;
        private int size;

        SubList(ArrayList<E> r, ArrayList.SubList<E> p, int a, int b) {
            root = r;
            parent = p;
            offset = p == null ? a : p.offset + a;
            size = b - a;
            modCount = p == null ? r.modCount : p.modCount;
        }
        public E set(int i, E e) {
            Objects.checkIndex(i, size); //@1224
            checkForComodification(); //@1225
            E old = (E) root.elementData[offset + i];
            root.elementData[offset + i] = e;
            return old;
        }
        public E get(int i) {
            Objects.checkIndex(i, size); //@1232
            checkForComodification(); //@1233
            return (E) root.elementData[offset + i];
        }
        public int size() {
            checkForComodification(); //@1238
            return size;
        }
        public void add(int i, E e) {
            rangeCheckForAdd(i); //@1243
            checkForComodification(); //@1244
            root.add(offset + i, e); //@1245
            update(1);
        }
        public E remove(int i) {
            Objects.checkIndex(i, size); //@1250
            checkForComodification(); //@1251
            E e = root.remove(offset + i); //@1252
            update(-1);
            return e;
        }
        protected void removeRange(int a, int b) {
            checkForComodification(); //@1258
            root.removeRange(offset + a, offset + b); //@1259
            update(a - b);
        }
        public boolean addAll(Collection<? extends E> c) {
            return addAll(size, c); //@1264
        }
        public boolean addAll(int i, Collection<? extends E> c) {
            rangeCheckForAdd(i); //@1268
            int n = c.size(); //@1269
            if (n == 0) return false;
            checkForComodification(); //@1272
            root.addAll(offset + i, c); //@1273
            update(n);
            return true;
        }
        public void replaceAll(UnaryOperator<E> operator) {
            root.replaceAllRange(operator, offset, offset + size); //@1279
        }
        public boolean removeAll(Collection<?> c) {
            return batchRemove(c, false); //@1283
        }
        public boolean retainAll(Collection<?> c) {
            return batchRemove(c, true); //@1287
        }
        public boolean removeIf(Predicate<? super E> filter) {
            checkForComodification(); //@1301
            int old = root.size;
            boolean changed = root.removeIf(filter, offset, offset + size); //@1303
            if (changed) update(root.size - old);
            return changed;
        }
        private boolean batchRemove(Collection<?> c, boolean keep) {
            checkForComodification(); //@1291
            int old = root.size;
            boolean changed = root.batchRemove(c, keep, offset, offset + size); //@1294
            if (changed) update(root.size - old);
            return changed;
        }
        public Object[] toArray() {
            checkForComodification(); //@1310
            return Copy.part(root.elementData, offset, size, size);
        }
        public <T> T[] toArray(T[] a) {
            checkForComodification(); //@1316
            if (a.length < size) //@1317
                return (T[]) Arrays.copyOfRange(root.elementData, offset, offset + size, a.getClass()); //@1318
            System.arraycopy(root.elementData, offset, a, 0, size); //@1320
            if (a.length > size) a[size] = null;
            return a;
        }
        public boolean equals(Object o) {
            if (o == this) return true;
            if (!(o instanceof List)) return false;
            boolean same = root.equalsRange((List<?>) o, offset, offset + size); //@1335
            checkForComodification(); //@1336
            return same;
        }
        public int hashCode() {
            int h = root.hashCodeRange(offset, offset + size); //@1341
            checkForComodification(); //@1342
            return h;
        }
        public int indexOf(Object o) {
            int i = root.indexOfRange(o, offset, offset + size); //@1347
            checkForComodification(); //@1348
            return i >= 0 ? i - offset : -1;
        }
        public int lastIndexOf(Object o) {
            int i = root.lastIndexOfRange(o, offset, offset + size); //@1353
            checkForComodification(); //@1354
            return i >= 0 ? i - offset : -1;
        }
        public boolean contains(Object o) {
            return indexOf(o) >= 0; //@1359
        }
        public Iterator<E> iterator() {
            return listIterator(); //@1363
        }
        public ListIterator<E> listIterator(int i) {
            checkForComodification(); //@1367
            rangeCheckForAdd(i); //@1368
            return new ArrayList.SubList$1<E>(this, i);
        }
        public List<E> subList(int a, int b) {
            subListRangeCheck(a, b, size); //@1483
            return new ArrayList.SubList<E>(root, this, a, b);
        }
        private void rangeCheckForAdd(int i) {
            if (i < 0 || i > size) Fail.place(i, size); //@1489
        }
        private void checkForComodification() {
            if (root.modCount != modCount) Fail.changed(); //@1498
        }
        private void update(int n) {
            ArrayList.SubList<E> s = this;
            do {
                s.size += n;
                s.modCount = root.modCount;
                s = s.parent;
            } while (s != null);
        }
        Source source() {
            return new SubElements<E>(this);
        }
        private static class SubElements<E> extends Source.Indexed {
            final ArrayList.SubList<E> list;

            SubElements(ArrayList.SubList<E> list) {
                this.list = list;
            }
            void snapshot() {
                super.snapshot();
                expected = list.modCount;
            }
            Object[] array() {
                return list.root.elementData;
            }
            int start() {
                return list.offset;
            }
            int end() {
                return list.offset + list.size;
            }
            int changes() {
                return list.root.modCount;
            }
        }
        public void sort(Comparator<? super E> c) {
            checkForComodification(); //@1588
            root.sortRange(c, offset, offset + size); //@1589
            update(0);
        }
    }

    private static class SubList$1<E> implements ListIterator<E> {
        private final SubList<E> list;
        private int cursor, last = -1, count;

        SubList$1(SubList<E> l, int i) {
            list = l;
            cursor = i;
            count = l.modCount;
        }
        public boolean hasNext() {
            return cursor != list.size;
        }
        public E next() {
            checkForComodification(); //@1381
            if (cursor >= list.size) Fail.element(); //@1384
            last = cursor++;
            return (E) list.root.elementData[list.offset + last];
        }
        public boolean hasPrevious() {
            return cursor != 0;
        }
        public E previous() {
            checkForComodification(); //@1398
            if (cursor <= 0) Fail.element(); //@1401
            last = --cursor;
            return (E) list.root.elementData[list.offset + last];
        }
        public int nextIndex() {
            return cursor;
        }
        public int previousIndex() {
            return cursor - 1;
        }
        public void remove() {
            if (last < 0) Fail.state(); //@1436
            checkForComodification(); //@1437
            list.remove(last); //@1440
            cursor = last;
            last = -1;
            count = list.modCount;
        }
        public void set(E e) {
            if (last < 0) Fail.state(); //@1451
            checkForComodification(); //@1452
            list.root.set(list.offset + last, e); //@1455
        }
        public void add(E e) {
            checkForComodification(); //@1462
            int i = cursor;
            list.add(i, e); //@1466
            cursor = i + 1;
            last = -1;
            count = list.modCount;
        }
        public void forEachRemaining(Consumer<? super E> action) {
            Objects.requireNonNull(action); //@1410
            int n = list.size;
            int i = cursor;
            if (i < n) {
                Object[] a = list.root.elementData;
                int base = list.offset;
                for (; i < n && count == list.root.modCount; i++)
                    action.accept((E) a[base + i]); //@1418
                cursor = i;
                last = i - 1;
                checkForComodification(); //@1422
            }
        }
        final void checkForComodification() {
            if (list.root.modCount != count) Fail.changed(); //@1477
        }
    }
}
