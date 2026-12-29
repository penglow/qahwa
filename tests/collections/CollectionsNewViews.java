import java.util.ArrayDeque;
import java.util.Collections;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Queue;
import java.util.SequencedSet;
import java.util.Set;

/** `asLifoQueue`, sets backed by maps, and a sequenced set backed by a map. */
class CollectionsNewViews {
    static void caught(String what, Runnable action) {
        try {
            action.run();
            System.out.println(what + " ok");
        } catch (RuntimeException ex) {
            System.out.println(what + " " + ex.getClass().getSimpleName());
        }
    }

    public static void main(String[] args) {
        ArrayDeque<String> deque = new ArrayDeque<>();
        deque.add("b");
        deque.add("c");
        Queue<String> lifo = Collections.asLifoQueue(deque);
        System.out.println("lifo " + lifo + " " + lifo.size() + " " + lifo.isEmpty() + " " + lifo.peek() + " " + lifo.element());
        System.out.println("lifo add " + lifo.add("a") + " " + lifo + " deque " + deque);
        System.out.println("lifo offer " + lifo.offer("z") + " " + lifo);
        System.out.println("lifo poll " + lifo.poll() + " " + lifo + " peek " + lifo.peek());
        System.out.println("lifo remove " + lifo.remove() + " " + lifo);
        StringBuilder order = new StringBuilder();
        for (String item : lifo) order.append(item).append(' ');
        System.out.println("lifo order " + order + " " + lifo);
        System.out.println("lifo remove object " + lifo.remove("b") + " " + lifo);
        Queue<String> emptyLifo = Collections.asLifoQueue(new ArrayDeque<>());
        System.out.println("empty lifo " + emptyLifo + " " + emptyLifo.peek() + " " + emptyLifo.poll());
        caught("empty lifo remove", () -> emptyLifo.remove());
        caught("empty lifo element", () -> emptyLifo.element());
        System.out.println("lifo addAll " + lifo.addAll(List.of("x", "y", "x")) + " " + lifo + " deque " + deque);
        lifo.clear();
        System.out.println("lifo clear " + lifo + " " + deque.isEmpty() + " " + lifo.size());

        LinkedHashMap<String, Boolean> backing = new LinkedHashMap<>();
        Set<String> fromMap = Collections.newSetFromMap(backing);
        System.out.println("from map " + fromMap + " backing " + backing + " " + backing.isEmpty());
        System.out.println("add " + fromMap.add("one") + " " + fromMap.add("two") + " " + fromMap.add("one") + " " + fromMap + " " + backing);
        System.out.println("contains " + fromMap.contains("one") + " " + fromMap.contains("three") + " " + fromMap.size() + " " + fromMap.isEmpty());
        Iterator<String> it = fromMap.iterator();
        System.out.println("next " + it.next());
        it.remove();
        System.out.println("after iterator remove " + fromMap + " " + backing);
        System.out.println("remove " + fromMap.remove("two") + " " + fromMap.remove("missing") + " " + fromMap + " " + backing);
        fromMap.addAll(List.of("a", "b"));
        String[] arr = fromMap.toArray(new String[0]);
        System.out.println("array " + arr.length + " " + arr[0] + " " + fromMap.containsAll(List.of("a", "b")));
        System.out.println("equals " + fromMap.equals(new LinkedHashSet<>(List.of("a", "b"))) + " " + fromMap.hashCode());
        fromMap.clear();
        System.out.println("cleared " + fromMap + " " + backing.isEmpty());
        LinkedHashMap<String, Boolean> notEmpty = new LinkedHashMap<>();
        notEmpty.put("x", true);
        caught("nonempty map", () -> Collections.newSetFromMap(notEmpty));
        caught("null map", () -> Collections.newSetFromMap(null));

        LinkedHashMap<String, Boolean> sequenceBacking = new LinkedHashMap<>();
        SequencedSet<String> seqSet = Collections.newSequencedSetFromMap(sequenceBacking);
        seqSet.add("b");
        seqSet.addFirst("a");
        seqSet.addLast("c");
        System.out.println("seq set " + seqSet + " backing " + sequenceBacking + " " + seqSet.getFirst() + " " + seqSet.getLast());
        System.out.println("seq reversed " + seqSet.reversed() + " " + seqSet.reversed().getFirst());
        seqSet.reversed().addFirst("z");
        System.out.println("after reversed addFirst " + seqSet + " backing " + sequenceBacking);
        System.out.println("removeFirst " + seqSet.removeFirst() + " removeLast " + seqSet.removeLast() + " " + seqSet);
        System.out.println("remove " + seqSet.remove("b") + " " + seqSet.remove("missing") + " " + seqSet + " " + sequenceBacking);
        LinkedHashMap<String, Boolean> full = new LinkedHashMap<>();
        full.put("x", true);
        caught("nonempty seq map", () -> Collections.newSequencedSetFromMap(full));
        caught("null seq map", () -> Collections.newSequencedSetFromMap(null));
    }
}
