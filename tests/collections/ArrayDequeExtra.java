import java.util.ArrayDeque;
import java.util.Collection;
import java.util.List;
import java.util.SequencedCollection;

/** Occurrence removal, empty errors, null arguments, bulk methods and `reversed`. */
class ArrayDequeExtra {
    static void caught(String what, Runnable action) {
        try {
            action.run();
            System.out.println(what + " ok");
        } catch (RuntimeException ex) {
            System.out.println(what + " " + ex.getClass().getSimpleName());
        }
    }

    public static void main(String[] args) {
        ArrayDeque<String> d = new ArrayDeque<>(List.of("a", "b", "a", "c", "a", "b"));
        System.out.println("start " + d);
        System.out.println("removeFirstOccurrence a " + d.removeFirstOccurrence("a") + " " + d);
        System.out.println("removeLastOccurrence b " + d.removeLastOccurrence("b") + " " + d);
        System.out.println("removeFirstOccurrence missing " + d.removeFirstOccurrence("zz") + " " + d);
        System.out.println("removeLastOccurrence missing " + d.removeLastOccurrence("zz") + " " + d);
        System.out.println("removeFirstOccurrence null " + d.removeFirstOccurrence(null) + " " + d);
        System.out.println("removeLastOccurrence null " + d.removeLastOccurrence(null) + " " + d);
        d.addFirst("b");
        d.addLast("b");
        System.out.println("more b " + d + " " + d.removeFirstOccurrence("b") + " " + d + " " + d.removeLastOccurrence("b") + " " + d);

        ArrayDeque<String> empty = new ArrayDeque<>();
        caught("removeFirst empty", () -> empty.removeFirst());
        caught("removeLast empty", () -> empty.removeLast());
        caught("getFirst empty", () -> empty.getFirst());
        caught("getLast empty", () -> empty.getLast());
        caught("remove empty", () -> empty.remove());
        caught("element empty", () -> empty.element());
        caught("pop empty", () -> empty.pop());
        System.out.println("empty peek " + empty.peek() + " " + empty.peekFirst() + " " + empty.peekLast() + " " + empty.poll() + " " + empty.pollFirst() + " " + empty.pollLast());
        caught("add null", () -> empty.add(null));
        caught("offer null", () -> empty.offer(null));
        caught("addFirst null", () -> empty.addFirst(null));
        caught("offerFirst null", () -> empty.offerFirst(null));
        caught("addLast null", () -> empty.offerLast(null));
        caught("push null", () -> empty.push(null));
        System.out.println("still empty " + empty);

        ArrayDeque<Integer> numbers = new ArrayDeque<>(List.of(1, 2, 3, 4));
        Collection<Integer> more = List.of(5, 6, 2);
        System.out.println("addAll " + numbers.addAll(more) + " " + numbers);
        System.out.println("containsAll " + numbers.containsAll(List.of(1, 6)) + " " + numbers.containsAll(List.of(1, 9)));
        System.out.println("retainAll " + numbers.retainAll(List.of(2, 4, 6, 8)) + " " + numbers);
        System.out.println("removeAll " + numbers.removeAll(List.of(4, 8)) + " " + numbers);
        System.out.println("removeIf " + numbers.removeIf(n -> n > 5) + " " + numbers);

        ArrayDeque<Integer> revBase = new ArrayDeque<>(List.of(10, 20, 30, 40));
        SequencedCollection<Integer> reversed = revBase.reversed();
        System.out.println("reversed " + reversed + " " + reversed.getFirst() + " " + reversed.getLast());
        reversed.addFirst(0);
        reversed.addLast(50);
        System.out.println("after reversed adds " + revBase + " " + reversed);
        System.out.println("reversed remove " + reversed.removeFirst() + " " + reversed.removeLast() + " " + revBase);
        reversed.remove(20);
        System.out.println("after reversed remove 20 " + revBase + " " + reversed);
        reversed.add(25);
        System.out.println("after reversed add 25 " + revBase + " " + reversed);
        StringBuilder sb = new StringBuilder();
        for (int value : revBase.reversed()) sb.append(value).append(' ');
        System.out.println("loop " + sb);

        ArrayDeque<Integer> self = new ArrayDeque<>(List.of(1, 2, 3));
        System.out.println("removeIf all " + self.removeIf(n -> n > 0) + " " + self);
        ArrayDeque<String> single = new ArrayDeque<>();
        single.add("one");
        System.out.println("single " + single.pollFirst() + " " + single.isEmpty());
        ArrayDeque<String> fromCollection = new ArrayDeque<>(List.of("p", "q"));
        System.out.println("from collection " + fromCollection + " " + fromCollection.removeLastOccurrence("p") + " " + fromCollection);
    }
}
