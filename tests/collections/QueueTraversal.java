import java.util.*;

class QueueTraversal {
    public static void main(String[] args) {
        for (int i = 0; i < 4; i++) {
            for (int j = 1; j <= 3; j++) {
                int at = j;
                Collection<Integer> q = i == 3 ? new ArrayDeque<>() : new PriorityQueue<>();
                q.addAll(List.of(1, 2, 3));
                java.util.function.Consumer<Integer> add = x -> {
                    System.out.println(x);
                    if (x == at) q.add(4);
                };
                try {
                    if (i == 0) q.forEach(add);
                    else if (i == 1 || i == 3) q.spliterator().forEachRemaining(add);
                    else {
                        Spliterator<Integer> s = q.spliterator();
                        while (s.tryAdvance(add)) System.out.println("advanced");
                    }
                } catch (Exception e) { System.out.println(e); }
            }
        }
    }
}
