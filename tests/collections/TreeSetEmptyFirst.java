import java.util.NavigableSet;
import java.util.TreeSet;

/** Asking an empty `TreeSet` for its first element ends the program with an exception. */
class TreeSetEmptyFirst {
    public static void main(String[] args) {
        NavigableSet<Integer> set = new TreeSet<>();
        set.add(30);
        set.add(10);
        set.add(20);
        System.out.println("set " + set + " size " + set.size() + " empty " + set.isEmpty());
        System.out.println("comparator " + (set.comparator() == null ? "natural" : "custom"));
        System.out.println("first " + set.first() + " last " + set.last());
        System.out.println("floor 25 " + set.floor(25) + " ceiling 25 " + set.ceiling(25));
        System.out.println("head " + set.headSet(20) + " tail " + set.tailSet(20) + " sub " + set.subSet(10, 30));
        System.out.println("descending " + set.descendingSet());
        System.out.println("poll first " + set.pollFirst());
        System.out.println("poll last " + set.pollLast());
        System.out.println("poll last again " + set.pollLast());
        System.out.println("now " + set + " empty " + set.isEmpty() + " empty poll " + set.pollFirst());
        System.out.println("lower " + set.lower(5) + " higher " + set.higher(5));
        System.out.println("floor " + set.floor(5) + " ceiling " + set.ceiling(5));
        System.out.println("head " + set.headSet(5) + " tail " + set.tailSet(5) + " sub " + set.subSet(1, 9));
        System.out.println("contains " + set.contains(5) + " add " + set.add(5));
        System.out.println("after add " + set + " remove " + set.remove(5) + " " + set);
        System.out.println("descending " + set.descendingSet() + " reversed " + set.reversed());
        System.out.println("about to call first on empty");
        System.out.println(set.first());
    }
}
