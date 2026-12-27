import java.util.*;

/** Comparator factory methods, chaining, null order and stable sorting. */
class Comparators {
    static class Item {
        final String name;
        final int a;
        final long b;
        final double c;
        Item(String name, int a, long b, double c) {
            this.name = name;
            this.a = a;
            this.b = b;
            this.c = c;
        }
        @Override public String toString() { return name; }
    }
    static List<Item> items() {
        return new ArrayList<>(List.of(
            new Item("p", 2, 30L, 1.5),
            new Item("q", 1, 20L, 2.5),
            new Item("r", 2, 10L, 0.5),
            new Item("s", 1, 20L, 1.5),
            new Item("t", 3, 40L, 2.5)));
    }
    static void sortShow(String label, Comparator<Item> cmp) {
        List<Item> list = items();
        list.sort(cmp);
        System.out.println(label + " " + list);
    }

    public static void main(String[] args) {
        Comparator<String> nat = Comparator.naturalOrder();
        Comparator<String> rev = Comparator.reverseOrder();
        System.out.println(nat.compare("a", "b") + " " + nat.compare("b", "b") + " " + rev.compare("a", "b"));
        System.out.println(Comparator.<Integer>naturalOrder().compare(5, 3) + " "
                + Comparator.<Integer>reverseOrder().compare(5, 3));
        Comparator<Item> byA = Comparator.comparingInt(x -> x.a);
        Comparator<Item> byB = Comparator.comparingLong(x -> x.b);
        Comparator<Item> byC = Comparator.comparingDouble(x -> x.c);
        Comparator<Item> byName = Comparator.comparing(x -> x.name);
        Comparator<Item> byNameRev = Comparator.comparing(x -> x.name, Comparator.reverseOrder());
        sortShow("byA", byA);
        sortShow("byB", byB);
        sortShow("byC", byC);
        sortShow("byName", byName);
        sortShow("byNameRev", byNameRev);
        System.out.println(byA.compare(items().get(0), items().get(1)) + " " + byA.compare(items().get(0), items().get(2)));
        System.out.println(byNameRev.compare(items().get(0), items().get(1)));
        sortShow("thenName", byA.thenComparing(x -> x.name));
        sortShow("thenNameRev", byA.thenComparing(x -> x.name, Comparator.reverseOrder()));
        sortShow("thenCmp", byA.thenComparing(byB));
        sortShow("thenInt", byA.thenComparingInt(x -> x.a));
        sortShow("thenLong", byA.thenComparingLong(x -> x.b));
        sortShow("thenDouble", byA.thenComparingDouble(x -> x.c));
        sortShow("revA", byA.reversed());
        Comparator<Item> twice = byA.reversed().reversed();
        System.out.println("twice " + twice.compare(items().get(0), items().get(1)) + " " + (twice.compare(items().get(0), items().get(2)) == 0));
        List<String> words = new ArrayList<>(List.of("bbb", "a", "cc", "dd", "e"));
        words.sort(Comparator.comparingInt(String::length).reversed().thenComparing(Comparator.naturalOrder()));
        System.out.println(words);
        words.sort(Comparator.comparing(String::length));
        System.out.println(words);
        List<String> withNulls = new ArrayList<>(Arrays.asList("b", null, "a", null, "c"));
        List<String> nf = new ArrayList<>(withNulls);
        nf.sort(Comparator.nullsFirst(Comparator.naturalOrder()));
        System.out.println(nf);
        List<String> nl = new ArrayList<>(withNulls);
        nl.sort(Comparator.nullsLast(Comparator.naturalOrder()));
        System.out.println(nl);
        List<String> plainFirst = new ArrayList<>(Arrays.asList("b", null, "a"));
        plainFirst.sort(Comparator.nullsFirst(Comparator.reverseOrder()));
        System.out.println(plainFirst);
        System.out.println(Comparator.nullsFirst(Comparator.<String>naturalOrder()).compare(null, null)
                + " " + Comparator.nullsLast(Comparator.<String>naturalOrder()).compare(null, "a")
                + " " + Comparator.nullsFirst(Comparator.<String>naturalOrder()).compare("a", null));
        List<Item> stable = items();
        stable.sort(Comparator.comparingInt(x -> x.a));
        System.out.println("stable " + stable);
        stable.sort(Comparator.comparingLong((Item x) -> x.b).thenComparing((Item x) -> x.name, Comparator.reverseOrder()));
        System.out.println("tie " + stable);
        List<Item> copy = items();
        Collections.sort(copy, Comparator.comparing((Item x) -> x.a, Comparator.reverseOrder()).thenComparingDouble(x -> x.c));
        System.out.println("collections " + copy);
        System.out.println("eq " + byA.compare(items().get(1), items().get(3)) + " "
                + Comparator.comparingInt((Item x) -> x.a).compare(items().get(0), items().get(0)));
    }
}
