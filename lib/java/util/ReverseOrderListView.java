package java.util;

class ReverseOrderListView<E> implements List<E> {
    final List<E> base;
    final boolean modifiable;

    static <T> List<T> of(List<T> l, boolean modifiable) {
        return l instanceof RandomAccess ? new Rand<T>(l, modifiable) : new ReverseOrderListView<T>(l, modifiable);
    }
    static class Rand<E> extends ReverseOrderListView<E> implements RandomAccess {
        Rand(List<E> l, boolean m) {
            super(l, m);
        }
    }

    ReverseOrderListView(List<E> l, boolean m) {
        base = l;
        modifiable = m;
    }
    void checkModifiable() {
        if (!modifiable) Fail.unsupported(null); //@77
    }

    static class DescendingIterator<E> implements Iterator<E> {
        final ReverseOrderListView<E> view;
        final ListIterator<E> it;

        DescendingIterator(ReverseOrderListView<E> v) {
            view = v;
            it = v.base.listIterator(v.base.size()); //@82
        }
        public boolean hasNext() {
            return it.hasPrevious(); //@83
        }
        public E next() {
            return it.previous(); //@84
        }
        public void remove() {
            view.checkModifiable(); //@86
            it.remove(); //@87
        }
    }
    static class DescendingListIterator<E> implements ListIterator<E> {
        final ReverseOrderListView<E> view;
        final ListIterator<E> it;

        DescendingListIterator(ReverseOrderListView<E> v, int size, int i) {
            view = v;
            it = v.base.listIterator(size - i); //@98
        }
        public boolean hasNext() {
            return it.hasPrevious(); //@102
        }
        public E next() {
            return it.previous(); //@106
        }
        public boolean hasPrevious() {
            return it.hasNext(); //@110
        }
        public E previous() {
            return it.next(); //@114
        }
        public int nextIndex() {
            return view.base.size() - it.nextIndex(); //@118
        }
        public int previousIndex() {
            return nextIndex() - 1; //@122
        }
        public void remove() {
            view.checkModifiable(); //@126
            it.remove(); //@127
        }
        public void set(E e) {
            view.checkModifiable(); //@131
            it.set(e); //@132
        }
        public void add(E e) {
            view.checkModifiable(); //@136
            it.add(e); //@137
            it.previous(); //@138
        }
    }

    public void forEach(Consumer<? super E> action) {
        for (Iterator<E> it = iterator(); it.hasNext(); ) { E e = it.next(); //@145
            action.accept(e); //@146
        }
    }
    public Iterator<E> iterator() {
        return new DescendingIterator<E>(this); //@150
    }
    public boolean add(E e) {
        checkModifiable(); //@160
        base.add(0, e); //@161
        return true;
    }
    public boolean addAll(Collection<? extends E> c) {
        checkModifiable(); //@166
        E[] a = (E[]) c.toArray(); //@169
        if (a.length == 0) return false;
        return base.addAll(0, Arrays.asList(turned(a))); //@173
    }
    // The array itself, with its elements the other way round.
    static <T> T[] turned(T[] a) {
        for (int i = 0, j = a.length - 1; i < j; i++, j--) {
            T t = a[i];
            a[i] = a[j];
            a[j] = t;
        }
        return a;
    }
    public void clear() {
        checkModifiable(); //@179
        base.clear(); //@180
    }
    public boolean contains(Object o) {
        return base.contains(o); //@184
    }
    public boolean containsAll(Collection<?> c) {
        return base.containsAll(c); //@188
    }
    public boolean equals(Object o) {
        if (o == this) return true;
        if (!(o instanceof List)) return false;
        ListIterator<E> a = listIterator(); //@198
        ListIterator<?> b = ((List<?>) o).listIterator(); //@199
        while (a.hasNext() && b.hasNext()) { //@200
            E x = a.next(); //@201
            Object y = b.next(); //@202
            if (!(x == null ? y == null : x.equals(y))) return false; //@203
        }
        return !(a.hasNext() || b.hasNext()); //@206
    }
    public int hashCode() {
        int h = 1;
        for (Iterator<E> it = iterator(); it.hasNext(); ) { //@212
            E e = it.next(); //@212
            h = 31 * h + (e == null ? 0 : e.hashCode()); //@213
        }
        return h;
    }
    public boolean isEmpty() {
        return base.isEmpty(); //@218
    }
    public boolean remove(Object o) {
        checkModifiable(); //@227
        Iterator<E> it = iterator(); //@228
        if (o == null) {
            while (it.hasNext()) { //@230
                if (it.next() == null) { //@231
                    it.remove(); //@232
                    return true;
                }
            }
        } else {
            while (it.hasNext()) { //@237
                if (o.equals(it.next())) { //@238
                    it.remove(); //@239
                    return true;
                }
            }
        }
        return false;
    }
    public boolean removeAll(Collection<?> c) {
        checkModifiable(); //@249
        Objects.requireNonNull(c); //@250
        boolean changed = false;
        Iterator<E> it = iterator(); //@252
        while (it.hasNext()) { //@253
            if (c.contains(it.next())) { //@254
                it.remove(); //@255
                changed = true;
            }
        }
        return changed;
    }
    public boolean retainAll(Collection<?> c) {
        checkModifiable(); //@264
        Objects.requireNonNull(c); //@265
        boolean changed = false;
        Iterator<E> it = iterator(); //@267
        while (it.hasNext()) { //@268
            if (!c.contains(it.next())) { //@269
                it.remove(); //@270
                changed = true;
            }
        }
        return changed;
    }
    public int size() {
        return base.size(); //@278
    }
    public Object[] toArray() {
        return turned(base.toArray()); //@286
    }
    public <T> T[] toArray(T[] a) {
        return jdk.internal.util.ArraysSupport.toArrayReversed(base, a); //@290
    }
    public <T> T[] toArray(IntFunction<T[]> generator) {
        return turned(base.toArray(generator)); //@294
    }
    public String toString() {
        Iterator<E> it = iterator(); //@299
        if (!it.hasNext()) return "[]"; //@300
        StringBuilder s = new StringBuilder();
        s.append('[');
        while (true) {
            Object e = it.next(); //@306
            if (e == this) s.append("(this Collection)");
            else s.append(e); //@307
            if (!it.hasNext()) return s.append(']').toString(); //@308
            s.append(',').append(' ');
        }
    }

    public void add(int i, E e) {
        checkModifiable(); //@317
        int n = base.size(); //@318
        checkClosedRange(i, n); //@319
        base.add(n - i, e); //@320
    }
    public boolean addAll(int i, Collection<? extends E> c) {
        checkModifiable(); //@324
        int n = base.size(); //@325
        checkClosedRange(i, n); //@326
        E[] a = (E[]) c.toArray(); //@328
        if (a.length == 0) return false;
        return base.addAll(n - i, Arrays.asList(turned(a))); //@332
    }
    public E get(int i) {
        int n = base.size(); //@338
        Objects.checkIndex(i, n); //@339
        return base.get(n - i - 1); //@340
    }
    public int indexOf(Object o) {
        int i = base.lastIndexOf(o); //@344
        return i == -1 ? -1 : base.size() - i - 1; //@345
    }
    public int lastIndexOf(Object o) {
        int i = base.indexOf(o); //@349
        return i == -1 ? -1 : base.size() - i - 1; //@350
    }
    public ListIterator<E> listIterator() {
        return new DescendingListIterator<E>(this, base.size(), 0); //@354
    }
    public ListIterator<E> listIterator(int i) {
        int n = base.size(); //@358
        checkClosedRange(i, n); //@359
        return new DescendingListIterator<E>(this, n, i); //@360
    }
    public E remove(int i) {
        checkModifiable(); //@364
        int n = base.size(); //@365
        Objects.checkIndex(i, n); //@366
        return base.remove(n - i - 1); //@367
    }
    public boolean removeIf(Predicate<? super E> filter) {
        return base.removeIf(filter); //@372
    }
    public void replaceAll(UnaryOperator<E> operator) {
        base.replaceAll(operator); //@377
    }
    public void sort(Comparator<? super E> c) {
        checkModifiable(); //@381
        base.sort(Collections.reverseOrder(c)); //@382
    }
    public E set(int i, E e) {
        checkModifiable(); //@386
        int n = base.size(); //@387
        Objects.checkIndex(i, n); //@388
        return base.set(n - i - 1, e); //@389
    }
    public List<E> subList(int a, int b) {
        int n = base.size(); //@393
        Objects.checkFromToIndex(a, b, n); //@394
        return new ReverseOrderListView<E>(base.subList(n - b, n - a), modifiable); //@395
    }
    static void checkClosedRange(int i, int n) {
        if (i < 0 || i > n) Fail.place(i, n); //@404
    }
    public List<E> reversed() {
        return base;
    }
}
