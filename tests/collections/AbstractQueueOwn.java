import java.util.AbstractQueue;
import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.Collection;
import java.util.Iterator;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Queue;

/** A queue built on `AbstractQueue`, which supplies `add`, `remove`, `element`, `clear`, `addAll`. */
class AbstractQueueOwn {
    static class ArrayQueue<E> extends AbstractQueue<E> {
        private final ArrayDeque<E> items = new ArrayDeque<>();
        public Iterator<E> iterator() { return items.iterator(); }
        public int size() { return items.size(); }
        public boolean offer(E item) { return items.offer(item); }
        public E poll() { return items.poll(); }
        public E peek() { return items.peek(); }
    }

    static class RefusingQueue<E> extends AbstractQueue<E> {
        private final ArrayDeque<E> items = new ArrayDeque<>();
        RefusingQueue(E item) { items.add(item); }
        public Iterator<E> iterator() { return items.iterator(); }
        public int size() { return items.size(); }
        public boolean offer(E item) { return false; }
        public E poll() { return null; }
        public E peek() { return null; }
    }

    public static void main(String[] args) {
        ArrayQueue<String> q = new ArrayQueue<>();
        System.out.println(q.isEmpty() + " " + q.size() + " " + q);
        System.out.println("add " + q.add("a") + " " + q.add("b") + " " + q.offer("c") + " " + q);
        System.out.println("element " + q.element() + " " + q.peek() + " queue " + q);
        System.out.println("remove " + q.remove() + " " + q + " poll " + q.poll() + " " + q);
        System.out.println("contains " + q.contains("c") + " " + q.contains("z") + " remove object " + q.remove("c") + " " + q.remove("z") + " " + q);
        q.add("d");
        q.add("e");
        System.out.println("addAll " + q.addAll(List.of("f", "g")) + " " + q);
        System.out.println("addAll empty " + q.addAll(List.of()) + " " + q);
        System.out.println("containsAll " + q.containsAll(List.of("d", "g")) + " " + q.containsAll(List.of("d", "x")));
        System.out.println("removeAll " + q.removeAll(List.of("e", "g")) + " " + q);
        System.out.println("retainAll " + q.retainAll(List.of("d", "f")) + " " + q);
        q.add("h");
        System.out.println("removeIf " + q.removeIf(item -> item.equals("h")) + " " + q);

        Object[] objects = q.toArray();
        String[] typed = q.toArray(new String[0]);
        String[] wide = q.toArray(new String[5]);
        String[] made = q.toArray(String[]::new);
        System.out.println(Arrays.toString(objects) + " " + Arrays.toString(typed) + " " + wide.length + " " + Arrays.toString(made));
        StringBuilder sb = new StringBuilder();
        q.forEach(item -> sb.append(item).append(' '));
        System.out.println("forEach " + sb + "iterator " + q.iterator().next());
        Queue<String> asQueue = q;
        System.out.println("queue " + asQueue.size() + " " + asQueue.peek());
        boolean stableHash = q.hashCode() == q.hashCode();
        System.out.println("toString " + q + " equals self " + q.equals(q) + " stable hash " + stableHash);
        q.clear();
        System.out.println("clear " + q + " " + q.isEmpty() + " " + q.size());
        try {
            q.remove();
        } catch (NoSuchElementException ex) {
            System.out.println("empty remove " + ex.getClass().getSimpleName());
        }
        try {
            q.element();
        } catch (NoSuchElementException ex) {
            System.out.println("empty element " + ex.getClass().getSimpleName());
        }
        System.out.println("empty poll peek " + q.poll() + " " + q.peek());

        RefusingQueue<String> refusing = new RefusingQueue<>("held");
        try {
            refusing.add("next");
        } catch (IllegalStateException ex) {
            System.out.println("refused add " + ex.getClass().getSimpleName() + " " + refusing);
        }
        try {
            refusing.addAll(List.of("one", "two"));
        } catch (IllegalStateException ex) {
            System.out.println("refused addAll " + ex.getClass().getSimpleName());
        }
        try {
            refusing.remove();
        } catch (NoSuchElementException ex) {
            System.out.println("refused remove " + ex.getClass().getSimpleName());
        }
        System.out.println("refusing size " + refusing.size() + " " + refusing.peek());
    }
}
