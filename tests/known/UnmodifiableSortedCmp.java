import java.util.*;
class UnmodifiableSortedCmp {
    static class C implements Comparator<Integer> {
        int n;
        public int compare(Integer a, Integer b) { n++; return Integer.compare(a, b); }
    }
    public static void main(String[] args) {
        C c = new C();
        TreeMap<Integer, String> m = new TreeMap<>(c);
        m.put(1, "a"); m.put(2, "b"); m.put(3, "c");
        SortedMap<Integer, String> u = Collections.unmodifiableSortedMap(m);
        c.n = 0;
        System.out.println(u.reversed().lastKey() + " " + c.n);
        c.n = 0;
        System.out.println(u.lastEntry() + " " + c.n);
    }
}
