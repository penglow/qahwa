import java.util.NavigableSet;
import java.util.TreeSet;

/** The element type of `TreeSet.add` must match the set's element type. */
class BadTreeSetAddType {
    public static void main(String[] args) {
        TreeSet<Integer> set = new TreeSet<>();
        set.add(30);
        set.add(10);
        set.add(20);
        set.add(10);
        System.out.println(set + " " + set.size());
        System.out.println("first " + set.first() + " last " + set.last());
        System.out.println("contains " + set.contains(20) + " missing " + set.contains(99));
        System.out.println("lower 20 " + set.lower(20) + " floor 20 " + set.floor(20));
        System.out.println("ceiling 20 " + set.ceiling(20) + " higher 20 " + set.higher(20));
        System.out.println("head " + set.headSet(20) + " tail " + set.tailSet(20));
        System.out.println("sub " + set.subSet(10, 30) + " inclusive " + set.subSet(10, true, 30, true));
        System.out.println("descending " + set.descendingSet());
        set.addAll(java.util.List.of(40, 50));
        System.out.println("added " + set);
        set.pollFirst();
        set.pollLast();
        System.out.println("polled " + set);
        System.out.println("remove " + set.remove(20) + " " + set);
        System.out.println("removeAll " + set.removeAll(java.util.List.of(30)) + " " + set);
        NavigableSet<Integer> nav = set;
        System.out.println("nav " + nav);
        nav.add(60);
        System.out.println("nav added " + nav);
        System.out.println("reversed " + nav.reversed());
        System.out.println("removeFirst " + nav.removeFirst() + " " + nav);
        System.out.println("removeLast " + nav.removeLast() + " " + nav);
        System.out.println("containsAll " + nav.containsAll(java.util.List.of(10, 60)));
        StringBuilder sb = new StringBuilder();
        for (int value : nav) sb.append(value).append(',');
        System.out.println(sb);
        System.out.println("empty " + nav.isEmpty() + " size " + nav.size());
        System.out.println("toString " + nav.toString());
        set.clear();
        System.out.println("cleared " + set + " " + set.isEmpty());
        set.add("three");
        System.out.println(set);
    }
}
