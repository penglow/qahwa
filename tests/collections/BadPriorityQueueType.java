import java.util.PriorityQueue;

/** The element type of `PriorityQueue.offer` must match the queue's element type. */
class BadPriorityQueueType {
    public static void main(String[] args) {
        PriorityQueue<Integer> queue = new PriorityQueue<>();
        queue.add(30);
        queue.offer(10);
        queue.add(20);
        queue.offer(40);
        System.out.println(queue + " " + queue.size());
        System.out.println("peek " + queue.peek() + " contains " + queue.contains(20));
        System.out.println("poll " + queue.poll() + " " + queue);
        System.out.println("peek again " + queue.peek());
        queue.offer(5);
        queue.add(15);
        System.out.println("added " + queue);
        System.out.println("remove 30 " + queue.remove(30) + " " + queue);
        System.out.println("remove 99 " + queue.remove(99) + " " + queue);
        System.out.println("element " + queue.element() + " " + queue);
        queue.addAll(java.util.List.of(25, 35));
        System.out.println("addAll " + queue);
        System.out.println("containsAll " + queue.containsAll(java.util.List.of(5, 35)));
        System.out.println("removeAll " + queue.removeAll(java.util.List.of(15, 25)) + " " + queue);
        System.out.println("removeIf " + queue.removeIf(value -> value > 30) + " " + queue);
        System.out.println("toArray length " + queue.toArray().length);
        StringBuilder sb = new StringBuilder();
        for (int value : queue) sb.append(value).append(' ');
        System.out.println("iteration " + sb);
        System.out.println("isEmpty " + queue.isEmpty() + " size " + queue.size());
        System.out.println("peek " + queue.peek() + " poll " + queue.poll());
        System.out.println("compare " + (queue.comparator() == null ? "natural" : "custom"));
        queue.offer(1);
        System.out.println("after offer " + queue);
        queue.clear();
        System.out.println("cleared " + queue + " " + queue.isEmpty());
        queue.offer("five");
        System.out.println(queue);
    }
}
