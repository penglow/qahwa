import java.util.ArrayList;
import java.util.List;
import java.util.NavigableSet;
import java.util.SequencedSet;
import java.util.TreeSet;

/** The sequenced methods of `TreeSet`: the ends and the reversed view. */
class TreeSetSequenced {
    public static void main(String[] args) {
        TreeSet<Integer> s = new TreeSet<>(List.of(10, 20, 30, 40));
        SequencedSet<Integer> seq = s;
        System.out.println(seq + " first " + seq.getFirst() + " last " + seq.getLast());
        try {
            s.addFirst(5);
        } catch (UnsupportedOperationException ex) {
            System.out.println("addFirst refused " + s);
        }
        try {
            s.addLast(50);
        } catch (UnsupportedOperationException ex) {
            System.out.println("addLast refused " + s);
        }
        System.out.println("removeFirst " + s.removeFirst() + " " + s);
        System.out.println("removeLast " + s.removeLast() + " " + s);
        System.out.println("now first last " + s.getFirst() + " " + s.getLast());

        TreeSet<String> names = new TreeSet<>(List.of("anna", "ben", "cara", "dan"));
        SequencedSet<String> reversed = names.reversed();
        System.out.println("reversed " + reversed + " " + reversed.getFirst() + " " + reversed.getLast());
        reversed.add("zoe");
        reversed.remove("anna");
        System.out.println("names after reversed changes " + names);
        System.out.println("reversed again " + reversed);
        System.out.println("reversed removeFirst " + reversed.removeFirst() + " " + names);
        System.out.println("reversed removeLast " + reversed.removeLast() + " " + names);
        try {
            reversed.addFirst("first");
        } catch (UnsupportedOperationException ex) {
            System.out.println("reversed addFirst refused");
        }
        System.out.println("reversed poll " + names.reversed().pollFirst() + " " + names.reversed().pollLast() + " " + names);

        TreeSet<Integer> numbers = new TreeSet<>(List.of(100, 200));
        NavigableSet<Integer> desc = numbers.descendingSet();
        SequencedSet<Integer> rev = numbers.reversed();
        System.out.println("desc " + desc + " rev " + rev + " " + desc.equals(rev));
        System.out.println("desc first last " + desc.getFirst() + " " + desc.getLast());
        System.out.println("rev removeFirst " + rev.removeFirst() + " " + numbers);
        rev.add(150);
        System.out.println("after rev add " + numbers + " " + rev);

        List<Integer> order = new ArrayList<>();
        for (int value : numbers.reversed()) order.add(value);
        System.out.println("loop over reversed " + order);
        numbers.add(50);
        numbers.add(250);
        System.out.println("numbers " + numbers + " reversed " + numbers.reversed());
        numbers.removeFirst();
        numbers.removeLast();
        System.out.println("after ends " + numbers);

        TreeSet<Integer> one = new TreeSet<>(List.of(7));
        System.out.println("one " + one.getFirst() + " " + one.getLast() + " " + one.removeFirst() + " " + one.isEmpty());
        emptyChecks();
    }

    static void emptyChecks() {
        TreeSet<Integer> empty = new TreeSet<>();
        try {
            System.out.println(empty.getFirst());
        } catch (RuntimeException ex) {
            System.out.println("empty getFirst " + ex.getClass().getSimpleName());
        }
        try {
            System.out.println(empty.getLast());
        } catch (RuntimeException ex) {
            System.out.println("empty getLast " + ex.getClass().getSimpleName());
        }
        try {
            System.out.println(empty.removeFirst());
        } catch (RuntimeException ex) {
            System.out.println("empty removeFirst " + ex.getClass().getSimpleName());
        }
        try {
            System.out.println(empty.removeLast());
        } catch (RuntimeException ex) {
            System.out.println("empty removeLast " + ex.getClass().getSimpleName());
        }
        System.out.println("empty reversed " + empty.reversed() + " " + empty.descendingSet());
    }
}
