import java.util.*;

/** Written by tools/compare/overrides.py. */
class Overrides {
    static boolean on;
    static void log(String s) { if (on) System.out.print(s); }
    static class OwnArrayList<E> extends ArrayList<E> {
        int count() { return modCount; }
        public int size() { log("size "); return super.size(); }
        public boolean isEmpty() { log("isEmpty "); return super.isEmpty(); }
        public boolean contains(Object o) { log("containsO "); return super.contains(o); }
        public Iterator<E> iterator() { log("iterator "); return super.iterator(); }
        public Object[] toArray() { log("toArray "); return super.toArray(); }
        public <T> T[] toArray(T[] a) { log("toArrayT "); return super.toArray(a); }
        public boolean add(E e) { log("addE "); return super.add(e); }
        public boolean remove(Object o) { log("removeO "); return super.remove(o); }
        public boolean containsAll(Collection<?> c) { log("containsAllC "); return super.containsAll(c); }
        public boolean addAll(Collection<? extends E> c) { log("addAllC "); return super.addAll(c); }
        public boolean removeAll(Collection<?> c) { log("removeAllC "); return super.removeAll(c); }
        public boolean retainAll(Collection<?> c) { log("retainAllC "); return super.retainAll(c); }
        public void clear() { log("clear "); super.clear(); }
        public String toString() { log("toString "); return super.toString(); }
        public E get(int i) { log("geti "); return super.get(i); }
        public E set(int i, E e) { log("setiE "); return super.set(i, e); }
        public void add(int i, E e) { log("addiE "); super.add(i, e); }
        public E remove(int i) { log("removei "); return super.remove(i); }
        public int indexOf(Object o) { log("indexOfO "); return super.indexOf(o); }
        public int lastIndexOf(Object o) { log("lastIndexOfO "); return super.lastIndexOf(o); }
        public boolean addAll(int i, Collection<? extends E> c) { log("addAlliC "); return super.addAll(i, c); }
        public ListIterator<E> listIterator() { log("listIterator "); return super.listIterator(); }
        public ListIterator<E> listIterator(int i) { log("listIteratori "); return super.listIterator(i); }
        public List<E> subList(int a, int b) { log("subListii "); return super.subList(a, b); }
        public boolean equals(Object o) { log("equalsO "); return super.equals(o); }
        public int hashCode() { log("hashCode "); return super.hashCode(); }
        public void sort(Comparator<? super E> c) { log("sortC "); super.sort(c); }
        public void addFirst(E e) { log("addFirstE "); super.addFirst(e); }
        public void addLast(E e) { log("addLastE "); super.addLast(e); }
        public E getFirst() { log("getFirst "); return super.getFirst(); }
        public E getLast() { log("getLast "); return super.getLast(); }
        public E removeFirst() { log("removeFirst "); return super.removeFirst(); }
        public E removeLast() { log("removeLast "); return super.removeLast(); }
        public void ensureCapacity(int n) { log("ensureCapacityi "); super.ensureCapacity(n); }
        public void trimToSize() { log("trimToSize "); super.trimToSize(); }
        protected void removeRange(int a, int b) { log("removeRangeii "); super.removeRange(a, b); }
    }
    static class OwnLinkedList<E> extends LinkedList<E> {
        int count() { return modCount; }
        public int size() { log("size "); return super.size(); }
        public boolean isEmpty() { log("isEmpty "); return super.isEmpty(); }
        public boolean contains(Object o) { log("containsO "); return super.contains(o); }
        public Iterator<E> iterator() { log("iterator "); return super.iterator(); }
        public Object[] toArray() { log("toArray "); return super.toArray(); }
        public <T> T[] toArray(T[] a) { log("toArrayT "); return super.toArray(a); }
        public boolean add(E e) { log("addE "); return super.add(e); }
        public boolean remove(Object o) { log("removeO "); return super.remove(o); }
        public boolean containsAll(Collection<?> c) { log("containsAllC "); return super.containsAll(c); }
        public boolean addAll(Collection<? extends E> c) { log("addAllC "); return super.addAll(c); }
        public boolean removeAll(Collection<?> c) { log("removeAllC "); return super.removeAll(c); }
        public boolean retainAll(Collection<?> c) { log("retainAllC "); return super.retainAll(c); }
        public void clear() { log("clear "); super.clear(); }
        public String toString() { log("toString "); return super.toString(); }
        public E get(int i) { log("geti "); return super.get(i); }
        public E set(int i, E e) { log("setiE "); return super.set(i, e); }
        public void add(int i, E e) { log("addiE "); super.add(i, e); }
        public E remove(int i) { log("removei "); return super.remove(i); }
        public int indexOf(Object o) { log("indexOfO "); return super.indexOf(o); }
        public int lastIndexOf(Object o) { log("lastIndexOfO "); return super.lastIndexOf(o); }
        public boolean addAll(int i, Collection<? extends E> c) { log("addAlliC "); return super.addAll(i, c); }
        public ListIterator<E> listIterator() { log("listIterator "); return super.listIterator(); }
        public ListIterator<E> listIterator(int i) { log("listIteratori "); return super.listIterator(i); }
        public List<E> subList(int a, int b) { log("subListii "); return super.subList(a, b); }
        public boolean equals(Object o) { log("equalsO "); return super.equals(o); }
        public int hashCode() { log("hashCode "); return super.hashCode(); }
        public void sort(Comparator<? super E> c) { log("sortC "); super.sort(c); }
        public void addFirst(E e) { log("addFirstE "); super.addFirst(e); }
        public void addLast(E e) { log("addLastE "); super.addLast(e); }
        public E getFirst() { log("getFirst "); return super.getFirst(); }
        public E getLast() { log("getLast "); return super.getLast(); }
        public E removeFirst() { log("removeFirst "); return super.removeFirst(); }
        public E removeLast() { log("removeLast "); return super.removeLast(); }
        public boolean offer(E e) { log("offerE "); return super.offer(e); }
        public E remove() { log("remove "); return super.remove(); }
        public E poll() { log("poll "); return super.poll(); }
        public E element() { log("element "); return super.element(); }
        public E peek() { log("peek "); return super.peek(); }
        public boolean offerFirst(E e) { log("offerFirstE "); return super.offerFirst(e); }
        public boolean offerLast(E e) { log("offerLastE "); return super.offerLast(e); }
        public E pollFirst() { log("pollFirst "); return super.pollFirst(); }
        public E pollLast() { log("pollLast "); return super.pollLast(); }
        public E peekFirst() { log("peekFirst "); return super.peekFirst(); }
        public E peekLast() { log("peekLast "); return super.peekLast(); }
        public void push(E e) { log("pushE "); super.push(e); }
        public E pop() { log("pop "); return super.pop(); }
        public boolean removeFirstOccurrence(Object o) { log("removeFirstOccurrenceO "); return super.removeFirstOccurrence(o); }
        public boolean removeLastOccurrence(Object o) { log("removeLastOccurrenceO "); return super.removeLastOccurrence(o); }
        public Iterator<E> descendingIterator() { log("descendingIterator "); return super.descendingIterator(); }
        protected void removeRange(int a, int b) { log("removeRangeii "); super.removeRange(a, b); }
    }
    static class OwnList<E> extends AbstractList<E> {
        final Object[] in = new Object[40]; int n;
    public int size() { log("size "); return n; }
    @SuppressWarnings("unchecked") public E get(int i) { log("get" + i + " "); return (E) in[i]; }
    @SuppressWarnings("unchecked") public E set(int i, E e) { log("set" + i + " "); E old = (E) in[i]; in[i] = e; return old; }
    public void add(int i, E e) { log("add" + i + " "); for (int k = n++; k > i; k--) in[k] = in[k - 1]; in[i] = e; modCount++; }
    @SuppressWarnings("unchecked") public E remove(int i) { log("remove" + i + " "); E old = (E) in[i]; n--; for (int k = i; k < n; k++) in[k] = in[k + 1]; modCount++; return old; }
        int count() { return modCount; }
        public boolean isEmpty() { log("isEmpty "); return super.isEmpty(); }
        public boolean contains(Object o) { log("containsO "); return super.contains(o); }
        public Iterator<E> iterator() { log("iterator "); return super.iterator(); }
        public Object[] toArray() { log("toArray "); return super.toArray(); }
        public <T> T[] toArray(T[] a) { log("toArrayT "); return super.toArray(a); }
        public boolean add(E e) { log("addE "); return super.add(e); }
        public boolean remove(Object o) { log("removeO "); return super.remove(o); }
        public boolean containsAll(Collection<?> c) { log("containsAllC "); return super.containsAll(c); }
        public boolean addAll(Collection<? extends E> c) { log("addAllC "); return super.addAll(c); }
        public boolean removeAll(Collection<?> c) { log("removeAllC "); return super.removeAll(c); }
        public boolean retainAll(Collection<?> c) { log("retainAllC "); return super.retainAll(c); }
        public void clear() { log("clear "); super.clear(); }
        public String toString() { log("toString "); return super.toString(); }
        public int indexOf(Object o) { log("indexOfO "); return super.indexOf(o); }
        public int lastIndexOf(Object o) { log("lastIndexOfO "); return super.lastIndexOf(o); }
        public boolean addAll(int i, Collection<? extends E> c) { log("addAlliC "); return super.addAll(i, c); }
        public ListIterator<E> listIterator() { log("listIterator "); return super.listIterator(); }
        public ListIterator<E> listIterator(int i) { log("listIteratori "); return super.listIterator(i); }
        public List<E> subList(int a, int b) { log("subListii "); return super.subList(a, b); }
        public boolean equals(Object o) { log("equalsO "); return super.equals(o); }
        public int hashCode() { log("hashCode "); return super.hashCode(); }
        public void sort(Comparator<? super E> c) { log("sortC "); super.sort(c); }
        public void addFirst(E e) { log("addFirstE "); super.addFirst(e); }
        public void addLast(E e) { log("addLastE "); super.addLast(e); }
        public E getFirst() { log("getFirst "); return super.getFirst(); }
        public E getLast() { log("getLast "); return super.getLast(); }
        public E removeFirst() { log("removeFirst "); return super.removeFirst(); }
        public E removeLast() { log("removeLast "); return super.removeLast(); }
        protected void removeRange(int a, int b) { log("removeRangeii "); super.removeRange(a, b); }
    }
    static class OwnCollection<E> extends AbstractCollection<E> {
        final ArrayList<E> in = new ArrayList<>(); int modCount;
    public int size() { log("size "); return in.size(); }
    public Iterator<E> iterator() { log("iterator "); return in.iterator(); }
    public boolean add(E e) { log("add "); return in.add(e); }
        int count() { return modCount; }
        public boolean isEmpty() { log("isEmpty "); return super.isEmpty(); }
        public boolean contains(Object o) { log("containsO "); return super.contains(o); }
        public Object[] toArray() { log("toArray "); return super.toArray(); }
        public <T> T[] toArray(T[] a) { log("toArrayT "); return super.toArray(a); }
        public boolean remove(Object o) { log("removeO "); return super.remove(o); }
        public boolean containsAll(Collection<?> c) { log("containsAllC "); return super.containsAll(c); }
        public boolean addAll(Collection<? extends E> c) { log("addAllC "); return super.addAll(c); }
        public boolean removeAll(Collection<?> c) { log("removeAllC "); return super.removeAll(c); }
        public boolean retainAll(Collection<?> c) { log("retainAllC "); return super.retainAll(c); }
        public void clear() { log("clear "); super.clear(); }
        public String toString() { log("toString "); return super.toString(); }
    }
    static class OwnSequence<E> extends AbstractSequentialList<E> {
        final LinkedList<E> in = new LinkedList<>();
    public int size() { log("size "); return in.size(); }
    public ListIterator<E> listIterator(int i) { log("listIterator" + i + " "); return in.listIterator(i); }
        int count() { return modCount; }
        public boolean isEmpty() { log("isEmpty "); return super.isEmpty(); }
        public boolean contains(Object o) { log("containsO "); return super.contains(o); }
        public Iterator<E> iterator() { log("iterator "); return super.iterator(); }
        public Object[] toArray() { log("toArray "); return super.toArray(); }
        public <T> T[] toArray(T[] a) { log("toArrayT "); return super.toArray(a); }
        public boolean add(E e) { log("addE "); return super.add(e); }
        public boolean remove(Object o) { log("removeO "); return super.remove(o); }
        public boolean containsAll(Collection<?> c) { log("containsAllC "); return super.containsAll(c); }
        public boolean addAll(Collection<? extends E> c) { log("addAllC "); return super.addAll(c); }
        public boolean removeAll(Collection<?> c) { log("removeAllC "); return super.removeAll(c); }
        public boolean retainAll(Collection<?> c) { log("retainAllC "); return super.retainAll(c); }
        public void clear() { log("clear "); super.clear(); }
        public String toString() { log("toString "); return super.toString(); }
        public E get(int i) { log("geti "); return super.get(i); }
        public E set(int i, E e) { log("setiE "); return super.set(i, e); }
        public void add(int i, E e) { log("addiE "); super.add(i, e); }
        public E remove(int i) { log("removei "); return super.remove(i); }
        public int indexOf(Object o) { log("indexOfO "); return super.indexOf(o); }
        public int lastIndexOf(Object o) { log("lastIndexOfO "); return super.lastIndexOf(o); }
        public boolean addAll(int i, Collection<? extends E> c) { log("addAlliC "); return super.addAll(i, c); }
        public ListIterator<E> listIterator() { log("listIterator "); return super.listIterator(); }
        public List<E> subList(int a, int b) { log("subListii "); return super.subList(a, b); }
        public boolean equals(Object o) { log("equalsO "); return super.equals(o); }
        public int hashCode() { log("hashCode "); return super.hashCode(); }
        public void sort(Comparator<? super E> c) { log("sortC "); super.sort(c); }
        public void addFirst(E e) { log("addFirstE "); super.addFirst(e); }
        public void addLast(E e) { log("addLastE "); super.addLast(e); }
        public E getFirst() { log("getFirst "); return super.getFirst(); }
        public E getLast() { log("getLast "); return super.getLast(); }
        public E removeFirst() { log("removeFirst "); return super.removeFirst(); }
        public E removeLast() { log("removeLast "); return super.removeLast(); }
        protected void removeRange(int a, int b) { log("removeRangeii "); super.removeRange(a, b); }
    }
    static int walk(Iterator<?> i) { int s = 0; while (i.hasNext()) s = s * 7 + i.next().hashCode(); return s; }
    static int loop(Iterable<?> i) { int s = 0; for (Object o : i) s = s * 7 + o.hashCode(); return s; }
    static int clear(Collection<Integer> l) { l.clear(); return 0; }
    static int add(List<Integer> l) { l.add(1, 42); return 0; }
    static int first(List<Integer> l) { l.addFirst(42); return 0; }
    static int last(List<Integer> l) { l.addLast(42); return 0; }
    static int push(Deque<Integer> l) { l.push(42); return 0; }
    static int sort(List<Integer> l, Comparator<Integer> c) { l.sort(c); return 0; }
    static int sorted(List<Integer> l) { Collections.sort(l); return 0; }
    static int reverse(List<Integer> l) { Collections.reverse(l); return 0; }
    static int swap(List<Integer> l) { Collections.swap(l, 0, 3); return 0; }
    static int fill(List<Integer> l) { Collections.fill(l, 6); return 0; }
    static int rotate(List<Integer> l) { Collections.rotate(l, 2); return 0; }
    static int removeAll(List<Integer> l) { for (Iterator<Integer> i = l.iterator(); i.hasNext(); ) { i.next(); i.remove(); } return l.size(); }
    static int change(Iterator<Integer> i) { int s = 0; while (i.hasNext()) if (i.next() % 2 == 0) { i.remove(); s++; } return s; }
    static int edit(ListIterator<Integer> i) {
        while (i.hasNext()) { int x = i.next(); if (x == 2) i.add(22); if (x == 3) i.set(33); if (x == 4) i.remove(); }
        while (i.hasPrevious()) { int x = i.previous(); if (x == 22) i.remove(); if (x == 1) i.add(11); }
        return i.nextIndex();
    }
    static void testOwnArrayList(int k) {
        OwnArrayList<Integer> l = new OwnArrayList<>();
        on = false;
        for (int i = 1; i <= 5; i++) l.add(i);
        on = true;
        int before = l.count();
        Object r = switch (k) {
            case 0 -> l.size();
            case 1 -> l.isEmpty();
            case 2 -> l.contains(3);
            case 3 -> l.contains(99);
            case 4 -> walk(l.iterator());
            case 5 -> l.toArray().length;
            case 6 -> l.toArray(new Object[0]).length;
            case 7 -> l.toArray(new Object[9]).length;
            case 8 -> l.add(3);
            case 9 -> l.remove((Object) 3);
            case 10 -> l.remove((Object) 99);
            case 11 -> l.containsAll(List.of(1, 2));
            case 12 -> l.addAll(List.of(7, 8));
            case 13 -> l.addAll(List.of());
            case 14 -> l.removeAll(List.of(1, 9));
            case 15 -> l.removeAll(List.of(50));
            case 16 -> l.retainAll(List.of(1, 2));
            case 17 -> l.retainAll(List.of(1, 2, 3, 4, 5));
            case 18 -> clear(l);
            case 19 -> l.toString();
            case 20 -> l.get(2);
            case 21 -> l.set(1, 7);
            case 22 -> add(l);
            case 23 -> l.remove(1);
            case 24 -> l.indexOf(3);
            case 25 -> l.indexOf(99);
            case 26 -> l.lastIndexOf(3);
            case 27 -> l.lastIndexOf(99);
            case 28 -> l.addAll(1, List.of(7, 8));
            case 29 -> l.addAll(1, List.of());
            case 30 -> walk(l.listIterator());
            case 31 -> walk(l.listIterator(2));
            case 32 -> l.subList(1, 3);
            case 33 -> l.equals(List.of(1, 2, 3, 4, 5));
            case 34 -> l.equals(List.of(1, 2));
            case 35 -> l.equals(null);
            case 36 -> l.hashCode();
            case 37 -> sort(l, null);
            case 38 -> sort(l, Collections.reverseOrder());
            case 39 -> first(l);
            case 40 -> last(l);
            case 41 -> l.getFirst();
            case 42 -> l.getLast();
            case 43 -> l.removeFirst();
            case 44 -> l.removeLast();
            case 45 -> change(l.iterator());
            case 46 -> edit(l.listIterator());
            case 47 -> clear(l.subList(1, 3));
            case 48 -> l.subList(1, 4).remove(1);
            case 49 -> add(l.subList(1, 4));
            case 50 -> l.subList(1, 4).addAll(List.of(6, 6));
            case 51 -> l.subList(1, 4).indexOf(3);
            case 52 -> l.subList(0, 4).set(1, 9);
            case 53 -> l.subList(1, 4).subList(1, 2).get(0);
            case 54 -> l.subList(1, 4).equals(List.of(2, 3, 4));
            case 55 -> l.subList(1, 4).contains(4);
            case 56 -> sort(l.subList(1, 4), Collections.reverseOrder());
            case 57 -> l.subList(1, 4).toArray().length;
            case 58 -> l.reversed().get(1);
            case 59 -> l.reversed().toString();
            case 60 -> walk(l.reversed().iterator());
            case 61 -> l.reversed().add(5);
            case 62 -> l.reversed().remove(0);
            case 63 -> l.reversed().indexOf(2);
            case 64 -> sorted(l);
            case 65 -> Collections.max(l);
            case 66 -> Collections.min(l);
            case 67 -> reverse(l);
            case 68 -> swap(l);
            case 69 -> fill(l);
            case 70 -> Collections.frequency(l, 3);
            case 71 -> Collections.addAll(l, 8, 9);
            case 72 -> Collections.binarySearch(l, 4);
            case 73 -> Collections.unmodifiableList(l).toString();
            case 74 -> Collections.unmodifiableList(l).get(1);
            case 75 -> new ArrayList<>(l).size();
            case 76 -> new LinkedList<>(l).size();
            case 77 -> List.copyOf(l).size();
            case 78 -> loop(l);
            case 79 -> String.valueOf(l).length();
            case 80 -> removeAll(l);
            case 81 -> l.removeLast();
            case 82 -> rotate(l);
            case 83 -> l.equals(l);
            case 84 -> new ArrayList<Integer>().addAll(l);
            default -> 0;
        };
        on = false;
        System.out.println("OwnArrayList " + k + " = " + r + " " + (l.count() - before) + " " + l);
    }
    static void testOwnLinkedList(int k) {
        OwnLinkedList<Integer> l = new OwnLinkedList<>();
        on = false;
        for (int i = 1; i <= 5; i++) l.add(i);
        on = true;
        int before = l.count();
        Object r = switch (k) {
            case 0 -> l.size();
            case 1 -> l.isEmpty();
            case 2 -> l.contains(3);
            case 3 -> l.contains(99);
            case 4 -> walk(l.iterator());
            case 5 -> l.toArray().length;
            case 6 -> l.toArray(new Object[0]).length;
            case 7 -> l.toArray(new Object[9]).length;
            case 8 -> l.add(3);
            case 9 -> l.remove((Object) 3);
            case 10 -> l.remove((Object) 99);
            case 11 -> l.containsAll(List.of(1, 2));
            case 12 -> l.addAll(List.of(7, 8));
            case 13 -> l.addAll(List.of());
            case 14 -> l.removeAll(List.of(1, 9));
            case 15 -> l.removeAll(List.of(50));
            case 16 -> l.retainAll(List.of(1, 2));
            case 17 -> l.retainAll(List.of(1, 2, 3, 4, 5));
            case 18 -> clear(l);
            case 19 -> l.toString();
            case 20 -> l.get(2);
            case 21 -> l.set(1, 7);
            case 22 -> add(l);
            case 23 -> l.remove(1);
            case 24 -> l.indexOf(3);
            case 25 -> l.indexOf(99);
            case 26 -> l.lastIndexOf(3);
            case 27 -> l.lastIndexOf(99);
            case 28 -> l.addAll(1, List.of(7, 8));
            case 29 -> l.addAll(1, List.of());
            case 30 -> walk(l.listIterator());
            case 31 -> walk(l.listIterator(2));
            case 32 -> l.subList(1, 3);
            case 33 -> l.equals(List.of(1, 2, 3, 4, 5));
            case 34 -> l.equals(List.of(1, 2));
            case 35 -> l.equals(null);
            case 36 -> l.hashCode();
            case 37 -> sort(l, null);
            case 38 -> sort(l, Collections.reverseOrder());
            case 39 -> first(l);
            case 40 -> last(l);
            case 41 -> l.getFirst();
            case 42 -> l.getLast();
            case 43 -> l.removeFirst();
            case 44 -> l.removeLast();
            case 45 -> change(l.iterator());
            case 46 -> edit(l.listIterator());
            case 47 -> clear(l.subList(1, 3));
            case 48 -> l.subList(1, 4).remove(1);
            case 49 -> add(l.subList(1, 4));
            case 50 -> l.subList(1, 4).addAll(List.of(6, 6));
            case 51 -> l.subList(1, 4).indexOf(3);
            case 52 -> l.subList(0, 4).set(1, 9);
            case 53 -> l.subList(1, 4).subList(1, 2).get(0);
            case 54 -> l.subList(1, 4).equals(List.of(2, 3, 4));
            case 55 -> l.subList(1, 4).contains(4);
            case 56 -> sort(l.subList(1, 4), Collections.reverseOrder());
            case 57 -> l.subList(1, 4).toArray().length;
            case 58 -> sorted(l);
            case 59 -> Collections.max(l);
            case 60 -> Collections.min(l);
            case 61 -> reverse(l);
            case 62 -> swap(l);
            case 63 -> fill(l);
            case 64 -> Collections.frequency(l, 3);
            case 65 -> Collections.addAll(l, 8, 9);
            case 66 -> Collections.binarySearch(l, 4);
            case 67 -> Collections.unmodifiableList(l).toString();
            case 68 -> Collections.unmodifiableList(l).get(1);
            case 69 -> new ArrayList<>(l).size();
            case 70 -> new LinkedList<>(l).size();
            case 71 -> List.copyOf(l).size();
            case 72 -> loop(l);
            case 73 -> String.valueOf(l).length();
            case 74 -> removeAll(l);
            case 75 -> l.removeLast();
            case 76 -> rotate(l);
            case 77 -> l.equals(l);
            case 78 -> l.offer(4);
            case 79 -> l.remove();
            case 80 -> l.poll();
            case 81 -> l.element();
            case 82 -> l.peek();
            case 83 -> l.offerFirst(1);
            case 84 -> l.offerLast(2);
            case 85 -> l.pollFirst();
            case 86 -> l.pollLast();
            case 87 -> l.peekFirst();
            case 88 -> l.peekLast();
            case 89 -> push(l);
            case 90 -> l.pop();
            case 91 -> l.removeFirstOccurrence(3);
            case 92 -> l.removeLastOccurrence(3);
            case 93 -> walk(l.descendingIterator());
            default -> 0;
        };
        on = false;
        System.out.println("OwnLinkedList " + k + " = " + r + " " + (l.count() - before) + " " + l);
    }
    static void testOwnList(int k) {
        OwnList<Integer> l = new OwnList<>();
        on = false;
        for (int i = 1; i <= 5; i++) l.add(i);
        on = true;
        int before = l.count();
        Object r = switch (k) {
            case 0 -> l.size();
            case 1 -> l.isEmpty();
            case 2 -> l.contains(3);
            case 3 -> l.contains(99);
            case 4 -> walk(l.iterator());
            case 5 -> l.toArray().length;
            case 6 -> l.toArray(new Object[0]).length;
            case 7 -> l.toArray(new Object[9]).length;
            case 8 -> l.add(3);
            case 9 -> l.remove((Object) 3);
            case 10 -> l.remove((Object) 99);
            case 11 -> l.containsAll(List.of(1, 2));
            case 12 -> l.addAll(List.of(7, 8));
            case 13 -> l.addAll(List.of());
            case 14 -> l.removeAll(List.of(1, 9));
            case 15 -> l.removeAll(List.of(50));
            case 16 -> l.retainAll(List.of(1, 2));
            case 17 -> l.retainAll(List.of(1, 2, 3, 4, 5));
            case 18 -> clear(l);
            case 19 -> l.toString();
            case 20 -> l.get(2);
            case 21 -> l.set(1, 7);
            case 22 -> add(l);
            case 23 -> l.remove(1);
            case 24 -> l.indexOf(3);
            case 25 -> l.indexOf(99);
            case 26 -> l.lastIndexOf(3);
            case 27 -> l.lastIndexOf(99);
            case 28 -> l.addAll(1, List.of(7, 8));
            case 29 -> l.addAll(1, List.of());
            case 30 -> walk(l.listIterator());
            case 31 -> walk(l.listIterator(2));
            case 32 -> l.subList(1, 3);
            case 33 -> l.equals(List.of(1, 2, 3, 4, 5));
            case 34 -> l.equals(List.of(1, 2));
            case 35 -> l.equals(null);
            case 36 -> l.hashCode();
            case 37 -> sort(l, null);
            case 38 -> sort(l, Collections.reverseOrder());
            case 39 -> first(l);
            case 40 -> last(l);
            case 41 -> l.getFirst();
            case 42 -> l.getLast();
            case 43 -> l.removeFirst();
            case 44 -> l.removeLast();
            case 45 -> change(l.iterator());
            case 46 -> edit(l.listIterator());
            case 47 -> clear(l.subList(1, 3));
            case 48 -> l.subList(1, 4).remove(1);
            case 49 -> add(l.subList(1, 4));
            case 50 -> l.subList(1, 4).addAll(List.of(6, 6));
            case 51 -> l.subList(1, 4).indexOf(3);
            case 52 -> l.subList(0, 4).set(1, 9);
            case 53 -> l.subList(1, 4).subList(1, 2).get(0);
            case 54 -> l.subList(1, 4).equals(List.of(2, 3, 4));
            case 55 -> l.subList(1, 4).contains(4);
            case 56 -> sort(l.subList(1, 4), Collections.reverseOrder());
            case 57 -> l.subList(1, 4).toArray().length;
            case 58 -> l.reversed().get(1);
            case 59 -> l.reversed().toString();
            case 60 -> walk(l.reversed().iterator());
            case 61 -> l.reversed().add(5);
            case 62 -> l.reversed().remove(0);
            case 63 -> l.reversed().indexOf(2);
            case 64 -> sorted(l);
            case 65 -> Collections.max(l);
            case 66 -> Collections.min(l);
            case 67 -> reverse(l);
            case 68 -> swap(l);
            case 69 -> fill(l);
            case 70 -> Collections.frequency(l, 3);
            case 71 -> Collections.addAll(l, 8, 9);
            case 72 -> Collections.binarySearch(l, 4);
            case 73 -> Collections.unmodifiableList(l).toString();
            case 74 -> Collections.unmodifiableList(l).get(1);
            case 75 -> new ArrayList<>(l).size();
            case 76 -> new LinkedList<>(l).size();
            case 77 -> List.copyOf(l).size();
            case 78 -> loop(l);
            case 79 -> String.valueOf(l).length();
            case 80 -> removeAll(l);
            case 81 -> l.removeLast();
            case 82 -> rotate(l);
            case 83 -> l.equals(l);
            default -> 0;
        };
        on = false;
        System.out.println("OwnList " + k + " = " + r + " " + (l.count() - before) + " " + l);
    }
    static void testOwnSequence(int k) {
        OwnSequence<Integer> l = new OwnSequence<>();
        on = false;
        for (int i = 1; i <= 5; i++) l.add(i);
        on = true;
        int before = l.count();
        Object r = switch (k) {
            case 0 -> l.size();
            case 1 -> l.isEmpty();
            case 2 -> l.contains(3);
            case 3 -> l.contains(99);
            case 4 -> walk(l.iterator());
            case 5 -> l.toArray().length;
            case 6 -> l.toArray(new Object[0]).length;
            case 7 -> l.toArray(new Object[9]).length;
            case 8 -> l.add(3);
            case 9 -> l.remove((Object) 3);
            case 10 -> l.remove((Object) 99);
            case 11 -> l.containsAll(List.of(1, 2));
            case 12 -> l.addAll(List.of(7, 8));
            case 13 -> l.addAll(List.of());
            case 14 -> l.removeAll(List.of(1, 9));
            case 15 -> l.removeAll(List.of(50));
            case 16 -> l.retainAll(List.of(1, 2));
            case 17 -> l.retainAll(List.of(1, 2, 3, 4, 5));
            case 18 -> clear(l);
            case 19 -> l.toString();
            case 20 -> l.get(2);
            case 21 -> l.set(1, 7);
            case 22 -> add(l);
            case 23 -> l.remove(1);
            case 24 -> l.indexOf(3);
            case 25 -> l.indexOf(99);
            case 26 -> l.lastIndexOf(3);
            case 27 -> l.lastIndexOf(99);
            case 28 -> l.addAll(1, List.of(7, 8));
            case 29 -> l.addAll(1, List.of());
            case 30 -> walk(l.listIterator());
            case 31 -> walk(l.listIterator(2));
            case 32 -> l.subList(1, 3);
            case 33 -> l.equals(List.of(1, 2, 3, 4, 5));
            case 34 -> l.equals(List.of(1, 2));
            case 35 -> l.equals(null);
            case 36 -> l.hashCode();
            case 37 -> sort(l, null);
            case 38 -> sort(l, Collections.reverseOrder());
            case 39 -> first(l);
            case 40 -> last(l);
            case 41 -> l.getFirst();
            case 42 -> l.getLast();
            case 43 -> l.removeFirst();
            case 44 -> l.removeLast();
            case 45 -> change(l.iterator());
            case 46 -> edit(l.listIterator());
            case 47 -> clear(l.subList(1, 3));
            case 48 -> l.subList(1, 4).remove(1);
            case 49 -> add(l.subList(1, 4));
            case 50 -> l.subList(1, 4).addAll(List.of(6, 6));
            case 51 -> l.subList(1, 4).indexOf(3);
            case 52 -> l.subList(0, 4).set(1, 9);
            case 53 -> l.subList(1, 4).subList(1, 2).get(0);
            case 54 -> l.subList(1, 4).equals(List.of(2, 3, 4));
            case 55 -> l.subList(1, 4).contains(4);
            case 56 -> sort(l.subList(1, 4), Collections.reverseOrder());
            case 57 -> l.subList(1, 4).toArray().length;
            case 58 -> sorted(l);
            case 59 -> Collections.max(l);
            case 60 -> Collections.min(l);
            case 61 -> reverse(l);
            case 62 -> swap(l);
            case 63 -> fill(l);
            case 64 -> Collections.frequency(l, 3);
            case 65 -> Collections.addAll(l, 8, 9);
            case 66 -> Collections.binarySearch(l, 4);
            case 67 -> Collections.unmodifiableList(l).toString();
            case 68 -> Collections.unmodifiableList(l).get(1);
            case 69 -> new ArrayList<>(l).size();
            case 70 -> new LinkedList<>(l).size();
            case 71 -> List.copyOf(l).size();
            case 72 -> loop(l);
            case 73 -> String.valueOf(l).length();
            case 74 -> removeAll(l);
            case 75 -> l.removeLast();
            case 76 -> rotate(l);
            case 77 -> l.equals(l);
            default -> 0;
        };
        on = false;
        System.out.println("OwnSequence " + k + " = " + r + " " + (l.count() - before) + " " + l);
    }
    static void testOwnCollection(int k) {
        OwnCollection<Integer> l = new OwnCollection<>();
        on = false;
        for (int i = 1; i <= 5; i++) l.add(i);
        on = true;
        int before = l.count();
        Object r = switch (k) {
            case 0 -> l.size();
            case 1 -> l.isEmpty();
            case 2 -> l.contains(3);
            case 3 -> l.contains(99);
            case 4 -> walk(l.iterator());
            case 5 -> l.toArray().length;
            case 6 -> l.toArray(new Object[0]).length;
            case 7 -> l.toArray(new Object[9]).length;
            case 8 -> l.add(3);
            case 9 -> l.remove((Object) 3);
            case 10 -> l.remove((Object) 99);
            case 11 -> l.containsAll(List.of(1, 2));
            case 12 -> l.addAll(List.of(7, 8));
            case 13 -> l.addAll(List.of());
            case 14 -> l.removeAll(List.of(1, 9));
            case 15 -> l.removeAll(List.of(50));
            case 16 -> l.retainAll(List.of(1, 2));
            case 17 -> l.retainAll(List.of(1, 2, 3, 4, 5));
            case 18 -> clear(l);
            case 19 -> l.toString();
            default -> 0;
        };
        on = false;
        System.out.println("OwnCollection " + k + " = " + r + " " + (l.count() - before) + " " + l);
    }
    public static void main(String[] args) {
        for (int k = 0; k < 94; k++) {
            testOwnArrayList(k);
            testOwnLinkedList(k);
            testOwnList(k);
            if (k < 20) testOwnCollection(k);
            testOwnSequence(k);
        }
    }
}
