package java.util;

public abstract class AbstractCollection<E> implements Collection<E> {
    protected AbstractCollection() { }
    // For a stream of the elements.
    // Where a stream of any collection takes its elements.
    static Source sourceOf(Collection<?> c) {
        return c instanceof AbstractCollection ? ((AbstractCollection<?>) c).source() : new Source.Walk(c);
    }
    Source source() {
        return this instanceof RandomAccess ? new Source.Places((List<?>) this) : new Source.Walk(this);
    }
    public boolean add(E e) {
        Fail.unsupported(null); //@253
        return false;
    }
    public boolean addAll(Collection<? extends E> c) {
        boolean changed = false;
        for (Iterator it = c.iterator(); it.hasNext(); ) { //@337
            E e = (E) it.next(); //@337
            if (add(e)) changed = true; //@338
        }
        return changed;
    }
    public void clear() {
        Iterator<E> it = iterator(); //@430
        while (it.hasNext()) { //@431
            it.next(); //@432
            it.remove(); //@433
        }
    }
    public boolean contains(Object o) {
        Iterator<E> it = iterator(); //@105
        if (o == null) {
            while (it.hasNext()) //@107
                if (it.next() == null) return true; //@108
        } else {
            while (it.hasNext()) //@111
                if (o.equals(it.next())) return true; //@112
        }
        return false;
    }
    public boolean containsAll(Collection<?> c) {
        for (Object e : c) //@310
            if (!contains(e)) return false; //@311
        return true;
    }
    public boolean isEmpty() {
        return size() == 0; //@91
    }
    public abstract Iterator<E> iterator();
    public boolean remove(Object o) {
        Iterator<E> it = iterator(); //@274
        if (o == null) {
            while (it.hasNext()) { //@276
                if (it.next() == null) { //@277
                    it.remove(); //@278
                    return true;
                }
            }
        } else {
            while (it.hasNext()) { //@283
                if (o.equals(it.next())) { //@284
                    it.remove(); //@285
                    return true;
                }
            }
        }
        return false;
    }
    public boolean removeAll(Collection<?> c) {
        Objects.requireNonNull(c); //@366
        boolean changed = false;
        Iterator<E> it = iterator(); //@368
        while (it.hasNext()) { //@369
            if (c.contains(it.next())) { //@370
                it.remove(); //@371
                changed = true;
            }
        }
        return changed;
    }
    public boolean retainAll(Collection<?> c) {
        Objects.requireNonNull(c); //@401
        boolean changed = false;
        Iterator<E> it = iterator(); //@403
        while (it.hasNext()) { //@404
            if (!c.contains(it.next())) { //@405
                it.remove(); //@406
                changed = true;
            }
        }
        return changed;
    }
    public abstract int size();
    public Object[] toArray() {
        Object[] a = new Object[size()]; //@143
        Iterator<E> it = iterator(); //@144
        for (int i = 0; i < a.length; i++) {
            if (!it.hasNext()) return Arrays.copyOf(a, i); //@146
            a[i] = it.next(); //@148
        }
        return it.hasNext() ? finishToArray(a, it) : a; //@150
    }
    public <T> T[] toArray(T[] a) {
        int n = size(); //@184
        T[] r = a.length >= n ? a : (T[]) Mem.array(Mem.number(a), n); //@185
        Iterator<E> it = iterator(); //@188
        for (int i = 0; i < r.length; i++) {
            if (!it.hasNext()) { //@191
                if (a == r) {
                    r[i] = null;
                    return r;
                }
                if (a.length < i) return Arrays.copyOf(r, i);
                System.arraycopy(r, 0, a, 0, i);
                if (a.length > i) a[i] = null;
                return a;
            }
            r[i] = (T) it.next(); //@204
        }
        return it.hasNext() ? (T[]) finishToArray(r, it) : r; //@207
    }
    // The collection has more elements than it said.
    private static Object[] finishToArray(Object[] a, Iterator<?> it) {
        int n = a.length;
        while (it.hasNext()) { //@224
            if (n == a.length) a = Arrays.copyOf(a, n + (n >> 1) + 1);
            a[n++] = it.next(); //@231
        }
        return Arrays.copyOf(a, n);
    }
    public String toString() {
        Iterator<E> it = iterator(); //@451
        if (!it.hasNext()) return "[]"; //@452
        StringBuilder s = new StringBuilder();
        s.append('[');
        while (true) {
            Object e = it.next(); //@458
            if (e == this) s.append("(this Collection)");
            else s.append(e); //@459
            if (!it.hasNext()) return s.append(']').toString(); //@460
            s.append(',').append(' ');
        }
    }
}
