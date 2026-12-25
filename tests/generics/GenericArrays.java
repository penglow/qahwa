/** JLS 10.6, 15.10, 15.12.4.2: arrays of type parameters, and the array behind `T...`. */
class GenericArrays {
    static class Stack<T> {
        private T[] all;
        private int n;
        @SuppressWarnings("unchecked") Stack(int size) { all = (T[]) new Object[size]; }
        void push(T t) { all[n++] = t; }
        T pop() { T t = all[--n]; all[n] = null; return t; }
        int room() { return all.length - n; }
    }
    static class Sorted<T extends Comparable<T>> {
        T[] all;
        @SuppressWarnings("unchecked") Sorted() { all = (T[]) new Comparable[3]; }
    }
    @SafeVarargs static <T> T[] mk(T... ts) { return ts; }
    static <T> T[] two(T a, T b) { return mk(a, b); }
    @SafeVarargs static <T> int count(T... ts) { return ts == null ? -1 : ts.length; }
    static String name(Object o) { return o.getClass().getSimpleName(); }

    public static void main(String[] args) {
        Stack<Integer> s = new Stack<>(4);
        s.push(1);
        s.push(2);
        int top = s.pop();
        System.out.println(top + s.pop() + s.room());
        System.out.println(name(mk("a", "b")) + " " + name(mk(1, 2)) + " " + name(mk(1, "b")) + " " + name(mk(1, 2.0)) + " " + name(mk()));
        System.out.println(name(GenericArrays.<Object>mk("a")) + " " + name(mk(new int[0])) + " " + name(mk((Object) 1)));
        System.out.println(count() + " " + count(1, 2, 3) + " " + count((Object) null) + " " + count(new Integer[5]) + " " + count(new int[5]) + " " + count((Object[]) null));
        Object[] o = two("a", "b");
        System.out.println(name(o) + o.length);
        String[] t = mk("x", "y");
        System.out.println(t[1]);
        for (String x : mk("p", "q")) System.out.print(x);
        System.out.println();
        String[] u = two("a", "b");
        System.out.println("not here");
    }
}
