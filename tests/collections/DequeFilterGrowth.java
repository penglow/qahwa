import java.util.*;

class DequeFilterGrowth {
    public static void main(String[] args) {
        ArrayDeque<Integer> q = new ArrayDeque<>(List.of(1, 2, 3));
        try {
            q.removeIf(x -> {
                System.out.println(x);
                if (x == 1) q.add(9);
                return x == 1;
            });
        } catch (Exception e) { System.out.println(e); }
        System.out.println(q);
    }
}
