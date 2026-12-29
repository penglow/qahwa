package java.util;

public class Vector<E> extends AbstractList<E> implements List<E>, RandomAccess, Cloneable, java.io.Serializable {
    protected Object[] elementData;
    protected int elementCount;
    protected int capacityIncrement;

    public Vector() {
        this(10);
    }
    public Vector(int initialCapacity) {
        this(initialCapacity, 0); //@159
    }
    public Vector(int initialCapacity, int capacityIncrement) {
        if (initialCapacity < 0) Fail.argument("Illegal Capacity: " + initialCapacity); //@144
        elementData = new Object[initialCapacity];
        this.capacityIncrement = capacityIncrement;
    }
    public Vector(Collection<? extends E> c) {
        Object[] a = c.toArray(); //@182
        elementData = Copy.part(a, 0, a.length, a.length);
        elementCount = a.length;
    }

    private void room(int min) {
        if (min <= elementData.length) return;
        int old = elementData.length;
        int next = old + (capacityIncrement > 0 ? capacityIncrement : old);
        if (next < min) next = min;
        elementData = Copy.part(elementData, 0, elementCount, next);
    }
    private E elementData(int index) {
        if (index < 0 || index >= elementData.length)
            Fail.raise(new ArrayIndexOutOfBoundsException("Index " + index + " out of bounds for length " + elementData.length), ""); //@731
        return (E) elementData[index];
    }
    private E cut(int index) {
        E old = (E) elementData[index];
        int j = elementCount - index - 1;
        if (j > 0) System.arraycopy(elementData, index + 1, elementData, index, j);
        elementData[--elementCount] = null;
        modCount++;
        return old;
    }
    public boolean add(E e) {
        modCount++;
        room(elementCount + 1);
        elementData[elementCount++] = e;
        return true;
    }
    public void add(int index, E element) {
        insertElementAt(element, index); //@827
    }
    public boolean addAll(Collection<? extends E> c) {
        return put(elementCount, c.toArray()); //@896
    }
    public boolean addAll(int index, Collection<? extends E> c) {
        if (index < 0 || index > elementCount) Fail.raise(new ArrayIndexOutOfBoundsException(index), ""); //@1033
        return put(index, c.toArray()); //@1035
    }
    private boolean put(int index, Object[] a) {
        modCount++;
        int n = a.length;
        room(elementCount + n);
        System.arraycopy(elementData, index, elementData, index + n, elementCount - index);
        System.arraycopy(a, 0, elementData, index, n);
        elementCount += n;
        return n > 0;
    }
    public void addElement(E obj) {
        modCount++;
        room(elementCount + 1);
        elementData[elementCount++] = obj;
    }
    public E get(int index) {
        if (index >= elementCount)
            Fail.raise(new ArrayIndexOutOfBoundsException("Array index out of range: " + index), ""); //@750
        return elementData(index); //@752
    }
    public E elementAt(int index) {
        if (index >= elementCount)
            Fail.raise(new ArrayIndexOutOfBoundsException(index + " >= " + elementCount), ""); //@466
        return elementData(index); //@469
    }
    public int size() {
        return elementCount;
    }
    public boolean isEmpty() {
        return elementCount == 0;
    }
    public E firstElement() {
        if (elementCount == 0) Fail.element(); //@481
        return (E) elementData[0];
    }
    public E lastElement() {
        if (elementCount == 0) Fail.element(); //@495
        return (E) elementData[elementCount - 1];
    }
    public E remove(int index) {
        if (index >= elementCount)
            Fail.raise(new ArrayIndexOutOfBoundsException("Array index out of range: " + index), ""); //@844
        E old = elementData(index); //@845
        return cut(index);
    }
    public boolean remove(Object o) {
        return removeElement(o);
    }
    public boolean removeElement(Object obj) {
        modCount++; // also the JDK, for something that is not there
        int i = indexOf(obj);
        if (i < 0) return false;
        removeElementAt(i);
        return true;
    }
    protected void removeRange(int from, int to) {
        if (from > to) return;
        modCount++;
        for (; to < elementCount; to++) elementData[from++] = elementData[to];
        shrink(from);
    }
    private void shrink(int count) {
        while (elementCount > count) elementData[--elementCount] = null;
    }
    // Asks for all elements before it removes the first one.
    public boolean removeIf(Predicate<? super E> filter) {
        Objects.requireNonNull(filter);
        return bulk(filter);
    }
    private boolean bulk(Predicate<? super E> filter) {
        int expected = modCount, n = elementCount, count = 0;
        boolean[] gone = new boolean[n];
        for (int i = 0; i < n; i++)
            if (filter.test((E) elementData[i])) gone[i] = true;
            else count++;
        if (modCount != expected) Fail.changed();
        if (count == n) return false;
        modCount++;
        int w = 0;
        for (int i = 0; i < n; i++)
            if (!gone[i]) elementData[w++] = elementData[i];
        shrink(count);
        return true;
    }
    public boolean removeAll(Collection<?> c) {
        Objects.requireNonNull(c);
        return bulk(e -> c.contains(e));
    }
    public boolean retainAll(Collection<?> c) {
        Objects.requireNonNull(c);
        return bulk(e -> !c.contains(e));
    }
    public void removeElementAt(int index) {
        if (index >= elementCount)
            Fail.raise(new ArrayIndexOutOfBoundsException(index + " >= " + elementCount), ""); //@549
        if (index < 0)
            Fail.raise(new ArrayIndexOutOfBoundsException("Array index out of range: " + index), ""); //@553
        cut(index);
    }
    public void removeAllElements() {
        modCount++;
        for (int i = 0; i < elementCount; i++) elementData[i] = null;
        elementCount = 0;
    }
    public void insertElementAt(E obj, int index) {
        if (index > elementCount)
            Fail.raise(new ArrayIndexOutOfBoundsException(index + " > " + elementCount), ""); //@589
        modCount++;
        room(elementCount + 1);
        System.arraycopy(elementData, index, elementData, index + 1, elementCount - index); //@597
        elementData[index] = obj;
        elementCount++;
    }
    public void setElementAt(E obj, int index) {
        if (index >= elementCount)
            Fail.raise(new ArrayIndexOutOfBoundsException(index + " >= " + elementCount), ""); //@522
        if (index < 0)
            Fail.raise(new ArrayIndexOutOfBoundsException("Index " + index + " out of bounds for length " + elementData.length), ""); //@525
        elementData[index] = obj;
    }
    public E set(int index, E element) {
        if (index >= elementCount)
            Fail.raise(new ArrayIndexOutOfBoundsException("Array index out of range: " + index), ""); //@768
        E old = elementData(index); //@770
        elementData[index] = element;
        return old;
    }
    public int indexOf(Object o) {
        return indexOf(o, 0);
    }
    public int indexOf(Object o, int index) {
        if (index < 0)
            Fail.raise(new ArrayIndexOutOfBoundsException("Index " + index + " out of bounds for length " + elementCount), ""); //@400
        for (int i = index; i < elementCount; i++)
            if (o == null ? elementData[i] == null : o.equals(elementData[i])) return i;
        return -1;
    }
    public int lastIndexOf(Object o) {
        return lastIndexOf(o, elementCount - 1);
    }
    public int lastIndexOf(Object o, int index) {
        if (index >= elementCount)
            Fail.raise(new IndexOutOfBoundsException(index + " >= " + elementCount), ""); //@439
        for (int i = index; i >= 0; i--)
            if (o == null ? elementData[i] == null : o.equals(elementData[i])) return i;
        return -1;
    }
    public boolean contains(Object o) {
        return indexOf(o, 0) >= 0;
    }
    public void clear() {
        removeAllElements();
    }
    public int capacity() {
        return elementData.length;
    }
    public void ensureCapacity(int minCapacity) {
        if (minCapacity <= 0) return;
        modCount++;
        room(minCapacity);
    }
    public void trimToSize() {
        modCount++;
        elementData = Copy.part(elementData, 0, elementCount, elementCount);
    }
    public void setSize(int newSize) {
        modCount++;
        room(newSize);
        for (int i = newSize; i < elementCount; i++) elementData[i] = null; //@284
        elementCount = newSize;
    }
    public void copyInto(Object[] anArray) {
        System.arraycopy(elementData, 0, anArray, 0, elementCount); //@205
    }
    public Enumeration<E> elements() {
        return new Vector.Elements<E>(this);
    }
    public Object[] toArray() {
        return Copy.part(elementData, 0, elementCount, elementCount);
    }
    public <T> T[] toArray(T[] a) {
        if (a.length < elementCount) //@716
            return (T[]) Arrays.copyOf(elementData, elementCount, a.getClass()); //@717
        System.arraycopy(elementData, 0, a, 0, elementCount);
        if (a.length > elementCount) a[elementCount] = null;
        return a;
    }
    public Object clone() {
        Vector<E> v = Mem.number(this) == Mem.number(new Stack<Object>()) ? new Stack<E>() : new Vector<E>(0);
        if (Mem.number(this) != Mem.number(v)) Fail.later("clone() of a class below Vector");
        v.elementData = Copy.part(elementData, 0, elementCount, elementCount);
        v.elementCount = elementCount;
        v.capacityIncrement = capacityIncrement;
        return v;
    }
    Source source() {
        return new ListElements<E>(this);
    }
    private static class ListElements<E> extends Source.Indexed {
        final Vector<E> list;

        ListElements(Vector<E> list) {
            this.list = list;
        }
        Object[] array() {
            return list.elementData;
        }
        int start() {
            return 0;
        }
        int end() {
            return list.elementCount;
        }
        int changes() {
            return list.modCount;
        }
    }
    public Iterator<E> iterator() {
        return new Vector.Itr<E>(this, 0);
    }
    public ListIterator<E> listIterator() {
        return new Vector.ListItr<E>(this, 0);
    }
    public ListIterator<E> listIterator(int index) {
        if (index < 0 || index > elementCount) throw new IndexOutOfBoundsException("Index: " + index);
        return new Vector.ListItr<E>(this, index);
    }
    public void forEach(Consumer<? super E> action) {
        Objects.requireNonNull(action); //@1354
        int expected = modCount;
        int n = elementCount;
        Object[] a = elementData;
        for (int i = 0; modCount == expected && i < n; i++) action.accept((E) a[i]);
        if (modCount != expected) Fail.changed(); //@1361
    }
    public void sort(Comparator<? super E> c) {
        int expected = modCount;
        Arrays.sort((E[]) elementData, 0, elementCount, c); //@1385
        if (modCount != expected) Fail.changed(); //@1387
        modCount++;
    }

    private static class Elements<E> implements Enumeration<E> {
        private final Vector<E> v;
        private int next;

        Elements(Vector<E> v) {
            this.v = v;
        }
        public boolean hasMoreElements() {
            return next < v.elementCount;
        }
        public E nextElement() {
            if (next >= v.elementCount)
                Fail.raise(new NoSuchElementException("Vector Enumeration"), "java.util.Vector$1.nextElement(Vector.java:344)");
            return (E) v.elementData[next++];
        }
    }
    static class Rest<E> implements Iterator<E> {
        private final Enumeration<E> from;

        Rest(Enumeration<E> e) {
            from = e;
        }
        public boolean hasNext() {
            return from.hasMoreElements();
        }
        public E next() {
            return from.nextElement();
        }
    }
    private static class Itr<E> implements Iterator<E> {
        final Vector<E> v;
        int cursor, lastRet = -1, expected;

        Itr(Vector<E> v, int i) {
            this.v = v;
            cursor = i;
            expected = v.modCount;
        }
        public boolean hasNext() {
            return cursor != v.elementCount;
        }
        public void forEachRemaining(Consumer<? super E> action) {
            Objects.requireNonNull(action);
            int n = v.elementCount;
            if (cursor >= n) return;
            while (cursor < n && v.modCount == expected) action.accept(next());
            checkForComodification();
        }
        final void checkForComodification() {
            if (v.modCount != expected) Fail.changed(); //@1292
        }
        public E next() {
            checkForComodification(); //@1248
            if (cursor >= v.elementCount) Fail.element(); //@1251
            int i = cursor;
            lastRet = i;
            cursor = i + 1;
            return (E) v.elementData[i];
        }
        public void remove() {
            if (lastRet < 0) Fail.state(); //@1259
            checkForComodification(); //@1261
            v.remove(lastRet);
            cursor = lastRet;
            lastRet = -1;
            expected = v.modCount;
        }
    }

    private static class ListItr<E> extends Itr<E> implements ListIterator<E> {
        ListItr(Vector<E> v, int i) {
            super(v, i);
        }
        public boolean hasPrevious() {
            return cursor != 0;
        }
        public int nextIndex() {
            return cursor;
        }
        public int previousIndex() {
            return cursor - 1;
        }
        public E previous() {
            checkForComodification();
            if (cursor == 0) Fail.element();
            lastRet = --cursor;
            return (E) v.elementData[cursor];
        }
        public void set(E e) {
            if (lastRet < 0) Fail.state();
            checkForComodification();
            v.set(lastRet, e);
        }
        public void add(E e) {
            checkForComodification();
            int i = cursor;
            v.add(i, e);
            cursor = i + 1;
            lastRet = -1;
            expected = v.modCount;
        }
    }
}
