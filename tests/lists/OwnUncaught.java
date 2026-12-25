import java.util.*;
/** An error thrown below a library method that calls the program back. */
class OwnUncaught {
    static class Bad implements Comparable<Bad> {
        final int v;
        Bad(int v) { this.v = v; }
        public int compareTo(Bad o) { return o.v / v; }
        public boolean equals(Object o) { return 1 / v == 0; }
    }
    public static void main(String[] args) {
        List<Bad> l = new ArrayList<>(List.of(new Bad(1), new Bad(2)));
        System.out.println(l.contains(new Bad(5)));
        l.contains(new Bad(0));
    }
}
