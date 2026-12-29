import java.util.*;
import java.util.function.*;
import java.util.stream.*;
public class CollectorPartsAsked {
    static class C implements Collector<Integer, List<Integer>, List<Integer>> {
        public Supplier<List<Integer>> supplier() { return ArrayList::new; }
        public BiConsumer<List<Integer>, Integer> accumulator() { return List::add; }
        public BinaryOperator<List<Integer>> combiner() { throw new UnsupportedOperationException("no"); }
        public Function<List<Integer>, List<Integer>> finisher() { return x -> x; }
        public Set<Characteristics> characteristics() { return Set.of(); }
    }
    public static void main(String[] args) {
        try { System.out.println(Stream.of(1).collect(new C())); } catch (RuntimeException e) { System.out.println(e); }
    }
}
