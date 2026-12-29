import java.util.*;
import java.util.stream.*;

class ConcatAction {
    public static void main(String[] args) {
        for (int i = 0; i < 12; i++) {
            ArrayList<Integer> list = new ArrayList<>(List.of(1, 2));
            Stream<Integer> stream = list.stream();
            if (i >= 6) stream = stream.map(x -> x);
            Stream<Integer> both = Stream.concat(stream, Stream.of(99));
            if (i % 3 == 0) list.clear();
            else if (i % 3 == 1) list.add(3);
            else list.remove(0);
            try {
                if (i % 6 < 3) both.anyMatch(x -> { System.out.println(x); return false; });
                else both.limit(1).forEach(x -> System.out.println(x));
            } catch (Exception e) { System.out.println(e); }
        }
    }
}
