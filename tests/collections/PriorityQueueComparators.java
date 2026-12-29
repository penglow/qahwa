import java.util.Comparator;
import java.util.List;
import java.util.PriorityQueue;
import java.util.TreeSet;
import java.util.function.Function;

/** Comparators that write every comparison for offers, polls, removals and constructors. */
class PriorityQueueComparators {
    static StringBuilder log = new StringBuilder();
    static Comparator<Integer> C = (a, b) -> {
        log.append(a).append('/').append(b).append(' ');
        return Integer.compare(a, b);
    };

    static class Key implements Comparable<Key> {
        final int value;

        Key(int value) {
            this.value = value;
        }

        public int compareTo(Key other) {
            log.append(value).append('/').append(other.value).append(' ');
            return Integer.compare(value, other.value);
        }

        public String toString() {
            return "K" + value;
        }

        public boolean equals(Object other) {
            return other instanceof Key key && key.value == value;
        }

        public int hashCode() {
            return value;
        }
    }

    static PriorityQueue<Integer> base() {
        PriorityQueue<Integer> q = new PriorityQueue<>(C);
        q.addAll(List.of(20, 50, 10, 40, 30));
        return q;
    }

    static void check(String name, Function<PriorityQueue<Integer>, Object> op) {
        PriorityQueue<Integer> q = base();
        log.setLength(0);
        Object result;
        try {
            result = op.apply(q);
        } catch (Throwable ex) {
            result = "!" + ex.getClass().getSimpleName();
        }
        System.out.println(name + ": " + log + "=> " + result + " | " + q);
    }
    public static void main(String[] args) {
        PriorityQueue<Integer> q = base();
        log.setLength(0);
        q.offer(15);
        System.out.println("offer 15: " + log + "=> " + q);
        log.setLength(0);
        q.offer(60);
        System.out.println("offer 60: " + log + "=> " + q);
        log.setLength(0);
        q.offer(5);
        System.out.println("offer 5: " + log + "=> " + q);
        log.setLength(0);
        System.out.println("poll: " + q.poll() + " " + log + "=> " + q);
        log.setLength(0);
        System.out.println("poll: " + q.poll() + " " + log + "=> " + q);
        log.setLength(0);
        System.out.println("remove: " + q.remove(40) + " " + log + "=> " + q);

        check("offer 25", queue -> queue.offer(25));
        check("offer 1", queue -> queue.offer(1));
        check("poll", queue -> queue.poll());
        check("remove 50", queue -> queue.remove(50));
        check("remove 10", queue -> queue.remove(10));
        check("remove 35 absent", queue -> queue.remove(35));
        check("remove null", queue -> queue.remove(null));

        PriorityQueue<Key> keys = new PriorityQueue<>(List.of(new Key(50), new Key(20), new Key(40), new Key(10), new Key(30), new Key(60)));
        System.out.println("collection ctor keys: " + log + "=> " + keys);
        log.setLength(0);
        System.out.println("keys poll: " + keys.poll() + " " + log + "=> " + keys);
        log.setLength(0);
        System.out.println("keys remove 40: " + keys.remove(new Key(40)) + " " + log + "=> " + keys);

        TreeSet<Integer> sorted = new TreeSet<>(C);
        sorted.addAll(List.of(50, 20, 40, 10, 30));
        log.setLength(0);
        PriorityQueue<Integer> fromSorted = new PriorityQueue<>(sorted);
        System.out.println("sorted ctor: " + log + "=> " + fromSorted);

        PriorityQueue<Integer> source = base();
        log.setLength(0);
        PriorityQueue<Integer> fromQueue = new PriorityQueue<>(source);
        System.out.println("queue ctor: " + log + "=> " + fromQueue);

        Comparator<String> byLength = (a, b) -> {
            log.append(a).append('/').append(b).append(' ');
            int compare = Integer.compare(a.length(), b.length());
            return compare != 0 ? compare : a.compareTo(b);
        };
        log.setLength(0);
        PriorityQueue<String> words = new PriorityQueue<>(byLength);
        words.offer("ccc");
        System.out.println("string offer: " + log + "=> " + words);
        log.setLength(0);
        words.offer("a");
        System.out.println("string offer: " + log + "=> " + words);
        log.setLength(0);
        words.poll();
        System.out.println("string poll: " + log + "=> " + words);
        log.setLength(0);
        words.remove("a");
        System.out.println("string remove: " + log + "=> " + words);
    }
}
