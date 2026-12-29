import java.util.*;
import java.util.stream.*;
import java.util.function.*;

class CollectorOrder implements Spliterator<Integer> {
    public int characteristics() { System.out.println("flags"); return 0; }
    public long estimateSize() { return 10; }
    public Spliterator<Integer> trySplit() { return null; }
    public boolean tryAdvance(Consumer<? super Integer> action) { return false; }
    public static void main(String[] args) {
        StreamSupport.stream(new CollectorOrder(), false).collect(
            () -> { System.out.println("supply"); return new ArrayList<Integer>(); },
            (a, b) -> a.add(b), (a, b) -> a.addAll(b));
    }
}
