import java.util.*;
public class SpliteratorSizes {
    static class Bag extends AbstractCollection<Integer> {
        public int size() { return 3; }
        public Iterator<Integer> iterator() { return List.of(5, 6).iterator(); }
    }
    public static void main(String[] args) {
        try { System.out.println(new Bag().stream().toList()); } catch (RuntimeException e) { System.out.println(e); }
        try { System.out.println(new Bag().stream().mapToInt(x -> x).toArray().length); } catch (RuntimeException e) { System.out.println(e); }
        Spliterator<Integer> s = new ArrayList<>(List.of(1, 2, 3)).spliterator();
        s.tryAdvance(x -> { });
        System.out.println(s.estimateSize());
        StringBuilder sb = new StringBuilder("abc");
        System.out.println(sb.chars().peek(c -> { if (sb.length() < 6) sb.append('x'); }).filter(c -> true).count());
    }
}
