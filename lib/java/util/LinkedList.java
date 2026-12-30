package java.util;

public class LinkedList<E> extends AbstractSequentialList<E> implements List<E>, Deque<E>, Cloneable, java.io.Serializable {
    transient int size;
    transient Node<E> first, last;

    private static class Node<E> {
        E item;
        Node<E> next, prev;
    }

    public LinkedList() { }
    public LinkedList(Collection<? extends E> c) {
        addAll(c); //@131
    }

    // Puts a value before `x`, or at the end if that is null.
    private void link(E e, Node<E> x) {
        Node<E> n = new Node<E>(), p = x == null ? last : x.prev;
        n.item = e;
        n.next = x;
        n.prev = p;
        if (p == null) first = n;
        else p.next = n;
        if (x == null) last = n;
        else x.prev = n;
        size++;
        modCount++;
    }
    private E unlink(Node<E> x) {
        Node<E> n = x.next, p = x.prev;
        if (p == null) first = n;
        else p.next = n;
        if (n == null) last = p;
        else n.prev = p;
        E e = x.item;
        // An iterator can still be at this place.
        x.next = x.prev = null;
        x.item = null;
        size--;
        modCount++;
        return e;
    }
    private Node<E> node(int i) {
        Node<E> x;
        if (i < size >> 1) {
            x = first;
            while (--i >= 0) x = x.next;
        } else {
            x = last;
            while (++i < size) x = x.prev;
        }
        return x;
    }

    Source source() {
        return new Elements<E>(this);
    }
    private static class Elements<E> extends Source {
        final LinkedList<E> list;
        Node<E> next;
        int expected, total, remaining;

        Elements(LinkedList<E> list) {
            this.list = list;
            flags = Pipe.SIZED;
        }
        void snapshot() {
            expected = list.modCount;
            next = list.first;
            total = remaining = list.size;
        }
        long size() {
            return total;
        }
        boolean one(Sink s) {
            if (remaining <= 0 || next == null) return false;
            Node<E> x = next;
            next = x.next;
            remaining--;
            s.accept(x.item);
            if (list.modCount != expected) Fail.changed();
            return true;
        }
        void all(Sink s) {
            while (remaining > 0 && next != null) {
                Node<E> x = next;
                next = x.next;
                remaining--;
                s.accept(x.item);
            }
            if (list.modCount != expected) Fail.changed();
        }
    }
    public boolean add(E e) {
        link(e, null);
        return true;
    }
    public void add(int i, E e) {
        checkPositionIndex(i); //@519
        link(e, i == size ? null : node(i));
    }
    public boolean addAll(Collection<? extends E> c) {
        return addAll(size, c); //@399
    }
    public boolean addAll(int i, Collection<? extends E> c) {
        checkPositionIndex(i); //@418
        Object[] a = c.toArray(); //@420
        if (a.length == 0) return false;
        Node<E> x = i == size ? null : node(i);
        int count = modCount;
        for (int k = 0; k < a.length; k++) link((E) a[k], x);
        modCount = count + 1;
        return true;
    }
    public void addFirst(E e) {
        link(e, first);
    }
    public void addLast(E e) {
        link(e, null);
    }
    public void clear() {
        // An iterator can still be at one of the places.
        for (Node<E> x = first; x != null; ) {
            Node<E> n = x.next;
            x.next = x.prev = null;
            x.item = null;
            x = n;
        }
        first = last = null;
        size = 0;
        modCount++;
    }
    public Object clone() {
        LinkedList<E> c = (LinkedList<E>) Mem.copyObject(this);
        c.first = c.last = null;
        c.size = c.modCount = 0;
        for (Node<E> x = first; x != null; x = x.next) c.add(x.item);
        return c;
    }
    public boolean contains(Object o) {
        return indexOf(o) >= 0; //@329
    }
    public Iterator<E> descendingIterator() {
        return new DescendingIterator<E>(this); //@998
    }
    public E element() {
        return getFirst(); //@675
    }
    public E get(int i) {
        checkElementIndex(i); //@488
        return node(i).item;
    }
    public E getFirst() {
        if (first == null) Fail.element(); //@256
        return first.item;
    }
    public E getLast() {
        if (last == null) Fail.element(); //@269
        return last.item;
    }
    public int indexOf(Object o) {
        int i = 0;
        for (Node<E> x = first; x != null; x = x.next) {
            if (o == null ? x.item == null : o.equals(x.item)) return i; //@617
            i++;
        }
        return -1;
    }
    public int lastIndexOf(Object o) {
        int i = size;
        for (Node<E> x = last; x != null; x = x.prev) {
            i--;
            if (o == null ? x.item == null : o.equals(x.item)) return i; //@647
        }
        return -1;
    }
    public ListIterator<E> listIterator(int i) {
        checkPositionIndex(i); //@879
        return new ListItr<E>(this, i);
    }
    public boolean offer(E e) {
        return add(e); //@708
    }
    public boolean offerFirst(E e) {
        addFirst(e); //@720
        return true;
    }
    public boolean offerLast(E e) {
        addLast(e); //@732
        return true;
    }
    public E peek() {
        return first == null ? null : first.item;
    }
    public E peekFirst() {
        return first == null ? null : first.item;
    }
    public E peekLast() {
        return last == null ? null : last.item;
    }
    public E poll() {
        return first == null ? null : unlink(first);
    }
    public E pollFirst() {
        return first == null ? null : unlink(first);
    }
    public E pollLast() {
        return last == null ? null : unlink(last);
    }
    public E pop() {
        return removeFirst(); //@813
    }
    public void push(E e) {
        addFirst(e); //@798
    }
    public E remove() {
        return removeFirst(); //@697
    }
    public E remove(int i) {
        checkElementIndex(i); //@537
        return unlink(node(i));
    }
    public boolean remove(Object o) {
        for (Node<E> x = first; x != null; x = x.next) {
            if (o == null ? x.item == null : o.equals(x.item)) { //@377
                unlink(x);
                return true;
            }
        }
        return false;
    }
    public E removeFirst() {
        if (first == null) Fail.element(); //@282
        return unlink(first);
    }
    public boolean removeFirstOccurrence(Object o) {
        return remove(o); //@826
    }
    public E removeLast() {
        if (last == null) Fail.element(); //@295
        return unlink(last);
    }
    public boolean removeLastOccurrence(Object o) {
        for (Node<E> x = last; x != null; x = x.prev) {
            if (o == null ? x.item == null : o.equals(x.item)) { //@848
                unlink(x);
                return true;
            }
        }
        return false;
    }
    public E set(int i, E e) {
        checkElementIndex(i); //@502
        Node<E> x = node(i);
        E old = x.item;
        x.item = e;
        return old;
    }
    public int size() {
        return size;
    }
    public Object[] toArray() {
        return toArray(new Object[size], true);
    }
    public <T> T[] toArray(T[] a) {
        if (a.length < size) //@1109
            a = (T[]) Mem.array(Mem.number(a), size);
        return (T[]) toArray(a, true);
    }
    private Object[] toArray(Object[] a, boolean fits) {
        int i = 0;
        for (Node<E> x = first; x != null; x = x.next)
            a[i++] = x.item; //@1115
        if (a.length > size) a[size] = null;
        return a;
    }
    private void checkElementIndex(int i) {
        if (i < 0 || i >= size) Fail.place(i, size); //@567
    }
    private void checkPositionIndex(int i) {
        if (i < 0 || i > size) Fail.place(i, size); //@572
    }

    public LinkedList<E> reversed() {
        return new ReverseOrderLinkedListView<E>(this);
    }

    // Both kinds of view already exist; this one is a LinkedList, too.
    private static class ReverseOrderLinkedListView<E> extends LinkedList<E> {
        private final LinkedList<E> list;
        private final List<E> rlist;
        private final Deque<E> rdeque;

        ReverseOrderLinkedListView(LinkedList<E> l) {
            list = l;
            rlist = new ReverseOrderListView<E>(l, true);
            rdeque = new ReverseOrderDequeView<E>(l);
        }
        Source source() {
            return new Source.Walk(rlist);
        }
        public String toString() {
            return rlist.toString(); //@1305
        }
        public boolean retainAll(Collection<?> c) {
            return rlist.retainAll(c); //@1309
        }
        public boolean removeAll(Collection<?> c) {
            return rlist.removeAll(c); //@1313
        }
        public boolean containsAll(Collection<?> c) {
            return rlist.containsAll(c); //@1317
        }
        public boolean isEmpty() {
            return rlist.isEmpty(); //@1321
        }
        public boolean removeIf(Predicate<? super E> filter) {
            return rlist.removeIf(filter); //@1333
        }
        public <T> T[] toArray(IntFunction<T[]> generator) {
            return rlist.toArray(generator); //@1337
        }
        public void forEach(Consumer<? super E> action) {
            rlist.forEach(action); //@1341
        }
        public Iterator<E> iterator() {
            return rlist.iterator(); //@1345
        }
        public int hashCode() {
            return rlist.hashCode(); //@1349
        }
        public boolean equals(Object o) {
            return rlist.equals(o); //@1353
        }
        public List<E> subList(int a, int b) {
            return rlist.subList(a, b); //@1357
        }
        public ListIterator<E> listIterator() {
            return rlist.listIterator(); //@1361
        }
        public void sort(Comparator<? super E> c) {
            rlist.sort(c); //@1365
        }
        public void replaceAll(UnaryOperator<E> operator) {
            rlist.replaceAll(operator); //@1369
        }
        public Object[] toArray() {
            return rlist.toArray(); //@1381
        }
        public <T> T[] toArray(T[] a) {
            return rlist.toArray(a); //@1385
        }
        public Iterator<E> descendingIterator() {
            return rdeque.descendingIterator(); //@1389
        }
        public ListIterator<E> listIterator(int i) {
            return rlist.listIterator(i); //@1393
        }
        public boolean removeLastOccurrence(Object o) {
            return rdeque.removeLastOccurrence(o); //@1397
        }
        public boolean removeFirstOccurrence(Object o) {
            return rdeque.removeFirstOccurrence(o); //@1401
        }
        public E pop() {
            return rdeque.pop(); //@1405
        }
        public void push(E e) {
            rdeque.push(e); //@1409
        }
        public E pollLast() {
            return rdeque.pollLast(); //@1413
        }
        public E pollFirst() {
            return rdeque.pollFirst(); //@1417
        }
        public E peekLast() {
            return rdeque.peekLast(); //@1421
        }
        public E peekFirst() {
            return rdeque.peekFirst(); //@1425
        }
        public boolean offerLast(E e) {
            return rdeque.offerLast(e); //@1429
        }
        public boolean offerFirst(E e) {
            return rdeque.offerFirst(e); //@1433
        }
        public boolean offer(E e) {
            return rdeque.offer(e); //@1437
        }
        public E remove() {
            return rdeque.remove(); //@1441
        }
        public E poll() {
            return rdeque.poll(); //@1445
        }
        public E element() {
            return rdeque.element(); //@1449
        }
        public E peek() {
            return rdeque.peek(); //@1453
        }
        public int lastIndexOf(Object o) {
            return rlist.lastIndexOf(o); //@1457
        }
        public int indexOf(Object o) {
            return rlist.indexOf(o); //@1461
        }
        public E remove(int i) {
            return rlist.remove(i); //@1465
        }
        public void add(int i, E e) {
            rlist.add(i, e); //@1469
        }
        public E set(int i, E e) {
            return rlist.set(i, e); //@1473
        }
        public E get(int i) {
            return rlist.get(i); //@1477
        }
        public void clear() {
            rlist.clear(); //@1481
        }
        public boolean addAll(int i, Collection<? extends E> c) {
            return rlist.addAll(i, c); //@1485
        }
        public boolean addAll(Collection<? extends E> c) {
            return rlist.addAll(c); //@1489
        }
        public boolean remove(Object o) {
            return rlist.remove(o); //@1493
        }
        public boolean add(E e) {
            return rlist.add(e); //@1497
        }
        public int size() {
            return rlist.size(); //@1501
        }
        public boolean contains(Object o) {
            return rlist.contains(o); //@1505
        }
        public void addLast(E e) {
            rdeque.addLast(e); //@1509
        }
        public void addFirst(E e) {
            rdeque.addFirst(e); //@1513
        }
        public E removeLast() {
            return rdeque.removeLast(); //@1517
        }
        public E removeFirst() {
            return rdeque.removeFirst(); //@1521
        }
        public E getLast() {
            return rdeque.getLast(); //@1525
        }
        public E getFirst() {
            return rdeque.getFirst(); //@1529
        }
        public LinkedList<E> reversed() {
            return list;
        }
    }

    private static class ListItr<E> implements ListIterator<E> {
        private final LinkedList<E> list;
        // The element that came last, and the one that comes next.
        private Node<E> last, next;
        private int index, count;

        ListItr(LinkedList<E> l, int i) {
            list = l;
            next = i == l.size ? null : l.node(i);
            index = i;
            count = l.modCount;
        }
        public boolean hasNext() {
            return index < list.size;
        }
        public E next() {
            checkForComodification(); //@900
            if (index >= list.size) Fail.element(); //@902
            last = next;
            next = next.next;
            index++;
            return last.item;
        }
        public boolean hasPrevious() {
            return index > 0;
        }
        public E previous() {
            checkForComodification(); //@915
            if (index <= 0) Fail.element(); //@917
            last = next = next == null ? list.last : next.prev;
            index--;
            return last.item;
        }
        public int nextIndex() {
            return index;
        }
        public int previousIndex() {
            return index - 1;
        }
        public void remove() {
            checkForComodification(); //@933
            if (last == null) Fail.state(); //@935
            Node<E> after = last.next;
            list.unlink(last);
            if (next == last) next = after;
            else index--;
            last = null;
            count++;
        }
        public void set(E e) {
            if (last == null) Fail.state(); //@949
            checkForComodification(); //@950
            last.item = e;
        }
        public void add(E e) {
            checkForComodification(); //@955
            last = null;
            list.link(e, next);
            index++;
            count++;
        }
        public void forEachRemaining(Consumer<? super E> action) {
            Objects.requireNonNull(action); //@966
            while (next != null && list.modCount == count) {
                action.accept(next.item); //@968
                last = next;
                next = next.next;
                index++;
            }
            checkForComodification(); //@973
        }
        final void checkForComodification() {
            if (list.modCount != count) Fail.changed(); //@978
        }
    }

    private static class DescendingIterator<E> implements Iterator<E> {
        private final ListItr<E> it;

        DescendingIterator(LinkedList<E> l) {
            it = new ListItr<E>(l, l.size()); //@1005
        }
        public boolean hasNext() {
            return it.hasPrevious();
        }
        public E next() {
            return it.previous(); //@1010
        }
        public void remove() {
            it.remove(); //@1013
        }
    }
}
