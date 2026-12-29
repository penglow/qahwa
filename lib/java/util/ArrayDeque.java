package java.util;

public class ArrayDeque<E> extends AbstractCollection<E> implements Deque<E>, Cloneable, java.io.Serializable {
    Object[] ring;
    int head, size;

    public ArrayDeque() {
        ring = new Object[17];
    }
    public ArrayDeque(int n) {
        ring = new Object[Math.max(1, n + 1)];
    }
    public ArrayDeque(Collection<? extends E> c) {
        this(c.size());
        copyElements(c);
    }
    private void copyElements(Collection c) {
        if (c == this) {
            int n = size;
            for (int i = 0; i < n; i++) addLast(at(i));
            return;
        }
        Iterator it = c.iterator();
        while (it.hasNext()) addLast((E) it.next());
    }

    private int pos(int i) {
        int j = head + i;
        return j >= ring.length ? j - ring.length : j;
    }
    private E at(int i) {
        return (E) ring[pos(i)];
    }
    private int inc(int i) {
        return i + 1 == ring.length ? 0 : i + 1;
    }
    private int dec(int i) {
        return i == 0 ? ring.length - 1 : i - 1;
    }
    // Makes room for `need` elements, keeping one empty place and the tail.
    private void room(int need) {
        int old = ring.length;
        if (old > need) return;
        int next = old * 2 + 2;
        if (next < need + 1) next = need + 1;
        int oldTail = head + size;
        if (oldTail >= old) oldTail -= old;
        int nh = oldTail - size;
        if (nh < 0) nh += next;
        Object[] a = new Object[next];
        for (int i = 0; i < size; i++) {
            int j = nh + i;
            if (j >= next) j -= next;
            a[j] = at(i);
        }
        ring = a;
        head = nh;
    }
    private void putFront(E e) {
        room(size + 1);
        head = dec(head);
        ring[head] = e;
        size++;
    }
    private void putBack(E e) {
        int old = ring.length;
        if (size < old - 1) {
            ring[pos(size)] = e;
            size++;
            return;
        }
        int next = old * 2 + 2;
        int nh = head - old;
        if (nh < 0) nh += next;
        Object[] a = new Object[next];
        for (int i = 0; i < size; i++) {
            int j = nh + i;
            if (j >= next) j -= next;
            a[j] = at(i);
        }
        int j = nh + size;
        if (j >= next) j -= next;
        a[j] = e;
        ring = a;
        head = nh;
        size++;
    }
    private E takeFront() {
        if (size == 0) return null;
        E e = at(0);
        ring[head] = null;
        head = inc(head);
        size--;
        return e;
    }
    private E takeBack() {
        if (size == 0) return null;
        E e = at(size - 1);
        ring[pos(size - 1)] = null;
        size--;
        return e;
    }
    private E lookFront() {
        return size == 0 ? null : at(0);
    }
    private E lookBack() {
        return size == 0 ? null : at(size - 1);
    }
    // Removes a physical slot, closing the gap from the shorter side. True if the left side moved.
    private boolean removeSlot(int p) {
        int len = ring.length;
        int left = p - head;
        if (left < 0) left += len;
        int right = size - left - 1;
        // Only an iterator can ask for a place that is no longer in use.
        if (right < 0) Fail.changed();
        if (left < right) {
            for (int k = p; k != head; k = dec(k)) ring[k] = ring[dec(k)];
            ring[head] = null;
            head = inc(head);
            size--;
            return true;
        }
        int last = pos(size - 1);
        for (int k = p; k != last; k = inc(k)) ring[k] = ring[inc(k)];
        ring[last] = null;
        size--;
        return false;
    }
    private void removeAt(int i) {
        removeSlot(pos(i));
    }

    public void addFirst(E e) {
        if (e == null) Fail.nothing(null); //@284
        putFront(e);
    }
    public void addLast(E e) {
        if (e == null) Fail.nothing(null); //@301
        putBack(e);
    }
    public boolean add(E e) {
        addLast(e); //@492
        return true;
    }
    public boolean offerFirst(E e) {
        addFirst(e); //@338
        return true;
    }
    public boolean offerLast(E e) {
        addLast(e); //@350
        return true;
    }
    public boolean offer(E e) {
        return offerLast(e); //@506
    }
    public void push(E e) {
        addFirst(e); //@577
    }
    public E removeFirst() {
        E e = pollFirst();
        if (e == null) Fail.element(); //@360
        return e;
    }
    public E removeLast() {
        E e = pollLast();
        if (e == null) Fail.element(); //@370
        return e;
    }
    public E remove() {
        return removeFirst(); //@521
    }
    public E pop() {
        return removeFirst(); //@591
    }
    public E pollFirst() {
        return takeFront();
    }
    public E pollLast() {
        return takeBack();
    }
    public E poll() {
        return pollFirst();
    }
    public E getFirst() {
        if (size == 0) Fail.element(); //@400
        return at(0);
    }
    public E getLast() {
        if (size == 0) Fail.element(); //@411
        return at(size - 1);
    }
    public E element() {
        return getFirst(); //@549
    }
    public E peekFirst() {
        return lookFront();
    }
    public E peekLast() {
        return lookBack();
    }
    public E peek() {
        return peekFirst();
    }
    public boolean contains(Object o) {
        if (o == null) return false;
        for (int i = 0; i < size; i++)
            if (o.equals(at(i))) return true;
        return false;
    }
    public boolean removeFirstOccurrence(Object o) {
        if (o == null) return false;
        for (int i = 0; i < size; i++)
            if (o.equals(at(i))) {
                removeAt(i);
                return true;
            }
        return false;
    }
    public boolean removeLastOccurrence(Object o) {
        if (o == null) return false;
        for (int i = size - 1; i >= 0; i--)
            if (o.equals(at(i))) {
                removeAt(i);
                return true;
            }
        return false;
    }
    public boolean remove(Object o) {
        return removeFirstOccurrence(o);
    }
    public int size() {
        return size;
    }
    public boolean isEmpty() {
        return size == 0;
    }
    public void clear() {
        for (int i = 0; i < size; i++) ring[pos(i)] = null;
        head = 0;
        size = 0;
    }
    public ArrayDeque<E> clone() {
        if (Mem.number(this) != Mem.number(new ArrayDeque<Object>(0))) Fail.later("clone() of a class below ArrayDeque");
        ArrayDeque<E> d = new ArrayDeque<E>(0);
        Object[] a = new Object[ring.length];
        Mem.copy(a, 0, ring, 0, ring.length);
        d.ring = a;
        d.head = head;
        d.size = size;
        return d;
    }
    public boolean addAll(Collection<? extends E> c) {
        int n = c.size();
        if (n == 0) return false;
        room(size + n);
        copyElements(c);
        if (c == this) Fail.changed();
        return true;
    }
    private boolean batch(Predicate<Object> drop) {
        int n = size, first = 0, oldHead = head;
        while (first < n && !drop.test(at(first))) first++;
        if (first == n) {
            if (size != n) Fail.changed();
            return false;
        }
        // The first match starts a second pass with the tail as it is now.
        int start = oldHead + first, end = pos(size);
        if (start >= ring.length) start -= ring.length;
        int count = end - start;
        if (count < 0) count += ring.length;
        boolean[] gone = new boolean[count];
        gone[0] = true;
        n = size;
        for (int i = first + 1; i < n; i++) gone[i - first] = drop.test(at(i));
        int w = first;
        for (int i = first + 1; i < n; i++)
            if (!gone[i - first]) ring[pos(w++)] = at(i);
        if (size != n) Fail.changed();
        for (int i = w; i < n; i++) ring[pos(i)] = null;
        size = w;
        return true;
    }
    Source source() {
        return new Elements<E>(this);
    }
    // Reads the places of the array that were taken at the start, and only notices a change if one of them is empty.
    private static class Elements<E> extends Source {
        final ArrayDeque<E> deque;
        int at, to, count;

        Elements(ArrayDeque<E> deque) {
            this.deque = deque;
            flags = Pipe.SIZED;
        }
        void snapshot() {
            at = deque.head;
            count = deque.size;
            to = deque.pos(count);
        }
        long size() {
            return count;
        }
        private int next(Object[] ring) {
            int i = at;
            at = i + 1 == ring.length ? 0 : i + 1;
            return i;
        }
        boolean one(Sink s) {
            if (at == to) return false;
            Object[] ring = deque.ring;
            Object x = ring[next(ring)];
            if (x == null) Fail.changed();
            s.accept(x);
            return true;
        }
        void all(Sink s) {
            if (at == to) return;
            Object[] ring = deque.ring;
            if (ring[at] == null || ring[to == 0 ? ring.length - 1 : to - 1] == null) Fail.changed();
            while (at != to) s.accept(ring[next(ring)]);
        }
    }
    public boolean removeIf(Predicate<? super E> filter) {
        Objects.requireNonNull(filter); //@898
        return batch(e -> filter.test((E) e));
    }
    public boolean removeAll(Collection<?> c) {
        Objects.requireNonNull(c); //@906
        return batch(e -> c.contains(e));
    }
    public boolean retainAll(Collection<?> c) {
        Objects.requireNonNull(c); //@914
        return batch(e -> !c.contains(e));
    }
    public void forEach(Consumer<? super E> action) {
        Objects.requireNonNull(action); //@881
        int n = size;
        int p = head;
        Object[] a = ring;
        for (int i = 0; i < n; i++) {
            action.accept((E) a[p]); //@884
            if (++p == a.length) p = 0;
        }
        if (p != (ring.length == 0 ? 0 : pos(size))) Fail.changed(); //@888
    }
    public Object[] toArray() {
        return all();
    }
    private Object[] all() {
        Object[] a = new Object[size];
        for (int i = 0; i < size; i++) a[i] = at(i);
        return a;
    }
    public <T> T[] toArray(T[] a) {
        Object[] all = all();
        if (a.length < size) return (T[]) Arrays.copyOf(all, size, a.getClass());
        System.arraycopy(all, 0, a, 0, size);
        if (a.length > size) a[size] = null;
        return a;
    }
    public Iterator<E> iterator() {
        return new Itr<E>(this, false);
    }
    public Iterator<E> descendingIterator() {
        return new Itr<E>(this, true);
    }

    private static class Itr<E> implements Iterator<E> {
        final ArrayDeque<E> d;
        final boolean desc;
        int cursor, remaining, lastRet = -1;

        Itr(ArrayDeque<E> d, boolean desc) {
            this.d = d;
            this.desc = desc;
            remaining = d.size();
            int len = d.ring.length;
            if (desc) cursor = (d.head + d.size - 1 + len) % len;
            else cursor = d.head;
        }
        public boolean hasNext() {
            return remaining > 0;
        }
        public E next() {
            if (remaining <= 0) Fail.element();
            int c = cursor;
            Object e = d.ring[c];
            if (e == null) Fail.changed();
            lastRet = c;
            remaining--;
            int len = d.ring.length;
            cursor = desc ? (c == 0 ? len - 1 : c - 1) : (c + 1 == len ? 0 : c + 1);
            return (E) e;
        }
        // The place where the deque ends in this direction: its first one, or the one after its last.
        private int edge() {
            return desc ? d.head : d.pos(d.size);
        }
        // Looks for changes of the deque only before and after.
        public void forEachRemaining(Consumer<? super E> action) {
            Objects.requireNonNull(action);
            int n = remaining;
            if (n <= 0) return;
            Object[] ring = d.ring;
            int c = cursor, len = ring.length, edge = (desc ? c - n + 1 + len : c + n) % len;
            if (ring[c] == null || edge() != edge) Fail.changed();
            remaining = 0;
            for (; n > 0; n--) {
                lastRet = c;
                action.accept((E) ring[c]);
                c = desc ? (c == 0 ? len - 1 : c - 1) : (c + 1 == len ? 0 : c + 1);
            }
            if (edge() != edge) Fail.changed();
        }
        public void remove() {
            if (lastRet < 0) Fail.state();
            boolean left = d.removeSlot(lastRet);
            lastRet = -1;
            int len = d.ring.length;
            if (desc) {
                if (left) cursor = cursor + 1 == len ? 0 : cursor + 1;
            } else if (!left) {
                cursor = cursor == 0 ? len - 1 : cursor - 1;
            }
        }
    }
}
