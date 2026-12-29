package java.util;

public class PriorityQueue<E> extends AbstractQueue<E> {
    Object[] heap;
    int size, modCount;
    Comparator<? super E> comparator;

    public PriorityQueue() {
        this(11, null);
    }
    public PriorityQueue(int initialCapacity) {
        this(initialCapacity, null); //@142
    }
    public PriorityQueue(int initialCapacity, Comparator<? super E> comparator) {
        if (initialCapacity < 1) Fail.argument(null); //@174
        heap = new Object[initialCapacity];
        this.comparator = comparator;
    }
    public PriorityQueue(Comparator<? super E> comparator) {
        this(11, comparator);
    }
    public PriorityQueue(Collection<? extends E> c) {
        initFromCollection(c); //@208
    }
    public PriorityQueue(PriorityQueue<? extends E> c) {
        comparator = (Comparator<? super E>) c.comparator;
        size = c.size;
        heap = new Object[Math.max(1, size)];
        Mem.copy(heap, 0, c.heap, 0, size);
    }
    public PriorityQueue(SortedSet<? extends E> c) { // SortedSet
        comparator = (Comparator<? super E>) c.comparator();
        heap = c.toArray();
        size = heap.length;
    }

    private void initFromCollection(Collection<? extends E> c) {
        if (c instanceof PriorityQueue) {
            PriorityQueue<? extends E> q = (PriorityQueue<? extends E>) c;
            comparator = (Comparator<? super E>) q.comparator;
            size = q.size;
            heap = new Object[Math.max(1, size)];
            Mem.copy(heap, 0, q.heap, 0, size);
            return;
        }
        if (c instanceof SortedSet) { // SortedSet
            comparator = (Comparator<? super E>) ((SortedSet<? extends E>) c).comparator();
            heap = c.toArray(); // SortedSet
            size = heap.length;
            return;
        }
        comparator = null;
        heap = c.toArray();
        size = heap.length;
        if (size == 1 && heap[0] == null) Fail.nothing(null);
        heapify(); //@283
    }
    private void grow(int need) {
        int next = heap.length == 0 ? 1 : heap.length * 2;
        if (next < need) next = need;
        heap = Copy.part(heap, 0, size, next);
    }
    private int compare(Object a, Object b) {
        if (comparator != null) return comparator.compare((E) a, (E) b);
        return ((Comparable<Object>) a).compareTo(b);
    }
    private int up(int k, Object x) {
        while (k > 0) {
            int p = (k - 1) >>> 1;
            Object parent = heap[p];
            if (comparator == null && (Comparable<Object>) parent == null) break;
            if (compare(x, parent) >= 0) break;
            heap[k] = parent;
            k = p;
        }
        heap[k] = x;
        return k;
    }
    private int down(int k, Object x) {
        int n = size;
        while (true) {
            int c = k * 2 + 1;
            if (c >= n) break;
            int r = c + 1;
            if (r < n && compare(heap[c], heap[r]) > 0) c = r;
            Object child = heap[c];
            if (compare(x, child) <= 0) break;
            heap[k] = child;
            k = c;
        }
        heap[k] = x;
        return k;
    }
    private void siftUp(int k, E x) {
        if (comparator != null) siftUpUsingComparator(k, x); //@637
        else siftUpComparable(k, x); //@639
    }
    private void siftUpComparable(int k, E x) {
        Comparable<Object> key = (Comparable<Object>) x; //@643
        up(k, x); //@643
    }
    private void siftUpUsingComparator(int k, E x) {
        up(k, x); //@660
    }
    private void siftDownComparable(int k, E x) {
        Comparable<Object> key = (Comparable<Object>) x; //@685
        down(k, x); //@694
    }
    private void siftDownUsingComparator(int k, E x) {
        down(k, x);
    }
    private void heapify() {
        for (int i = size / 2 - 1; i >= 0; i--) {
            Object x = heap[i];
            if (comparator == null) siftDownComparable(i, (E) x); //@731
            else siftDownUsingComparator(i, (E) x);
        }
    }
    public boolean add(E e) {
        return offer(e); //@311
    }
    public boolean offer(E e) {
        if (e == null) Fail.nothing(null); //@325
        modCount++;
        int i = size;
        if (i >= heap.length) grow(i + 1);
        if (i == 0) heap[0] = e;
        else siftUp(i, e); //@330
        size = i + 1;
        return true;
    }
    public E peek() {
        return size == 0 ? null : (E) heap[0];
    }
    public E poll() {
        if (size == 0) return null;
        modCount++;
        int n = size - 1;
        E e = (E) heap[0];
        Object x = heap[n];
        heap[n] = null;
        size = n;
        if (n != 0) down(0, x);
        return e;
    }
    public boolean remove(Object o) {
        if (o == null) return false;
        for (int i = 0; i < size; i++)
            if (o.equals(heap[i])) {
                drop(i);
                return true;
            }
        return false;
    }
    private int drop(int i) {
        int n = size - 1;
        Object moved = heap[n];
        heap[n] = null;
        size = n;
        modCount++;
        if (n == i) return -1;
        int p = down(i, moved);
        if (p == i) p = up(i, moved);
        return p;
    }
    public boolean contains(Object o) {
        if (o == null) return false;
        for (int i = 0; i < size; i++)
            if (o.equals(heap[i])) return true;
        return false;
    }
    public int size() {
        return size;
    }
    public void clear() {
        for (int i = 0; i < size; i++) heap[i] = null;
        size = 0;
        modCount++;
    }
    public Comparator<? super E> comparator() {
        return comparator;
    }
    private boolean bulkRemove(Predicate<Object> drop, Collection<?> c) {
        int n = size;
        boolean[] gone = new boolean[n];
        boolean any = false;
        for (int i = 0; i < n; i++)
            if (drop.test(heap[i])) {
                gone[i] = true;
                any = true;
            }
        if (!any) return false;
        int w = 0;
        for (int i = 0; i < n; i++)
            if (!gone[i]) {
                if (w != i) heap[w] = heap[i];
                w++;
            }
        for (int i = w; i < n; i++) heap[i] = null;
        size = w;
        modCount++;
        heapify();
        return true;
    }
    public boolean removeIf(Predicate<? super E> filter) {
        Objects.requireNonNull(filter); //@894
        return bulkRemove(e -> filter.test((E) e), null);
    }
    public boolean removeAll(Collection<?> c) {
        Objects.requireNonNull(c); //@902
        return bulkRemove(e -> c.contains(e), c);
    }
    public boolean retainAll(Collection<?> c) {
        Objects.requireNonNull(c); //@910
        return bulkRemove(e -> !c.contains(e), c);
    }
    public void forEach(Consumer<? super E> action) {
        Objects.requireNonNull(action); //@965
        int expected = modCount;
        int n = size;
        for (int i = 0; i < n && modCount == expected; i++)
            action.accept((E) heap[i]);
        if (modCount != expected) Fail.changed(); //@971
    }
    Source source() {
        return new Elements<E>(this);
    }
    private static class Elements<E> extends Source {
        final PriorityQueue<E> queue;
        int at, to, expected;
        boolean started;

        Elements(PriorityQueue<E> queue) {
            this.queue = queue;
            flags = Pipe.SIZED;
        }
        void snapshot() {
            started = true;
            expected = queue.modCount;
            to = queue.size;
            at = 0;
        }
        long size() {
            if (!started) snapshot();
            return to - at;
        }
        boolean one(Sink s) {
            if (!started) snapshot();
            if (at >= to) return false;
            if (queue.modCount != expected) Fail.changed();
            s.accept(queue.heap[at++]);
            return true;
        }
        void all(Sink s) {
            if (!started) snapshot();
            while (at < to) {
                Object x = queue.heap[at++];
                if (x != null) s.accept(x);
            }
            if (queue.modCount != expected) Fail.changed();
        }
    }
    public Iterator<E> iterator() {
        return new Itr<E>(this);
    }

    private static class Itr<E> implements Iterator<E> {
        final PriorityQueue<E> q;
        int cursor, lastRet = -1, expected;
        ArrayDeque<E> later;
        Object outside;

        Itr(PriorityQueue<E> q) {
            this.q = q;
            expected = q.modCount;
        }
        public boolean hasNext() {
            return cursor < q.size || later != null && !later.isEmpty();
        }
        public E next() {
            if (q.modCount != expected) Fail.changed(); //@520
            if (cursor < q.size) {
                lastRet = cursor;
                outside = null;
                return (E) q.heap[cursor++];
            }
            if (later != null && !later.isEmpty()) {
                E e = later.pollFirst();
                lastRet = -1;
                outside = e;
                return e;
            }
            Fail.element(); //@529
            return null;
        }
        private void forget(Object moved, int at, int from) {
            if (at >= 0 && at < from) {
                if (later == null) later = new ArrayDeque<E>();
                later.add((E) moved);
            } else {
                cursor = from;
            }
        }
        public void remove() {
            if (q.modCount != expected) Fail.changed();
            if (lastRet < 0 && outside == null) Fail.state(); //@549
            if (lastRet >= 0) {
                int i = lastRet;
                lastRet = -1;
                int n = q.size;
                if (n - 1 == i) q.drop(i);
                else {
                    Object moved = q.heap[n - 1];
                    int p = q.drop(i);
                    forget(moved, p, i);
                }
            } else {
                Object e = outside;
                outside = null;
                int idx = -1;
                for (int j = 0; j < q.size; j++)
                    if (q.heap[j] == e) {
                        idx = j;
                        break;
                    }
                if (idx >= 0) {
                    int n = q.size;
                    if (n - 1 == idx) q.drop(idx);
                    else {
                        Object moved = q.heap[n - 1];
                        int p = q.drop(idx);
                        if (p >= 0 && p < idx) {
                            if (later == null) later = new ArrayDeque<E>();
                            later.add((E) moved);
                        }
                    }
                }
            }
            expected = q.modCount;
        }
    }
}
