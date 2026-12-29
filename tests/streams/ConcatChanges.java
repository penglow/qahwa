import java.util.*;
import java.util.stream.*;

class ConcatChanges {
    public static void main(String[] args) {
        for (int i = 0; i < 12; i++) {
            ArrayList<Integer> list = new ArrayList<>();
            list.add(1);
            Stream<Integer> s = list.stream();
            if (i == 8) s = s.map(x -> x + 1);
            s = i == 1 ? Stream.concat(Stream.of(0), s) : Stream.concat(s, Stream.of(99));
            if (i == 2) s = Stream.concat(s, Stream.of(100));
            list.add(7);
            try {
                switch (i) {
                    case 3 -> System.out.println(s.iterator().next());
                    case 4 -> System.out.println(s.limit(1).count());
                    case 5 -> System.out.println(s.findFirst());
                    case 6 -> System.out.println(s.mapToInt(x -> x).findFirst());
                    case 7 -> System.out.println(s.allMatch(x -> true));
                    case 9 -> System.out.println(s.limit(2).toArray().length);
                    case 10 -> System.out.println(s.onClose(() -> {}).noneMatch(x -> false));
                    case 11 -> System.out.println(s.count());
                    default -> System.out.println(s.anyMatch(x -> x == 99));
                }
            } catch (Exception e) {
                System.out.println(e);
            }
        }
    }
}
