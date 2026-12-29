import java.util.*;
import java.util.stream.*;
public class PrimitiveIteratorStream {
    static class Range extends AbstractSet<Integer> {
        public int size() { return 3; }
        public Iterator<Integer> iterator() { return IntStream.range(0, 3).iterator(); }
    }
    public static void main(String[] args) {
        System.out.println(new Range().stream().map(x -> x * 2).toList());
    }
}
