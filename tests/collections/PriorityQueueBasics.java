import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.Iterator;
import java.util.List;
import java.util.PriorityQueue;
import java.util.TreeSet;

/** The constructors and ordinary methods of `PriorityQueue`. */
class PriorityQueueBasics {
    public static void main(String[] args) {
        PriorityQueue<Integer> q = new PriorityQueue<>();
        System.out.println(q.isEmpty() + " " + q.size() + " " + q + " " + (q.comparator() == null ? "natural" : "custom"));
        System.out.println(q.add(30) + " " + q.offer(10) + " " + q.add(20) + " " + q.offer(40) + " " + q);
        System.out.println("peek " + q.peek() + " size " + q.size() + " contains " + q.contains(20) + " " + q.contains(99));
        System.out.println("remove " + q.remove() + " poll " + q.poll() + " peek " + q.peek() + " " + q);
        StringBuilder order = new StringBuilder();
        for (int value : q) order.append(value).append(' ');
        System.out.println("iteration " + order + "toString " + q);
        Iterator<Integer> it = q.iterator();
        List<Integer> seen = new ArrayList<>();
        while (it.hasNext()) seen.add(it.next());
        System.out.println("seen " + seen);
        System.out.println("remove object " + q.remove(40) + " " + q.remove(99) + " " + q);

        PriorityQueue<Integer> sized = new PriorityQueue<>(20);
        sized.addAll(List.of(9, 3, 7, 1, 5));
        System.out.println("sized " + sized + " peek " + sized.peek());
        PriorityQueue<Integer> max = new PriorityQueue<>(Comparator.reverseOrder());
        max.addAll(List.of(9, 3, 7, 1, 5));
        System.out.println("max " + max + " comparator " + (max.comparator() == null ? "natural" : "custom") + " peek " + max.peek());
        PriorityQueue<Integer> manual = new PriorityQueue<>(16, Comparator.reverseOrder());
        manual.addAll(List.of(2, 8, 4, 6));
        System.out.println("manual " + manual + " " + manual.poll());
        StringBuilder drained = new StringBuilder();
        while (!max.isEmpty()) drained.append(max.poll()).append(' ');
        System.out.println("drained " + drained + " empty " + max.isEmpty());

        PriorityQueue<String> strings = new PriorityQueue<>(List.of("pear", "apple", "fig", "banana"));
        System.out.println("strings " + strings + " " + strings.peek() + " " + strings.size());
        System.out.println("natural comparator " + (strings.comparator() == null ? "natural" : "custom"));

        PriorityQueue<Integer> direct = new PriorityQueue<>(List.of(4, 2, 9, 1, 7, 3));
        System.out.println("from collection " + direct);
        PriorityQueue<Integer> fromQueue = new PriorityQueue<>(direct);
        System.out.println("from queue " + fromQueue + " " + fromQueue.equals(direct));
        PriorityQueue<Integer> fromQueueWithComparator = new PriorityQueue<>(max);
        System.out.println("from empty queue " + fromQueueWithComparator + " " + (fromQueueWithComparator.comparator() == null ? "natural" : "custom"));
        PriorityQueue<Integer> maxCopy = new PriorityQueue<>(new PriorityQueue<>(Comparator.reverseOrder()));
        System.out.println("max copy empty " + maxCopy);

        TreeSet<Integer> sorted = new TreeSet<>(Comparator.reverseOrder());
        sorted.addAll(List.of(2, 8, 4, 6));
        PriorityQueue<Integer> fromSorted = new PriorityQueue<>(sorted);
        System.out.println("from sorted " + fromSorted + " " + (fromSorted.comparator() == null ? "natural" : "custom") + " " + fromSorted.poll());

        Object[] objects = direct.toArray();
        Integer[] typed = direct.toArray(new Integer[0]);
        Integer[] wide = direct.toArray(new Integer[10]);
        Integer[] made = direct.toArray(Integer[]::new);
        System.out.println(Arrays.toString(objects) + " " + Arrays.toString(typed));
        System.out.println("wide " + wide.length + " " + Arrays.toString(wide));
        System.out.println("made " + Arrays.toString(made));

        PriorityQueue<String> words = new PriorityQueue<>(List.of("bb", "a", "ccc", "dd", "e"));
        System.out.println("containsAll " + words.containsAll(List.of("a", "bb")) + " " + words.containsAll(List.of("a", "zz")));
        System.out.println("addAll " + words.addAll(List.of("dddd", "aa")) + " " + words);
        System.out.println("removeAll " + words.removeAll(List.of("bb", "aa")) + " " + words);
        System.out.println("retainAll " + words.retainAll(List.of("a", "ccc", "dddd", "e")) + " " + words);
        System.out.println("removeIf " + words.removeIf(word -> word.length() > 2) + " " + words);
        StringBuilder each = new StringBuilder();
        words.forEach(word -> each.append(word).append('|'));
        System.out.println(each);
        System.out.println("peek " + words.peek() + " poll " + words.poll() + " " + words);
        words.clear();
        System.out.println("cleared " + words + " " + words.isEmpty() + " " + words.size() + " " + words.peek() + " " + words.poll());
        boolean stableHash = direct.hashCode() == direct.hashCode();
        System.out.println("self equals " + direct.equals(direct) + " copy equals " + direct.equals(fromQueue) + " stable hash " + stableHash);
    }
}
