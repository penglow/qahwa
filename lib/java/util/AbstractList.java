package java.util;

public abstract class AbstractList<E> extends AbstractCollection<E> implements List<E> {
    protected transient int modCount;

    protected AbstractList() { }
    public boolean add(E e) {
        add(size(), e); //@113
        return true;
    }
    public void add(int i, E e) {
        Fail.unsupported(null); //@155
    }
    public boolean addAll(int i, Collection<? extends E> c) {
        rangeCheckForAdd(i); //@269
        boolean changed = false;
        for (Iterator it = c.iterator(); it.hasNext(); ) { //@271
            E e = (E) it.next(); //@271
            add(i++, e); //@272
            changed = true;
        }
        return changed;
    }
    public void clear() {
        removeRange(0, size()); //@245
    }
    public boolean equals(Object o) {
        if (o == this) return true;
        if (!(o instanceof List)) return false;
        ListIterator<E> a = listIterator(); //@545
        ListIterator<?> b = ((List<?>) o).listIterator(); //@546
        while (a.hasNext() && b.hasNext()) { //@547
            E x = a.next(); //@548
            Object y = b.next(); //@549
            if (!(x == null ? y == null : x.equals(y))) return false; //@550
        }
        return !(a.hasNext() || b.hasNext()); //@553
    }
    public abstract E get(int i);
    public int hashCode() {
        int h = 1;
        for (Iterator<E> it = iterator(); it.hasNext(); ) { //@568
            E e = it.next(); //@568
            h = 31 * h + (e == null ? 0 : e.hashCode()); //@569
        }
        return h;
    }
    public int indexOf(Object o) {
        ListIterator<E> it = listIterator(); //@187
        if (o == null) {
            while (it.hasNext()) //@189
                if (it.next() == null) return it.previousIndex(); //@190
        } else {
            while (it.hasNext()) //@193
                if (o.equals(it.next())) //@194
                    return it.previousIndex(); //@195
        }
        return -1;
    }
    public Iterator<E> iterator() {
        return new Itr<E>(this, 0);
    }
    public int lastIndexOf(Object o) {
        ListIterator<E> it = listIterator(size()); //@213
        if (o == null) {
            while (it.hasPrevious()) //@215
                if (it.previous() == null) return it.nextIndex(); //@216
        } else {
            while (it.hasPrevious()) //@219
                if (o.equals(it.previous())) //@220
                    return it.nextIndex(); //@221
        }
        return -1;
    }
    public ListIterator<E> listIterator() {
        return listIterator(0); //@313
    }
    public ListIterator<E> listIterator(int i) {
        rangeCheckForAdd(i); //@340
        return new ListItr<E>(this, i);
    }
    public E remove(int i) {
        Fail.unsupported(null); //@169
        return null;
    }
    protected void removeRange(int a, int b) {
        ListIterator<E> it = listIterator(a); //@597
        for (int i = 0, n = b - a; i < n; i++) {
            it.next(); //@599
            it.remove(); //@600
        }
    }
    public E set(int i, E e) {
        Fail.unsupported(null); //@138
        return null;
    }
    public List<E> subList(int a, int b) {
        subListRangeCheck(a, b, size()); //@499
        return this instanceof RandomAccess ? new RandomAccessSubList<E>(this, null, a, b) : new SubList<E>(this, null, a, b);
    }
    private void rangeCheckForAdd(int i) {
        if (i < 0 || i > size()) //@633
            Fail.place(i, size()); //@634
    }
    static void subListRangeCheck(int a, int b, int n) {
        if (a < 0) Fail.bounds("fromIndex = " + a); //@507
        if (b > n) Fail.bounds("toIndex = " + b); //@509
        if (a > b) Fail.argument("fromIndex(" + a + ") > toIndex(" + b + ")"); //@511
    }

    private static class Itr<E> implements Iterator<E> {
        final AbstractList<E> list;
        int cursor, last = -1, count;

        Itr(AbstractList<E> l, int i) {
            list = l;
            cursor = i;
            count = l.modCount;
        }
        public boolean hasNext() {
            return cursor != list.size(); //@366
        }
        public E next() {
            checkForComodification(); //@370
            try {
                int i = cursor;
                E e = list.get(i); //@373
                last = i;
                cursor = i + 1;
                return e;
            } catch (IndexOutOfBoundsException e) {
                checkForComodification(); //@378
                throw new NoSuchElementException(e); //@379
            }
        }
        public void remove() {
            if (last < 0) Fail.state(); //@385
            checkForComodification(); //@386
            try {
                list.remove(last); //@389
                if (last < cursor) cursor--;
                last = -1;
                count = list.modCount;
            } catch (IndexOutOfBoundsException e) {
                Fail.changed(); //@395
            }
        }
        final void checkForComodification() {
            if (list.modCount != count) Fail.changed(); //@401
        }
    }
    private static class ListItr<E> extends Itr<E> implements ListIterator<E> {
        ListItr(AbstractList<E> l, int i) {
            super(l, i);
        }
        public void add(E e) {
            checkForComodification(); //@449
            try {
                int i = cursor;
                list.add(i, e); //@453
                last = -1;
                cursor = i + 1;
                count = list.modCount;
            } catch (IndexOutOfBoundsException x) {
                Fail.changed(); //@458
            }
        }
        public boolean hasPrevious() {
            return cursor != 0;
        }
        public int nextIndex() {
            return cursor;
        }
        public E previous() {
            checkForComodification(); //@415
            try {
                int i = cursor - 1;
                E e = list.get(i); //@418
                last = cursor = i;
                return e;
            } catch (IndexOutOfBoundsException e) {
                checkForComodification(); //@422
                throw new NoSuchElementException(e); //@423
            }
        }
        public int previousIndex() {
            return cursor - 1;
        }
        public void set(E e) {
            if (last < 0) Fail.state(); //@437
            checkForComodification(); //@438
            try {
                list.set(last, e); //@441
                count = list.modCount;
            } catch (IndexOutOfBoundsException x) {
                Fail.changed(); //@444
            }
        }
    }

    private static class SubList<E> extends AbstractList<E> {
        private final AbstractList<E> root;
        private final SubList<E> parent;
        private final int offset;
        protected int size;

        SubList(AbstractList<E> r, SubList<E> p, int a, int b) {
            root = r;
            parent = p;
            offset = p == null ? a : p.offset + a;
            size = b - a;
            modCount = r.modCount;
        }
        public E set(int i, E e) {
            Objects.checkIndex(i, size); //@780
            checkForComodification(); //@781
            return root.set(offset + i, e); //@782
        }
        public E get(int i) {
            Objects.checkIndex(i, size); //@786
            checkForComodification(); //@787
            return root.get(offset + i); //@788
        }
        public int size() {
            checkForComodification(); //@792
            return size;
        }
        public void add(int i, E e) {
            rangeCheckForAdd(i); //@797
            checkForComodification(); //@798
            root.add(offset + i, e); //@799
            update(1);
        }
        public E remove(int i) {
            Objects.checkIndex(i, size); //@804
            checkForComodification(); //@805
            E e = root.remove(offset + i); //@806
            update(-1);
            return e;
        }
        protected void removeRange(int a, int b) {
            checkForComodification(); //@812
            root.removeRange(offset + a, offset + b); //@813
            update(a - b);
        }
        public boolean addAll(Collection<? extends E> c) {
            return addAll(size, c); //@818
        }
        public boolean addAll(int i, Collection<? extends E> c) {
            rangeCheckForAdd(i); //@822
            int n = c.size(); //@823
            if (n == 0) return false;
            checkForComodification(); //@826
            root.addAll(offset + i, c); //@827
            update(n);
            return true;
        }
        public Iterator<E> iterator() {
            return listIterator(); //@833
        }
        public ListIterator<E> listIterator(int i) {
            checkForComodification(); //@837
            rangeCheckForAdd(i); //@838
            return new SubList$1<E>(this, i); //@840
        }
        public List<E> subList(int a, int b) {
            subListRangeCheck(a, b, size); //@891
            return new SubList<E>(root, this, a, b);
        }
        private void rangeCheckForAdd(int i) {
            if (i < 0 || i > size) Fail.place(i, size); //@897
        }
        private void checkForComodification() {
            if (root.modCount != modCount) Fail.changed(); //@906
        }
        private void update(int n) {
            SubList<E> s = this;
            do {
                s.size += n;
                s.modCount = root.modCount;
                s = s.parent;
            } while (s != null);
        }
    }
    private static class SubList$1<E> implements ListIterator<E> {
        private final SubList<E> list;
        private final ListIterator<E> i;

        SubList$1(SubList<E> l, int index) {
            list = l;
            i = l.root.listIterator(l.offset + index); //@842
        }
        public boolean hasNext() {
            return nextIndex() < list.size; //@845
        }
        public E next() {
            if (!hasNext()) Fail.element(); //@852
            return i.next(); //@850
        }
        public boolean hasPrevious() {
            return previousIndex() >= 0; //@856
        }
        public E previous() {
            if (!hasPrevious()) Fail.element(); //@863
            return i.previous(); //@861
        }
        public int nextIndex() {
            return i.nextIndex() - list.offset; //@867
        }
        public int previousIndex() {
            return i.previousIndex() - list.offset; //@871
        }
        public void remove() {
            i.remove(); //@875
            list.update(-1);
        }
        public void set(E e) {
            i.set(e); //@880
        }
        public void add(E e) {
            i.add(e); //@884
            list.update(1);
        }
    }
    private static class RandomAccessSubList<E> extends SubList<E> implements RandomAccess {
        RandomAccessSubList(AbstractList<E> r, SubList<E> p, int a, int b) {
            super(r, p, a, b);
        }
        public List<E> subList(int a, int b) {
            subListRangeCheck(a, b, size); //@940
            return new RandomAccessSubList<E>(super.root, this, a, b);
        }
    }
}
