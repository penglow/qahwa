import java.util.*;
public class PriorityQueueFirstElement {
    static class P { }
    public static void main(String[] args) {
        PriorityQueue<P> q = new PriorityQueue<>();
        q.add(new P());
        System.out.println(q.size());
    }
}
