import java.util.Collections;
import java.util.List;
import java.util.NavigableSet;
import java.util.SortedSet;
import java.util.TreeSet;

/** The unmodifiable and empty sorted sets of `Collections`, with reverse-order sets. */
class CollectionsSortedSets {
    static void caught(String what, Runnable action) {
        try {
            action.run();
            System.out.println(what + " ok");
        } catch (RuntimeException ex) {
            System.out.println(what + " " + ex.getClass().getSimpleName());
        }
    }

    public static void main(String[] args) {
        TreeSet<Integer> base = new TreeSet<>(List.of(10, 20, 30, 40));
        SortedSet<Integer> sorted = Collections.unmodifiableSortedSet(base);
        System.out.println("unmodifiable sorted set " + sorted + " " + sorted.size() + " " + sorted.isEmpty());
        System.out.println(sorted.first() + " " + sorted.last() + " " + (sorted.comparator() == null ? "natural" : "custom"));
        System.out.println(sorted.contains(20) + " " + sorted.contains(25) + " " + sorted.containsAll(List.of(10, 40)));
        System.out.println(sorted.headSet(30) + " " + sorted.tailSet(30) + " " + sorted.subSet(20, 40));
        System.out.println(sorted + " " + sorted.iterator().next() + " " + sorted.hashCode());
        base.add(50);
        base.remove(10);
        System.out.println("backed " + sorted + " " + sorted.first());
        caught("sorted add", () -> sorted.add(60));
        caught("sorted remove", () -> sorted.remove(20));
        caught("sorted clear", () -> sorted.clear());
        caught("sorted iterator remove", () -> sorted.iterator().remove());
        caught("sorted head add", () -> sorted.headSet(30).add(5));
        caught("sorted head remove", () -> sorted.headSet(40).remove(20));
        caught("sorted head clear", () -> sorted.headSet(40).clear());
        caught("sorted sub add", () -> sorted.subSet(20, 40).add(25));
        System.out.println("sorted unchanged " + sorted);

        NavigableSet<Integer> nav = Collections.unmodifiableNavigableSet(base);
        System.out.println("unmodifiable navigable set " + nav + " " + (nav.comparator() == null ? "natural" : "custom"));
        System.out.println(nav.first() + " " + nav.last() + " " + nav.lower(30) + " " + nav.floor(35) + " " + nav.ceiling(35) + " " + nav.higher(30));
        System.out.println(nav.descendingSet() + " " + nav.descendingIterator().next());
        System.out.println(nav.subSet(20, true, 40, false) + " " + nav.headSet(30, true) + " " + nav.tailSet(30, false));
        System.out.println(nav.reversed() + " " + nav.getFirst() + " " + nav.getLast());
        caught("nav set add", () -> nav.add(5));
        caught("nav set addFirst", () -> nav.addFirst(5));
        caught("nav set addLast", () -> nav.addLast(60));
        caught("nav set remove", () -> nav.remove(20));
        caught("nav set removeFirst", () -> nav.removeFirst());
        caught("nav set removeLast", () -> nav.removeLast());
        caught("nav set clear", () -> nav.clear());
        caught("nav set poll", () -> nav.pollFirst());
        caught("nav set poll last", () -> nav.pollLast());
        caught("nav set desc add", () -> nav.descendingSet().add(5));
        caught("nav set desc remove", () -> nav.descendingSet().remove(20));
        caught("nav set sub add", () -> nav.subSet(20, true, 40, true).add(25));
        caught("nav set reversed add", () -> nav.reversed().add(5));
        System.out.println("nav unchanged " + nav);

        SortedSet<String> emptySorted = Collections.emptySortedSet();
        System.out.println("empty sorted set " + emptySorted + " " + emptySorted.size() + " " + emptySorted.isEmpty() + " " + (emptySorted.comparator() == null ? "natural" : "custom"));
        System.out.println(emptySorted.contains("x") + " " + emptySorted.containsAll(List.of("x")) + " " + emptySorted.headSet("x") + " " + emptySorted.tailSet("x") + " " + emptySorted.subSet("a", "z"));
        System.out.println(emptySorted.iterator().hasNext() + " " + emptySorted + " " + emptySorted.hashCode());
        caught("empty sorted add", () -> emptySorted.add("a"));
        caught("empty sorted first", () -> emptySorted.first());
        caught("empty sorted last", () -> emptySorted.last());
        System.out.println("empty sorted equals " + emptySorted.equals(Collections.emptySortedSet()));

        NavigableSet<String> emptyNav = Collections.emptyNavigableSet();
        System.out.println("empty nav set " + emptyNav + " " + emptyNav.size() + " " + emptyNav.isEmpty() + " " + (emptyNav.comparator() == null ? "natural" : "custom"));
        System.out.println(emptyNav.lower("x") + " " + emptyNav.floor("x") + " " + emptyNav.ceiling("x") + " " + emptyNav.higher("x"));
        caught("empty nav poll", () -> emptyNav.pollFirst());
        caught("empty nav poll last", () -> emptyNav.pollLast());
        System.out.println(emptyNav.descendingSet() + " " + emptyNav.reversed());
        System.out.println(emptyNav.headSet("x", true) + " " + emptyNav.tailSet("x", false) + " " + emptyNav.subSet("a", true, "z", false) + " " + emptyNav.descendingIterator().hasNext());
        caught("empty nav add", () -> emptyNav.add("a"));
        caught("empty nav addFirst", () -> emptyNav.addFirst("a"));
        caught("empty nav first", () -> emptyNav.first());
        caught("empty nav last", () -> emptyNav.last());
        System.out.println("empty nav equals " + emptyNav.equals(Collections.emptyNavigableSet()));
        System.out.println("empty sets equal " + emptySorted.equals(emptyNav) + " " + emptySorted.hashCode() + " " + emptyNav.hashCode());
        TreeSet<Integer> reverse = new TreeSet<>(Collections.reverseOrder());
        reverse.addAll(List.of(1, 2, 3));
        System.out.println("reverse set " + reverse + " " + reverse.first() + " " + reverse.last());
    }
}
