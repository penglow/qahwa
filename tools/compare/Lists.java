import java.util.*;

/**
 * Random operations on all kinds of lists, and on arrays through `Arrays`. None of them fails; tools/compare/ListFailures.java has those. Every
 * call of `equals`, `compareTo` and `compare` counts, too, so that the order of comparisons has to be the same.
 * Prints a sum for each method after every block. Arguments: the seed, the count of operations, and the number of a method, to see what it did.
 */
@SuppressWarnings("unchecked")
class Lists {
    static long state;
    static long[] sums = new long[200];
    static int watch = -1;
    static int method;
    static int next;

    static long random() {
        long z = state += 0x9E3779B97F4A7C15L;
        z = (z ^ z >>> 30) * 0xBF58476D1CE4E5B9L;
        z = (z ^ z >>> 27) * 0x94D049BB133111EBL;
        return z ^ z >>> 31;
    }

    static int random(int n) {
        return (int) ((random() >>> 33) % n);
    }

    static void add(long x) {
        if (method == watch) System.out.println(" -> " + x);
        sums[method] = sums[method] * 31 + x;
    }

    static void add(boolean x) {
        add(x ? 1L : 0L);
    }

    static void add(String s) {
        if (method == watch) System.out.println(" -> " + s);
        sums[method] = sums[method] * 31 + s.hashCode();
    }

    static void add(Item x) {
        add(x == null ? -1L : x.id);
    }

    static void add(Collection<Item> c) {
        add(c.size());
        for (Item x : c) add(x);
    }

    static void add(Object[] a) {
        add(a.length);
        add(a.getClass().getName());
        for (Object x : a) add((Item) x);
    }

    // Equal items have the same key, but another id.
    static class Item implements Comparable<Item> {
        final int key, id = next++;

        Item(int key) {
            this.key = key;
        }

        public int compareTo(Item o) {
            add(id * 100003L + o.id);
            return Integer.compare(key, o.key);
        }

        public boolean equals(Object o) {
            add(id * 100019L + (o instanceof Item ? ((Item) o).id : -1));
            return o instanceof Item && ((Item) o).key == key;
        }

        public int hashCode() {
            return key * 7;
        }

        public String toString() {
            return key + "#" + id;
        }
    }

    static class Last implements Comparator<Item> {
        public int compare(Item a, Item b) {
            add(a.id * 100043L + b.id);
            return (a.key & 15) - (b.key & 15);
        }
    }

    // A list of our own, on which only the least is defined.
    static class Own<E> extends AbstractList<E> {
        Object[] a = new Object[4];
        int n;

        public int size() {
            return n;
        }

        public E get(int i) {
            Objects.checkIndex(i, n);
            return (E) a[i];
        }

        public E set(int i, E x) {
            E old = get(i);
            a[i] = x;
            return old;
        }

        public void add(int i, E x) {
            Objects.checkIndex(i, n + 1);
            if (n == a.length) a = Arrays.copyOf(a, 2 * n);
            System.arraycopy(a, i, a, i + 1, n++ - i);
            a[i] = x;
            modCount++;
        }

        public E remove(int i) {
            E old = get(i);
            System.arraycopy(a, i + 1, a, i, --n - i);
            a[n] = null;
            modCount++;
            return old;
        }
    }

    static class Chain<E> extends AbstractSequentialList<E> {
        final LinkedList<E> in = new LinkedList<>();

        public int size() {
            return in.size();
        }

        public ListIterator<E> listIterator(int i) {
            return in.listIterator(i);
        }
    }

    static final Comparator<Item> LAST = new Last();
    static List<Item>[] lists = new List[12];

    static Item item() {
        // Half of the time one that is probably there.
        List<Item> l = lists[random(lists.length)];
        Item x = l.isEmpty() || random(2) == 0 ? new Item(random(60)) : l.get(random(l.size()));
        return x == null ? new Item(3) : x;
    }

    static Comparator<Item> order() {
        return switch (random(8)) {
            case 0 -> null;
            case 1 -> Comparator.naturalOrder();
            case 2 -> Comparator.reverseOrder();
            case 3 -> LAST.reversed();
            case 4 -> LAST.thenComparing(Comparator.reverseOrder());
            case 5 -> Collections.reverseOrder(LAST);
            case 6 -> Comparator.nullsFirst(LAST);
            default -> LAST;
        };
    }

    static Item[] items(int n) {
        Item[] a = new Item[n];
        int kind = random(5), k = random(60);
        for (int i = 0; i < n; i++) {
            if (random(12) == 0) kind = random(5);
            k = switch (kind) {
                case 0 -> k + random(3);
                case 1 -> k - random(3);
                case 2 -> k;
                default -> random(200);
            };
            a[i] = new Item(k);
        }
        return a;
    }

    static List<Item> fresh(int kind, Item... a) {
        List<Item> l = switch (kind) {
            case 0, 1, 2 -> new ArrayList<>(random(40));
            case 3, 4, 5 -> new LinkedList<>();
            case 6 -> new Own<>();
            case 7 -> new Chain<>();
            case 8 -> Arrays.asList(a);
            case 9 -> List.of(a);
            case 10 -> List.copyOf(Arrays.asList(a));
            default -> Collections.unmodifiableList(new ArrayList<>(Arrays.asList(a)));
        };
        if (kind < 8) l.addAll(Arrays.asList(a));
        return l;
    }

    static boolean grows(int kind) {
        return kind < 8;
    }

    static void list() {
        int which = random(lists.length);
        List<Item> l = lists[which];
        int kind = which;
        boolean own = true;
        // Views of it, and views of views.
        while (random(3) == 0) {
            own = false;
            if (random(2) == 0) {
                int to = random(l.size() + 1);
                l = l.subList(random(to + 1), to);
            } else {
                l = l.reversed();
            }
        }
        boolean grow = grows(kind), set = kind < 9;
        int n = l.size(), i = random(n + 1);
        method = random(70);
        if (method == watch) System.out.print(which + " " + l + " " + i);
        switch (method) {
            case 0, 1, 2 -> {
                if (grow) add(l.add(item()));
            }
            case 3 -> {
                if (grow) l.add(i, item());
            }
            case 4 -> {
                if (grow) l.addFirst(item());
            }
            case 5 -> {
                if (grow) l.addLast(item());
            }
            case 6 -> {
                if (grow && n > 0) add(l.removeFirst());
            }
            case 7 -> {
                if (grow && n > 0) add(l.removeLast());
            }
            case 8 -> {
                if (grow && i < n) add(l.remove(i));
            }
            case 9 -> {
                if (grow) add(l.remove(item()));
            }
            case 10 -> {
                if (grow && n < 200) add(l.addAll(some()));
            }
            case 11 -> {
                if (grow && n < 200) add(l.addAll(i, some()));
            }
            case 12 -> {
                if (grow) add(l.removeAll(some()));
            }
            case 13 -> {
                if (grow && random(4) == 0) add(l.retainAll(some()));
            }
            case 14 -> {
                if (grow && random(6) == 0) l.clear();
            }
            case 15 -> {
                if (set && i < n) add(l.set(i, item()));
            }
            case 16 -> add(l.contains(item()));
            case 17 -> add(l.indexOf(item()));
            case 18 -> add(l.lastIndexOf(item()));
            case 19 -> {
                if (n > 0) add(l.getFirst());
                add(l.isEmpty());
            }
            case 20 -> {
                if (n > 0) add(l.getLast());
            }
            case 21 -> {
                if (i < n) add(l.get(i));
            }
            case 22 -> add(l.toString());
            case 23 -> add(l.hashCode());
            case 24 -> add(l.equals(lists[random(lists.length)]));
            case 25 -> add(l.equals(fresh(random(9), l.toArray(new Item[0]))));
            case 26 -> add(l.containsAll(some()));
            case 27 -> add(l.toArray());
            case 28 -> add(l.toArray(new Item[random(2 * n + 1)]));
            case 29 -> {
                Item[] a = new Item[n + 2];
                a[n] = a[n + 1] = new Item(1);
                add(l.toArray(a));
            }
            case 30, 31, 32 -> {
                ListIterator<Item> it = l.listIterator(i);
                boolean can = false;
                for (int k = random(12); k > 0; k--) {
                    int what = random(6);
                    if (what < 2 && it.hasNext()) {
                        add(it.next());
                        can = true;
                    } else if (what == 2 && it.hasPrevious()) {
                        add(it.previous());
                        can = true;
                    } else if (what == 3 && grow) {
                        it.add(item());
                        can = false;
                    } else if (what == 4 && can && set) {
                        it.set(item());
                    } else if (what == 5 && can && grow) {
                        it.remove();
                        can = false;
                    }
                    add(it.nextIndex() * 1000L + it.previousIndex());
                }
            }
            case 33 -> {
                Iterator<Item> it = l.iterator();
                while (it.hasNext()) {
                    add(it.next());
                    if (grow && random(4) == 0) it.remove();
                }
            }
            case 34, 35 -> {
                if (set) l.sort(order());
            }
            case 36 -> {
                if (set) Collections.sort(l);
            }
            case 37 -> {
                if (set) Collections.sort(l, order());
            }
            case 38 -> {
                if (set) Collections.reverse(l);
            }
            case 39 -> {
                if (set) Collections.rotate(l, random(100) - 50);
            }
            case 40 -> {
                if (set && i < n) Collections.swap(l, i, random(n));
            }
            case 41 -> {
                if (set && random(6) == 0) Collections.fill(l, item());
            }
            case 42 -> {
                if (set) add(Collections.replaceAll(l, item(), item()));
            }
            case 43 -> {
                List<Item> from = some();
                if (set && from.size() <= n) Collections.copy(l, from);
            }
            case 44 -> add(Collections.frequency(l, item()));
            case 45 -> add(Collections.disjoint(l, some()));
            case 46 -> {
                if (n > 0) add(Collections.max(l));
                if (n > 0) add(Collections.min(l));
            }
            case 47 -> {
                Comparator<Item> c = order();
                if (n > 0) add(Collections.max(l, c));
                if (n > 0) add(Collections.min(l, c));
            }
            case 48 -> add(Collections.indexOfSubList(l, some()));
            case 49 -> add(Collections.lastIndexOfSubList(l, some()));
            case 50 -> add(Collections.binarySearch(l, item()));
            case 51 -> add(Collections.binarySearch(l, item(), order()));
            case 52 -> {
                if (set) Collections.sort(l, LAST);
                add(Collections.binarySearch(l, item(), LAST));
            }
            case 53 -> {
                if (grow) add(Collections.addAll(l, item(), item()));
            }
            case 54 -> {
                List<Item> c = Collections.nCopies(i, item());
                add(c);
                add(c.contains(item()));
                add(c.subList(i / 3, i / 2));
                add(c.hashCode());
                add(c.equals(l));
            }
            case 55 -> {
                List<Item> c = Collections.singletonList(item());
                add(c);
                add(c.contains(item()));
                add(c.equals(l));
                add(Collections.<Item>emptyList().equals(l));
            }
            case 56 -> {
                Collection<Item> c = Collections.unmodifiableCollection(l);
                add(c);
                add(c.contains(item()));
                add(c.toString());
            }
            case 57 -> {
                List<Item> c = Collections.unmodifiableList(l);
                add(c);
                add(c.indexOf(item()));
                add(c.reversed());
                add(c.subList(0, i));
            }
            case 58 -> {
                List<Item> c = List.copyOf(l);
                add(c);
                add(c.equals(l));
                add(c.lastIndexOf(item()));
            }
            case 59 -> {
                add(new ArrayList<>(l));
                add(new LinkedList<>(l).reversed());
            }
            case 60 -> {
                int same = 0;
                for (Item x : l) for (Item y : l) if (x == y) same++;
                add(same);
            }
            case 61, 62, 63 -> {
                if (own && kind >= 3 && kind <= 5) ends((LinkedList<Item>) l);
            }
            case 64 -> {
                if (own && kind < 3) {
                    ArrayList<Item> a = (ArrayList<Item>) l;
                    a.trimToSize();
                    if (random(2) == 0) a.ensureCapacity(random(100));
                    add((List<Item>) a.clone());
                }
            }
            case 65 -> {
                lists[which] = fresh(kind, items(random(random(8) == 0 ? 400 : 40)));
            }
            case 66 -> {
                if (own && kind >= 3 && kind <= 5) add((List<Item>) ((LinkedList<Item>) l).clone());
            }
            case 67 -> {
                Collections.swap(Arrays.asList(lists), 0, random(3));
                Collections.swap(Arrays.asList(lists), 3, 3 + random(3));
            }
            case 68 -> add(String.join("|", Arrays.asList("a", l.toString(), "b")));
            default -> {
                int to = random(n + 1), from = random(to + 1);
                if (grow) l.subList(from, to).clear();
            }
        }
        l = lists[which];
        if (method == watch) System.out.println(" => " + l);
        add(l.size());
        if (random(4) == 0) for (Item x : l.toArray(new Item[0])) add(x);
        if (l.size() > 600) lists[which] = fresh(kind);
    }

    static List<Item> some() {
        if (random(4) == 0) return new ArrayList<>(lists[random(lists.length)]).reversed();
        if (random(4) == 0) return new ArrayList<>(lists[random(lists.length)]);
        List<Item> l = lists[random(lists.length)];
        int from = random(l.size() + 1), n = random(Math.min(l.size() - from, 5) + 1);
        return new LinkedList<>(l.subList(from, from + n));
    }

    static void ends(LinkedList<Item> l) {
        int what = random(18);
        add(what);
        switch (what) {
            case 0 -> add(l.offer(item()));
            case 1 -> add(l.offerFirst(item()));
            case 2 -> add(l.offerLast(item()));
            case 3 -> l.push(item());
            case 4 -> add(l.poll());
            case 5 -> add(l.pollFirst());
            case 6 -> add(l.pollLast());
            case 7 -> add(l.peek());
            case 8 -> add(l.peekFirst());
            case 9 -> add(l.peekLast());
            case 10 -> {
                if (!l.isEmpty()) add(l.element());
            }
            case 11 -> {
                if (!l.isEmpty()) add(l.pop());
            }
            case 12 -> {
                if (!l.isEmpty()) add(l.remove());
            }
            case 13 -> add(l.removeFirstOccurrence(item()));
            case 14 -> add(l.removeLastOccurrence(item()));
            case 15 -> {
                Iterator<Item> it = l.descendingIterator();
                while (it.hasNext()) {
                    add(it.next());
                    if (random(3) == 0) it.remove();
                }
            }
            case 16 -> {
                Deque<Item> d = l.reversed();
                add(d.peekFirst());
                add(d.pollLast());
                d.push(item());
                add(d.contains(item()));
            }
            default -> {
                Queue<Item> q = l;
                add(q.poll());
                add(q.offer(item()));
            }
        }
    }

    static void objects() {
        method = 71 + random(9);
        int n = random(random(6) == 0 ? 500 : 50), to = random(n + 1), from = random(to + 1);
        Item[] a = items(n);
        switch (method) {
            case 71 -> Arrays.sort(a);
            case 72 -> Arrays.sort(a, order());
            case 73 -> Arrays.sort(a, from, to);
            case 74 -> Arrays.sort(a, from, to, order());
            case 75 -> {
                Arrays.sort(a);
                add(Arrays.binarySearch(a, item()));
                add(Arrays.binarySearch(a, from, to, item()));
                add(Arrays.binarySearch(a, item(), LAST));
                add(Arrays.binarySearch(a, from, to, item(), LAST));
            }
            case 76 -> {
                add(Arrays.copyOf(a, random(80)));
                add(Arrays.copyOfRange(a, from, from + random(80)));
                add(Arrays.copyOf(a, 3, new Object[0].getClass()).getClass().getName());
            }
            case 77 -> {
                Arrays.fill(a, from, to, item());
                if (random(9) == 0) Arrays.fill(a, item());
            }
            case 78 -> {
                Item[] b = a.clone();
                if (random(2) == 0 && from < n) b[from] = item();
                add(Arrays.equals(a, b));
                add(Arrays.hashCode(b));
                add(Arrays.toString(a));
                Object[] x = { a, b, new int[] { from }, null }, y = { b, a, new int[] { to }, null };
                add(Arrays.deepEquals(x, y));
                add(Arrays.deepHashCode(x));
                add(Arrays.deepToString(y));
            }
            default -> {
                Item x = item(), y = random(3) == 0 ? null : item();
                add(Objects.equals(x, y));
                add(Objects.equals(y, x));
                add(Objects.hash(x, y, from));
                add(Objects.hashCode(y));
                add(Objects.toString(y));
                add(Objects.toString(y, "none"));
                add(Objects.requireNonNullElse(y, x));
                add(Objects.compare(x, y, Comparator.nullsLast(LAST)));
                add(Objects.isNull(y));
                add(Objects.checkIndex(from, n + 1));
                add(Objects.checkFromToIndex(from, to, n));
                add(Objects.checkFromIndexSize(from, to - from, n));
            }
        }
        add(a);
    }

    static long whole() {
        int kind = random(6);
        if (kind == 0) return Long.MIN_VALUE + random(3);
        if (kind == 1) return random();
        return kind < 4 ? random(12) - 6 : random() >> random(64);
    }

    static double real() {
        return switch (random(9)) {
            case 0 -> 0.0;
            case 1 -> -0.0;
            case 2 -> 0.0 / 0;
            case 3 -> 1.0 / 0;
            case 4 -> -1.0 / 0;
            case 5 -> (double) random() / random();
            default -> (random(40) - 20) / 4.0;
        };
    }

    static void primitives() {
        int n = random(random(6) == 0 ? 700 : 70), to = random(n + 1), from = random(to + 1), m = random(100);
        switch (random(8)) {
            case 0 -> ints(n, from, to, m);
            case 1 -> longs(n, from, to, m);
            case 2 -> shorts(n, from, to, m);
            case 3 -> chars(n, from, to, m);
            case 4 -> bytes(n, from, to, m);
            case 5 -> doubles(n, from, to, m);
            case 6 -> floats(n, from, to, m);
            default -> booleans(n, from, to, m);
        }
    }

    static void ints(int n, int from, int to, int m) {
        int[] a = new int[n];
        for (int i = 0; i < n; i++) a[i] = (int) whole();
        method = 80 + random(5);
        switch (method) {
            case 80 -> {
                int[] b = a.clone();
                if (random(2) == 0 && from < n) b[from] = (int) whole();
                add(Arrays.equals(a, b));
                add(Arrays.hashCode(b));
                add(Arrays.equals(a, null));
            }
            case 81 -> add(Arrays.toString(Arrays.copyOf(a, m)));
            case 82 -> add(Arrays.toString(Arrays.copyOfRange(a, from, from + m)));
            case 83 -> {
                if (random(2) == 0) Arrays.sort(a);
                else Arrays.sort(a, from, to);
            }
            default -> {
                Arrays.sort(a);
                add(Arrays.binarySearch(a, (int) whole()));
                add(Arrays.binarySearch(a, from, to, (int) whole()));
                Arrays.fill(a, from, to, (int) whole());
                if (random(3) == 0) Arrays.fill(a, (int) whole());
            }
        }
        add(Arrays.toString(a));
    }

    static void longs(int n, int from, int to, int m) {
        long[] a = new long[n];
        for (int i = 0; i < n; i++) a[i] = whole();
        method = 85 + random(5);
        switch (method) {
            case 85 -> {
                long[] b = a.clone();
                if (random(2) == 0 && from < n) b[from] = whole();
                add(Arrays.equals(a, b));
                add(Arrays.hashCode(b));
                add(Arrays.equals(a, null));
            }
            case 86 -> add(Arrays.toString(Arrays.copyOf(a, m)));
            case 87 -> add(Arrays.toString(Arrays.copyOfRange(a, from, from + m)));
            case 88 -> {
                if (random(2) == 0) Arrays.sort(a);
                else Arrays.sort(a, from, to);
            }
            default -> {
                Arrays.sort(a);
                add(Arrays.binarySearch(a, whole()));
                add(Arrays.binarySearch(a, from, to, whole()));
                Arrays.fill(a, from, to, whole());
                if (random(3) == 0) Arrays.fill(a, whole());
            }
        }
        add(Arrays.toString(a));
    }

    static void shorts(int n, int from, int to, int m) {
        short[] a = new short[n];
        for (int i = 0; i < n; i++) a[i] = (short) whole();
        method = 90 + random(5);
        switch (method) {
            case 90 -> {
                short[] b = a.clone();
                if (random(2) == 0 && from < n) b[from] = (short) whole();
                add(Arrays.equals(a, b));
                add(Arrays.hashCode(b));
                add(Arrays.equals(a, null));
            }
            case 91 -> add(Arrays.toString(Arrays.copyOf(a, m)));
            case 92 -> add(Arrays.toString(Arrays.copyOfRange(a, from, from + m)));
            case 93 -> {
                if (random(2) == 0) Arrays.sort(a);
                else Arrays.sort(a, from, to);
            }
            default -> {
                Arrays.sort(a);
                add(Arrays.binarySearch(a, (short) whole()));
                add(Arrays.binarySearch(a, from, to, (short) whole()));
                Arrays.fill(a, from, to, (short) whole());
                if (random(3) == 0) Arrays.fill(a, (short) whole());
            }
        }
        add(Arrays.toString(a));
    }

    static void chars(int n, int from, int to, int m) {
        char[] a = new char[n];
        for (int i = 0; i < n; i++) a[i] = (char) whole();
        method = 95 + random(5);
        switch (method) {
            case 95 -> {
                char[] b = a.clone();
                if (random(2) == 0 && from < n) b[from] = (char) whole();
                add(Arrays.equals(a, b));
                add(Arrays.hashCode(b));
                add(Arrays.equals(a, null));
            }
            case 96 -> add(Arrays.toString(Arrays.copyOf(a, m)));
            case 97 -> add(Arrays.toString(Arrays.copyOfRange(a, from, from + m)));
            case 98 -> {
                if (random(2) == 0) Arrays.sort(a);
                else Arrays.sort(a, from, to);
            }
            default -> {
                Arrays.sort(a);
                add(Arrays.binarySearch(a, (char) whole()));
                add(Arrays.binarySearch(a, from, to, (char) whole()));
                Arrays.fill(a, from, to, (char) whole());
                if (random(3) == 0) Arrays.fill(a, (char) whole());
            }
        }
        add(Arrays.toString(a));
    }

    static void bytes(int n, int from, int to, int m) {
        byte[] a = new byte[n];
        for (int i = 0; i < n; i++) a[i] = (byte) whole();
        method = 100 + random(5);
        switch (method) {
            case 100 -> {
                byte[] b = a.clone();
                if (random(2) == 0 && from < n) b[from] = (byte) whole();
                add(Arrays.equals(a, b));
                add(Arrays.hashCode(b));
                add(Arrays.equals(a, null));
            }
            case 101 -> add(Arrays.toString(Arrays.copyOf(a, m)));
            case 102 -> add(Arrays.toString(Arrays.copyOfRange(a, from, from + m)));
            case 103 -> {
                if (random(2) == 0) Arrays.sort(a);
                else Arrays.sort(a, from, to);
            }
            default -> {
                Arrays.sort(a);
                add(Arrays.binarySearch(a, (byte) whole()));
                add(Arrays.binarySearch(a, from, to, (byte) whole()));
                Arrays.fill(a, from, to, (byte) whole());
                if (random(3) == 0) Arrays.fill(a, (byte) whole());
            }
        }
        add(Arrays.toString(a));
    }

    static void doubles(int n, int from, int to, int m) {
        double[] a = new double[n];
        for (int i = 0; i < n; i++) a[i] = real();
        method = 105 + random(5);
        switch (method) {
            case 105 -> {
                double[] b = a.clone();
                if (random(2) == 0 && from < n) b[from] = real();
                add(Arrays.equals(a, b));
                add(Arrays.hashCode(b));
                add(Arrays.equals(a, null));
            }
            case 106 -> add(Arrays.toString(Arrays.copyOf(a, m)));
            case 107 -> add(Arrays.toString(Arrays.copyOfRange(a, from, from + m)));
            case 108 -> {
                if (random(2) == 0) Arrays.sort(a);
                else Arrays.sort(a, from, to);
            }
            default -> {
                Arrays.sort(a);
                add(Arrays.binarySearch(a, real()));
                add(Arrays.binarySearch(a, from, to, real()));
                Arrays.fill(a, from, to, real());
                if (random(3) == 0) Arrays.fill(a, real());
            }
        }
        add(Arrays.toString(a));
    }

    static void floats(int n, int from, int to, int m) {
        float[] a = new float[n];
        for (int i = 0; i < n; i++) a[i] = (float) real();
        method = 110 + random(5);
        switch (method) {
            case 110 -> {
                float[] b = a.clone();
                if (random(2) == 0 && from < n) b[from] = (float) real();
                add(Arrays.equals(a, b));
                add(Arrays.hashCode(b));
                add(Arrays.equals(a, null));
            }
            case 111 -> add(Arrays.toString(Arrays.copyOf(a, m)));
            case 112 -> add(Arrays.toString(Arrays.copyOfRange(a, from, from + m)));
            case 113 -> {
                if (random(2) == 0) Arrays.sort(a);
                else Arrays.sort(a, from, to);
            }
            default -> {
                Arrays.sort(a);
                add(Arrays.binarySearch(a, (float) real()));
                add(Arrays.binarySearch(a, from, to, (float) real()));
                Arrays.fill(a, from, to, (float) real());
                if (random(3) == 0) Arrays.fill(a, (float) real());
            }
        }
        add(Arrays.toString(a));
    }

    static void booleans(int n, int from, int to, int m) {
        boolean[] a = new boolean[n];
        for (int i = 0; i < n; i++) a[i] = random(2) == 0;
        method = 115 + random(5);
        switch (method) {
            case 115 -> {
                boolean[] b = a.clone();
                if (random(2) == 0 && from < n) b[from] = random(2) == 0;
                add(Arrays.equals(a, b));
                add(Arrays.hashCode(b));
                add(Arrays.equals(a, null));
            }
            case 116 -> add(Arrays.toString(Arrays.copyOf(a, m)));
            case 117 -> add(Arrays.toString(Arrays.copyOfRange(a, from, from + m)));
            default -> {
                Arrays.fill(a, from, to, random(2) == 0);
                if (random(3) == 0) Arrays.fill(a, random(2) == 0);
            }
        }
        add(Arrays.toString(a));
    }

    public static void main(String[] args) {
        state = Long.parseLong(args[0]);
        int count = Integer.parseInt(args[1]);
        if (args.length > 2) watch = Integer.parseInt(args[2]);
        for (int i = 0; i < lists.length; i++) lists[i] = fresh(i);
        for (int i = 0; i < count; i++) {
            int what = random(12);
            if (what == 0) objects();
            else if (what == 1) primitives();
            else list();
            if (i % (count / 4) == count / 4 - 1) for (int k = 0; k < 120; k++) System.out.println(k + ": " + sums[k]);
        }
    }
}
