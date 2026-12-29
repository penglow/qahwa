import java.util.Comparator;
import java.util.NavigableSet;
import java.util.NoSuchElementException;
import java.util.TreeSet;

/** The navigation methods of `NavigableSet`, called on a `TreeSet`. */
class TreeSetNavigation {
    public static void main(String[] args) {
        NavigableSet<Integer> s = new TreeSet<>();
        for (int key : new int[] {40, 10, 30, 20, 60, 50}) s.add(key);
        System.out.println(s + " " + s.size() + " " + s.isEmpty() + " " + (s.comparator() == null ? "natural" : "custom"));
        System.out.println("first last " + s.first() + " " + s.last());
        System.out.println("lower 30 " + s.lower(30) + " floor 30 " + s.floor(30) + " floor 35 " + s.floor(35));
        System.out.println("ceiling 30 " + s.ceiling(30) + " ceiling 35 " + s.ceiling(35) + " higher 30 " + s.higher(30));
        System.out.println("missing " + s.lower(5) + " " + s.floor(5) + " " + s.ceiling(99) + " " + s.higher(99));
        System.out.println("contains " + s.contains(20) + " " + s.contains(25) + " " + s.add(25) + " " + s);
        System.out.println("range views " + s.headSet(30) + " " + s.tailSet(30) + " " + s.subSet(20, 50));
        System.out.println("inclusive " + s.headSet(30, true) + " " + s.tailSet(30, false) + " " + s.subSet(20, false, 50, true));
        System.out.println("descending " + s.descendingSet());
        System.out.println("descendingIterator first " + s.descendingIterator().next());
        System.out.println("poll " + s.pollFirst() + " " + s.pollLast() + " " + s);
        System.out.println("lower 25 " + s.lower(25) + " higher 25 " + s.higher(25) + " floor 25 " + s.floor(25) + " ceiling 25 " + s.ceiling(25));

        NavigableSet<Integer> desc = s.descendingSet();
        System.out.println("desc first last " + desc.first() + " " + desc.last());
        System.out.println("desc nav " + desc.lower(40) + " " + desc.floor(40) + " " + desc.ceiling(40) + " " + desc.higher(40));
        System.out.println("desc poll " + desc.pollFirst() + " " + desc.pollLast() + " " + s);
        System.out.println("desc set " + desc.descendingSet() + " " + desc.descendingSet().first());

        TreeSet<String> words = new TreeSet<>(Comparator.comparingInt(String::length));
        words.add("bbb");
        words.add("a");
        words.add("cc");
        System.out.println("byLength " + words + " " + (words.comparator() == null ? "natural" : "custom") + " " + words.lower("xx") + " " + words.floor("xx"));
        System.out.println("byLength ceiling " + words.ceiling("xx") + " higher " + words.higher("xx") + " " + words.first() + " " + words.last());
        System.out.println("byLength equals add " + words.add("zz") + " " + words + " " + words.size());

        NavigableSet<Integer> empty = new TreeSet<>();
        System.out.println("empty polls " + empty.pollFirst() + " " + empty.pollLast());
        System.out.println("empty nav " + empty.lower(1) + " " + empty.floor(1) + " " + empty.ceiling(1) + " " + empty.higher(1));
        try {
            System.out.println(empty.first());
        } catch (NoSuchElementException ex) {
            System.out.println("empty first " + ex.getClass().getSimpleName());
        }
        try {
            System.out.println(empty.last());
        } catch (NoSuchElementException ex) {
            System.out.println("empty last " + ex.getClass().getSimpleName());
        }
        System.out.println("descending empty " + empty.descendingSet() + " " + empty.descendingIterator().hasNext());
    }
}
