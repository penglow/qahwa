// Uses: PriorityQueue, Comparator, records
import java.util.*;
public class TaskQueue {
    record Task(String name, int priority) {}
    public static void main(String[] args) {
        PriorityQueue<Task> q = new PriorityQueue<>(
            Comparator.comparingInt(Task::priority).thenComparing(Task::name));
        q.add(new Task("write", 3));
        q.add(new Task("eat", 1));
        q.add(new Task("sleep", 5));
        q.add(new Task("code", 3));
        q.offer(new Task("tea", 1));
        System.out.println("first " + q.peek());
        while (!q.isEmpty()) {
            Task t = q.poll();
            System.out.println(t.name() + ":" + t.priority());
        }
        PriorityQueue<Integer> max = new PriorityQueue<>(Collections.reverseOrder());
        for (int x : new int[]{4, 9, 1, 7, 3}) max.add(x);
        System.out.println(max);
        while (!max.isEmpty()) System.out.print(max.remove() + " ");
        System.out.println();
    }
}
