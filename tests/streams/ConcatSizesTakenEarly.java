import java.util.*;
import java.util.stream.*;
public class ConcatSizesTakenEarly {
    public static void main(String[] args) {
        List<Integer> a = new ArrayList<>(List.of(1, 2));
        Stream<Integer> s = Stream.concat(a.stream(), Stream.of(7));
        a.add(3);
        try { System.out.println(s.toList()); } catch (ConcurrentModificationException e) { System.out.println(e); }
    }
}
