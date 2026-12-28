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
    static <E> List<E> listFromArray(E[] a) {
        E[] b = (E[]) new Object[a.length];
        for (int i = 0; i < a.length; i++) b[i] = Objects.requireNonNull(a[i]); //@209
        return new ListN<E>(b);
    }
    static <E> List<E> listCopy(Collection<? extends E> coll) {
        if (coll instanceof List12 || coll instanceof ListN) return (List<E>) coll;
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
            if (o == null) Fail.nothing(null); //@523
            for (int i = 0; i < size; i++)
                if (Objects.equals(o, get(i))) return i; //@526
            return -1;
        }
        public int lastIndexOf(Object o) {
            if (o == null) Fail.nothing(null); //@536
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
            if (o == null) Fail.nothing(null); //@761
            for (int i = 0; i < elements.length; i++)
                if (Objects.equals(o, elements[i])) return i; //@765
            return -1;
        }
        public int lastIndexOf(Object o) {
            if (o == null) Fail.nothing(null); //@775
            for (int i = elements.length - 1; i >= 0; i--)
                if (Objects.equals(o, elements[i])) return i; //@779
            return -1;
        }
    }
}
