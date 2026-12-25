import java.util.Iterator;

/** Loops over an `Iterable` that fail, with the parts on lines of their own. The argument is the number of the case. */
class Loops {
    static int where;
    static class Failing implements Iterable<Integer> {
        public Iterator<Integer> iterator() {
            if (where == 1) where /= 0;
            if (where == 2) return null;
            return new Iterator<Integer>() {
                int i;
                public boolean hasNext() {
                    if (where == 3) where /= 0;
                    return i < 2;
                }
                public Integer next() {
                    if (where == 4) where /= 0;
                    return i++ == 0 ? Integer.valueOf(1) : null;
                }
            };
        }
        Failing next;
        int[] cells;
        Integer[] boxes() {
            return new Integer[1];
        }
        int go() {
            int s = 0;
            for (int x : this) s += x;
            return s;
        }
    }
    static class Late extends Failing {
        static int a = 1 / where;
    }
    static Failing none() {
        return null;
    }
    static Failing one(int w) {
        where = w;
        return new Failing();
    }
    static Iterable<Integer> shared;
    static <T extends Integer> int sum(Iterable<T> all) {
        int s = 0;
        for (T x : all) s += x;
        return s;
    }
    static Object[] objects = { "a", 1, null };
    static class Wrong implements Iterable<Object> {
        public Iterator<Object> iterator() {
            return new Iterator<Object>() {
                int i;
                public boolean hasNext() { return i < 3; }
                public Object next() { return objects[i++]; }
            };
        }
    }
    @SuppressWarnings("unchecked")
    static <T> T any(Object o) {
        return (T) o;
    }
    public static void main(String[] args) {
        int s = 0;
        Failing f = null;
        Iterable<Integer> i = null;
        Iterable<?> q = null;
        Iterable<String> wrong = any(new Wrong());
        Iterable<Integer> number = any(new Wrong());
        Failing two = new Failing();
        where = 0;
        switch (Integer.parseInt(args[0])) {
            case 0 -> { for (int x : f) s += x; }
            case 1 -> { for (int x : i) s += x; }
            case 2 -> { for (Object x : q) s++; }
            case 3 -> { for (Integer x : none()) s++; }
            case 4 -> { for (Integer x : two.next) s++; }
            case 5 -> { for (Integer x : shared) s++; }
            case 6 -> { for (Failing[] y : new Failing[1][1]) for (Integer x : y[0]) s++; }
            case 7 -> { for (int x : one(0)) s += x; }
            case 8 -> { for (long x : one(0)) s += x; }
            case 9 -> { for (Integer x : one(0)) s += x; }
            case 10 -> { for (int x : one(1)) s += x; }
            case 11 -> { for (int x : one(2)) s += x; }
            case 12 -> { for (int x : one(3)) s += x; }
            case 13 -> { for (int x : one(4)) s += x; }
            case 14 -> one(0).go();
            case 15 -> one(2).go();
            case 16 -> sum(two);
            case 17 -> sum(null);
            case 18 -> { for (String x : wrong) s++; }
            case 19 -> { for (Object x : wrong) s++; for (CharSequence x : wrong) s++; }
            case 20 -> { for (int x : number) s++; }
            case 21 -> { for (Integer x : number) s++; }
            case 22 -> { for (Number x : number) s++; }
            case 23 -> { for (double x : number) s++; }
            case 24 -> { for (Comparable<Integer> x : number) s++; for (Comparable<Integer> x : number) s += x.compareTo(1); }
            case 25 -> { for (var x : wrong) s++; }
            case 26 -> { for (var x : wrong) s += x.length(); }
            case 27 -> { for (Integer x : (Iterable<Integer>) (Object) new Wrong()) s++; }
            case 28 -> { for (Integer x : (Iterable<Integer>) (Object) "a") s++; }
            case 29 -> {
                for
                    (
                    int
                    x
                    :
                    one
                    (
                    1)
                    )
                    s++;
            }
            case 30 -> {
                for
                    (
                    int
                    x
                    :
                    one
                    (
                    3)
                    )
                    s++;
            }
            case 31 -> {
                for
                    (
                    int
                    x
                    :
                    one
                    (
                    4)
                    )
                    s++;
            }
            case 32 -> {
                for
                    (
                    int
                    x
                    :
                    one
                    (
                    0)
                    )
                    s++;
            }
            case 33 -> {
                for
                    (
                    String
                    x
                    :
                    wrong
                    )
                    s++;
            }
            case 34 -> {
                for
                    (
                    Integer
                    x
                    :
                    two
                    .
                    next
                    )
                    s++;
            }
            case 35 -> { long a = 1; int b = 2; for (int x : one(2)) s += x + a + b; }
            case 36 -> { for (int x : new int[] { 1 }) for (int y : one(2)) s += y; }
            case 37 -> { for (int x : i == null ? f : i) s++; }
            case 38 -> { where = 0; for (int x : new Late()) s++; }
            case 39 -> {
                for (int x :
                    shared
                    == null
                    ? one(3)
                    : i)
                    s++;
            }
            case 40 -> {
                for (int x
                    : (
                    (Iterable<Integer>)
                    (two)))
                    s++;
            }
            case 41 -> { where = 4; for (Iterator<Integer> it = two.iterator(); it.hasNext(); ) it.next(); }
            case 42 -> two.iterator().remove();
            case 43 -> {
                for (int x : two) {
                    if (x == 1) continue;
                    s++;
                }
            }
            case 44 -> {
                for (int x :
                    two
                    .
                    cells
                    )
                    s++;
            }
            case 45 -> {
                for (int x :
                    (
                    two
                    .
                    cells
                    ))
                    s++;
            }
            case 46 -> {
                for (int x :
                    two
                    .
                    boxes
                    (
                    ))
                    s++;
            }
            case 47 -> {
                for (int x :
                    s == 0
                    ? two.cells
                    : null)
                    s++;
            }
            default -> { }
        }
    }
}
