import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.PriorityQueue;

/** Removing elements from a `PriorityQueue`, including duplicates and empty errors. */
class PriorityQueueRemove {
    static void caught(String what, Runnable action) {
        try {
            action.run();
            System.out.println(what + " ok");
        } catch (RuntimeException ex) {
            System.out.println(what + " " + ex.getClass().getSimpleName());
        }
    }

    static PriorityQueue<Integer> queue() {
        PriorityQueue<Integer> q = new PriorityQueue<>();
        q.addAll(List.of(5, 1, 5, 3, 1, 4, 5, 2));
        return q;
    }

    public static void main(String[] args) {
        PriorityQueue<Integer> q = queue();
        System.out.println("start " + q + " peek " + q.peek());
        System.out.println("remove 5 " + q.remove(5) + " " + q);
        System.out.println("remove 5 again " + q.remove(5) + " " + q);
        System.out.println("remove 5 third " + q.remove(5) + " " + q);
        System.out.println("remove 5 absent " + q.remove(5) + " " + q);
        System.out.println("remove 99 absent " + q.remove(99) + " " + q);
        System.out.println("remove null " + q.remove(null) + " " + q);
        System.out.println("contains 5 " + q.contains(5) + " contains 4 " + q.contains(4) + " contains null " + q.contains(null));

        PriorityQueue<Integer> sorted = queue();
        List<Integer> drained = new ArrayList<>();
        while (!sorted.isEmpty()) drained.add(sorted.poll());
        System.out.println("drained " + drained);
        PriorityQueue<Integer> removeHead = queue();
        while (!removeHead.isEmpty()) System.out.print(removeHead.remove() + " ");
        System.out.println("size " + removeHead.size());

        PriorityQueue<Integer> single = new PriorityQueue<>();
        single.add(7);
        System.out.println("single remove " + single.remove() + " " + single.isEmpty() + " " + single.peek() + " " + single.poll());

        PriorityQueue<Integer> empty = new PriorityQueue<>();
        caught("empty remove", () -> empty.remove());
        caught("empty element", () -> empty.element());
        caught("offer null", () -> empty.offer(null));
        caught("add null", () -> empty.add(null));
        System.out.println("empty poll peek " + empty.poll() + " " + empty.peek());

        PriorityQueue<Integer> iteratorRemove = queue();
        Iterator<Integer> it = iteratorRemove.iterator();
        while (it.hasNext()) {
            int value = it.next();
            if (value == 1) it.remove();
        }
        System.out.println("after iterator removes " + iteratorRemove + " " + iteratorRemove.size());
        PriorityQueue<Integer> iteratorOrder = queue();
        Iterator<Integer> second = iteratorOrder.iterator();
        second.next();
        second.remove();
        System.out.println("after one iterator remove " + iteratorOrder + " " + iteratorOrder.size());

        PriorityQueue<Integer> removeIf = queue();
        System.out.println("removeIf even " + removeIf.removeIf(n -> n % 2 == 0) + " " + removeIf);
        System.out.println("removeAll " + removeIf.removeAll(List.of(1, 5)) + " " + removeIf);
        PriorityQueue<Integer> retain = queue();
        System.out.println("retainAll " + retain.retainAll(List.of(1, 2, 3)) + " " + retain);
        System.out.println("clear " + retain.size() + " " + retain);
        retain.clear();
        System.out.println("after clear " + retain.isEmpty() + " " + retain.remove(1) + " " + retain.contains(1));

        PriorityQueue<String> strings = new PriorityQueue<>(List.of("b", "a", "b", "c", "a"));
        System.out.println("strings " + strings + " remove b " + strings.remove("b") + " " + strings);
        System.out.println("strings remove b " + strings.remove("b") + " " + strings + " " + strings.remove("b") + " " + strings);
        System.out.println("strings remove z " + strings.remove("z") + " " + strings);

        PriorityQueue<Integer> pollNulls = new PriorityQueue<>();
        pollNulls.add(2);
        System.out.println("peek poll " + pollNulls.peek() + " " + pollNulls.poll() + " " + pollNulls.peek() + " " + pollNulls.poll());
        try {
            pollNulls.element();
        } catch (NoSuchElementException ex) {
            System.out.println("element on empty " + ex.getClass().getSimpleName());
        }
    }
}
