package java.util;

class ReverseOrderDequeView<E> implements Deque<E> {
    final Deque<E> base;

    ReverseOrderDequeView(Deque<E> d) {
        base = d;
    }
    public void forEach(Consumer<? super E> action) {
        for (Iterator<E> it = iterator(); it.hasNext(); ) { E e = it.next(); //@55
            action.accept(e); //@56
        }
    }
    public Iterator<E> iterator() {
        return base.descendingIterator(); //@60
    }
    public boolean add(E e) {
        base.addFirst(e); //@70
        return true;
    }
    public boolean addAll(Collection<? extends E> c) {
        boolean changed = false;
        for (E e : c) { //@76
            base.addFirst(e); //@77
            changed = true;
        }
        return changed;
    }
    public void clear() {
        base.clear(); //@84
    }
    public boolean contains(Object o) {
        return base.contains(o); //@88
    }
    public boolean containsAll(Collection<?> c) {
        return base.containsAll(c); //@92
    }
    public boolean isEmpty() {
        return base.isEmpty(); //@96
    }
    public boolean remove(Object o) {
        Iterator<E> it = iterator(); //@105
        if (o == null) {
            while (it.hasNext()) { //@107
                if (it.next() == null) { //@108
                    it.remove(); //@109
                    return true;
                }
            }
        } else {
            while (it.hasNext()) { //@114
                if (o.equals(it.next())) { //@115
                    it.remove(); //@116
                    return true;
                }
            }
        }
        return false;
    }
    public boolean removeAll(Collection<?> c) {
        Objects.requireNonNull(c); //@126
        boolean changed = false;
        Iterator<E> it = iterator(); //@128
        while (it.hasNext()) { //@129
            if (c.contains(it.next())) { //@130
                it.remove(); //@131
                changed = true;
            }
        }
        return changed;
    }
    public boolean retainAll(Collection<?> c) {
        Objects.requireNonNull(c); //@140
        boolean changed = false;
        Iterator<E> it = iterator(); //@142
        while (it.hasNext()) { //@143
            if (!c.contains(it.next())) { //@144
                it.remove(); //@145
                changed = true;
            }
        }
        return changed;
    }
    public int size() {
        return base.size(); //@153
    }
    public Object[] toArray() {
        return ReverseOrderListView.turned(base.toArray()); //@161
    }
    public <T> T[] toArray(T[] a) {
        return jdk.internal.util.ArraysSupport.toArrayReversed(base, a); //@165
    }
    public <T> T[] toArray(IntFunction<T[]> generator) {
        return ReverseOrderListView.turned(base.toArray(generator)); //@169
    }
    public String toString() {
        Iterator<E> it = iterator(); //@174
        if (!it.hasNext()) return "[]"; //@175
        StringBuilder s = new StringBuilder();
        s.append('[');
        while (true) {
            Object e = it.next(); //@181
            if (e == this) s.append("(this Collection)");
            else s.append(e); //@182
            if (!it.hasNext()) return s.append(']').toString(); //@183
            s.append(',').append(' ');
        }
    }
    public Deque<E> reversed() {
        return base;
    }
    public void addFirst(E e) {
        base.addLast(e); //@192
    }
    public void addLast(E e) {
        base.addFirst(e); //@196
    }
    public Iterator<E> descendingIterator() {
        return base.iterator(); //@200
    }
    public E element() {
        return base.getLast(); //@204
    }
    public E getFirst() {
        return base.getLast(); //@208
    }
    public E getLast() {
        return base.getFirst(); //@212
    }
    public boolean offer(E e) {
        return offerFirst(e); //@216
    }
    public boolean offerFirst(E e) {
        return base.offerLast(e); //@220
    }
    public boolean offerLast(E e) {
        return base.offerFirst(e); //@224
    }
    public E peek() {
        return base.peekLast(); //@228
    }
    public E peekFirst() {
        return base.peekLast(); //@232
    }
    public E peekLast() {
        return base.peekFirst(); //@236
    }
    public E poll() {
        return base.pollLast(); //@240
    }
    public E pollFirst() {
        return base.pollLast(); //@244
    }
    public E pollLast() {
        return base.pollFirst(); //@248
    }
    public E pop() {
        return base.removeLast(); //@252
    }
    public void push(E e) {
        base.addLast(e); //@256
    }
    public E remove() {
        return base.removeLast(); //@260
    }
    public E removeFirst() {
        return base.removeLast(); //@264
    }
    public E removeLast() {
        return base.removeFirst(); //@268
    }
    public boolean removeFirstOccurrence(Object o) {
        return base.removeLastOccurrence(o); //@272
    }
    public boolean removeLastOccurrence(Object o) {
        return base.removeFirstOccurrence(o); //@276
    }
}
