import java.util.*;

class DequeFilterChanges {
    public static void main(String[] args) {
        for (int i = 1; i <= 3; i++) {
            for (int j = 0; j <= 3; j++) {
                int add = i, remove = j;
                ArrayDeque<Integer> q = new ArrayDeque<>();
                q.addAll(List.of(1, 2, 3));
                try {
                    System.out.println(q.removeIf(x -> {
                        if (x == add) q.add(4);
                        return x == remove;
                    }));
                } catch (Exception e) { System.out.println(e); }
                System.out.println(q);
            }
        }
    }
}
