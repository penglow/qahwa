import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.SequencedSet;

/** The ends, the reversed view and empty-set errors of `LinkedHashSet`. */
class LinkedHashSetSequenced {
    public static void main(String[] args) {
        LinkedHashSet<String> s = new LinkedHashSet<>();
        s.add("b");
        s.add("d");
        s.addFirst("a");
        s.addLast("e");
        System.out.println(s + " first " + s.getFirst() + " last " + s.getLast());
        s.add("c");
        System.out.println("middle " + s);
        s.addFirst("c");
        System.out.println("addFirst existing " + s);
        s.addLast("b");
        System.out.println("addLast existing " + s);

        System.out.println("removeFirst " + s.removeFirst() + " " + s);
        System.out.println("removeLast " + s.removeLast() + " " + s);
        System.out.println("first " + s.getFirst() + " last " + s.getLast());

        LinkedHashSet<String> numbers = new LinkedHashSet<>(List.of("one", "two", "three", "four"));
        SequencedSet<String> reversed = numbers.reversed();
        System.out.println(reversed + " first " + reversed.getFirst() + " last " + reversed.getLast());
        reversed.addFirst("zero");
        reversed.addLast("five");
        System.out.println("numbers after reversed ends " + numbers);
        System.out.println("reversed now " + reversed);
        System.out.println("reversed removeFirst " + reversed.removeFirst() + " " + numbers);
        System.out.println("reversed removeLast " + reversed.removeLast() + " " + numbers);
        System.out.println("reversed add " + reversed.add("middle") + " " + numbers);

        LinkedHashSet<String> viewSet = new LinkedHashSet<>(List.of("p", "q", "r"));
        SequencedSet<String> alias = viewSet;
        System.out.println("alias " + alias.getFirst() + " " + alias.getLast() + " " + alias.reversed());
        List<String> fromReversed = new ArrayList<>();
        for (String word : viewSet.reversed()) fromReversed.add(word);
        System.out.println(fromReversed);
        viewSet.reversed().remove("q");
        System.out.println("after reversed remove q " + viewSet);
        viewSet.reversed().add("q");
        System.out.println("after reversed add q " + viewSet);

        LinkedHashSet<Integer> order = new LinkedHashSet<>();
        order.addFirst(2);
        order.addLast(4);
        order.addFirst(1);
        order.addLast(5);
        order.add(3);
        System.out.println(order + " " + order.reversed() + " " + order.getFirst() + " " + order.getLast());

        LinkedHashSet<String> only = new LinkedHashSet<>();
        only.add("single");
        System.out.println("single " + only.removeFirst() + " " + only.isEmpty());
        explainEmpty();
    }

    static void explainEmpty() {
        LinkedHashSet<String> empty = new LinkedHashSet<>();
        try {
            System.out.println(empty.getFirst());
        } catch (RuntimeException ex) {
            System.out.println("getFirst " + ex.getClass().getSimpleName());
        }
        try {
            System.out.println(empty.getLast());
        } catch (RuntimeException ex) {
            System.out.println("getLast " + ex.getClass().getSimpleName());
        }
        try {
            System.out.println(empty.removeLast());
        } catch (RuntimeException ex) {
            System.out.println("removeLast " + ex.getClass().getSimpleName());
        }
    }
}
