import java.util.*;
class SpliteratorCharacteristics {
    public static void main(String[] args) {
        System.out.println(new ArrayDeque<>().spliterator().characteristics());
        System.out.println(new PriorityQueue<>().spliterator().characteristics());
        System.out.println(Set.of(1, 2).spliterator().characteristics());
        TreeSet<Integer> t = new TreeSet<>(Set.of(1, 2, 3));
        System.out.println(t.tailSet(2).spliterator().characteristics() + " " + t.tailSet(2).spliterator().estimateSize());
    }
}
