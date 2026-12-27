/** JLS 11.1.3: StackOverflowError through own toString, compareTo and list iterator called by libraries. */
import java.util.*;

class StackOverflowInLibrary {
    static class Node {
        Node next;
        Node(Node next) { this.next = next; }
        public String toString() { return "N(" + next + ")"; }
    }
    static class Cmp implements Comparable<Cmp> {
        final int v;
        Cmp(int v) { this.v = v; }
        public int compareTo(Cmp o) { return compareTo(o); }
        public String toString() { return "C" + v; }
    }
    static class BadList extends AbstractList<Integer> {
        public Integer get(int index) { return get(index); }
        public int size() { return 3; }
    }
    static class BadIterable implements Iterable<Integer> {
        public Iterator<Integer> iterator() {
            return new Iterator<Integer>() {
                public boolean hasNext() { return hasNext(); }
                public Integer next() { return 1; }
            };
        }
    }
    static void check(String name, Runnable r) {
        try {
            r.run();
            System.out.println(name + ": no error");
        } catch (StackOverflowError e) {
            System.out.println(name + ": caught");
        }
    }
    public static void main(String[] args) {
        Node n = new Node(null);
        n.next = n;
        check("concat", () -> {
            String s = "x" + n;
            System.out.println(s.length());
        });
        check("println", () -> System.out.println(n));
        Node a = new Node(null);
        Node b = new Node(null);
        a.next = b;
        b.next = a;
        check("concat2", () -> {
            String s = "" + a;
            System.out.println(s);
        });
        Cmp c1 = new Cmp(1);
        Cmp c2 = new Cmp(2);
        check("sort", () -> {
            Cmp[] arr = {c1, c2};
            Arrays.sort(arr);
            System.out.println("sorted");
        });
        check("listSort", () -> {
            List<Cmp> l = new ArrayList<>(List.of(c2, c1));
            Collections.sort(l);
            System.out.println("sorted");
        });
        check("iterator", () -> {
            for (Integer x : new BadList()) System.out.println(x);
        });
        check("iterator2", () -> {
            for (Integer x : new BadIterable()) System.out.println(x);
        });
        System.out.println("done");
    }
}
