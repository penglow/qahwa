import java.util.*;

class TreeSetComparators implements Comparator<Integer> {
    String name;
    TreeSetComparators(String name) { this.name = name; }
    public int compare(Integer a, Integer b) { return a.compareTo(b); }
    public boolean equals(Object other) {
        System.out.println(name);
        return true;
    }
    public static void main(String[] args) {
        for (int n = 0; n <= 5; n++) {
            TreeSet<Integer> from = new TreeSet<>(new TreeSetComparators("from"));
            TreeSet<Integer> to = new TreeSet<>(new TreeSetComparators("to"));
            for (int i = 0; i < n; i++) from.add(i);
            System.out.println(to.addAll(from));
            System.out.println(to.addAll(from));
        }
    }
}
