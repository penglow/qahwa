import java.util.*;
import java.util.stream.*;

class ConcatSetSize {
    public static void main(String[] args) {
        for (int i = 0; i < 12; i++) {
            Set<Integer> set = new HashSet<>(List.of(1, 2, 3));
            Stream<Integer> a = set.stream();
            Stream<Integer> b = Stream.of(99);
            Stream<Integer> s = i < 6 ? Stream.concat(a, b) : Stream.concat(b, a);
            if (i % 3 == 0) set.add(4);
            else if (i % 3 == 1) set.remove(1);
            else set.clear();
            try {
                System.out.println(i % 6 < 3 ? s.toList() : s.limit(2).toList());
            } catch (Exception e) { System.out.println(e); }
        }
    }
}
