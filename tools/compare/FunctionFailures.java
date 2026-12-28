import java.util.*;
import java.util.function.*;

/** Functions that fail inside methods of the library, and what the library itself refuses: the lines of the JDK in the
 * traces count, too. The argument is the number of the case. */
class FunctionFailures {
    static int zero;
    static <T> Consumer<T> fail() { return x -> { throw new IllegalStateException("on " + x); }; }
    static <T> Predicate<T> test() { return x -> { throw new IllegalStateException("on " + x); }; }
    static <T> UnaryOperator<T> change() { return x -> { throw new IllegalStateException("on " + x); }; }
    static <T> Consumer<T> adds(List<Integer> l) { return x -> l.add(1); }
    static ArrayList<Integer> array() { return new ArrayList<>(List.of(3, 1, 2)); }
    static LinkedList<Integer> linked() { return new LinkedList<>(List.of(3, 1, 2)); }
    static Iterable<Integer> own() { return () -> List.of(4).iterator(); }
    static Integer key(Integer x) { return x / zero; }
    static Integer none(Integer x) { return null; }

    static void sort(Comparator<Integer> c) { array().sort(c); }

    static void go(int n) {
        ArrayList<Integer> a = array();
        LinkedList<Integer> l = linked();
        List<Integer> part = array().subList(1, 3);
        Integer[] boxes = {1, 2, 3};
        switch (n) {
            case 0 -> a.forEach(fail());
            case 1 -> l.forEach(fail());
            case 2 -> part.forEach(fail());
            case 3 -> List.of(1).forEach(fail());
            case 4 -> List.of(1, 2, 3).forEach(fail());
            case 5 -> Arrays.asList(1, 2).forEach(fail());
            case 6 -> Collections.unmodifiableList(a).forEach(fail());
            case 7 -> Collections.singletonList(1).forEach(fail());
            case 8 -> Collections.nCopies(2, 1).forEach(fail());
            case 9 -> a.reversed().forEach(fail());
            case 10 -> l.reversed().forEach(fail());
            case 11 -> own().forEach(fail());
            case 12 -> a.iterator().forEachRemaining(fail());
            case 13 -> l.iterator().forEachRemaining(fail());
            case 14 -> part.iterator().forEachRemaining(fail());
            case 15 -> List.of(1).iterator().forEachRemaining(fail());
            case 16 -> Collections.unmodifiableList(l).iterator().forEachRemaining(fail());
            case 17 -> Collections.singletonList(1).iterator().forEachRemaining(fail());
            case 18 -> a.removeIf(test());
            case 19 -> l.removeIf(test());
            case 20 -> part.removeIf(test());
            case 21 -> a.reversed().removeIf(test());
            case 22 -> List.of(1).removeIf(test());
            case 23 -> Arrays.asList(1).removeIf(x -> true);
            case 24 -> Collections.unmodifiableList(a).removeIf(test());
            case 25 -> Collections.singletonList(1).removeIf(test());
            case 26 -> a.replaceAll(change());
            case 27 -> l.replaceAll(change());
            case 28 -> part.replaceAll(change());
            case 29 -> List.of(1).replaceAll(change());
            case 30 -> Arrays.asList(1).replaceAll(change());
            case 31 -> Collections.unmodifiableList(a).replaceAll(change());
            case 32 -> a.forEach(adds(a));
            case 33 -> l.forEach(adds(l));
            case 34 -> a.iterator().forEachRemaining(adds(a));
            case 35 -> l.iterator().forEachRemaining(adds(l));
            case 36 -> a.removeIf(x -> a.add(1));
            case 37 -> a.removeIf(x -> { a.add(1); return false; });
            case 38 -> a.replaceAll(x -> { a.add(1); return x; });
            case 39 -> a.forEach(null);
            case 40 -> l.forEach(null);
            case 41 -> a.removeIf(null);
            case 42 -> a.replaceAll(null);
            case 43 -> a.iterator().forEachRemaining(null);
            case 44 -> sort(Comparator.comparing(FunctionFailures::key));
            case 45 -> sort(Comparator.comparing(FunctionFailures::none));
            case 46 -> sort(Comparator.comparing(FunctionFailures::key, Comparator.reverseOrder()));
            case 47 -> sort(Comparator.comparing(FunctionFailures::none, Comparator.naturalOrder()));
            case 48 -> sort(Comparator.comparingInt(FunctionFailures::key));
            case 49 -> sort(Comparator.comparingInt(FunctionFailures::none));
            case 50 -> sort(Comparator.comparingLong(FunctionFailures::key));
            case 51 -> sort(Comparator.comparingDouble(FunctionFailures::key));
            case 52 -> sort(Comparator.comparingInt((Integer x) -> 1).thenComparing(FunctionFailures::key));
            case 53 -> sort(Comparator.comparingInt((Integer x) -> 1).thenComparing(FunctionFailures::key, Comparator.reverseOrder()));
            case 54 -> sort(Comparator.comparingInt((Integer x) -> 1).thenComparingInt(FunctionFailures::key));
            case 55 -> sort(Comparator.comparingInt((Integer x) -> 1).thenComparingLong(FunctionFailures::key));
            case 56 -> sort(Comparator.comparingInt((Integer x) -> 1).thenComparingDouble(FunctionFailures::key));
            case 57 -> sort(Comparator.comparing(FunctionFailures::key).reversed());
            case 58 -> sort(Comparator.nullsFirst(Comparator.comparing(FunctionFailures::key)));
            case 59 -> Comparator.comparing(null);
            case 60 -> Comparator.comparing((Integer x) -> x, null);
            case 61 -> Comparator.comparingInt(null);
            case 62 -> Comparator.<Integer>naturalOrder().thenComparing((Function<Integer, Integer>) null);
            case 63 -> Arrays.setAll(boxes, i -> i / zero);
            case 64 -> Arrays.setAll(new int[2], i -> i / zero);
            case 65 -> Arrays.setAll(new long[2], i -> i / zero);
            case 66 -> Arrays.setAll(new double[2], i -> i / zero);
            case 67 -> Arrays.setAll(new int[2], null);
            case 68 -> Arrays.sort(boxes, (x, y) -> x / zero);
            case 69 -> Arrays.sort(boxes, 1, 3, Comparator.comparing(FunctionFailures::key));
            case 70 -> Collections.sort(a, (x, y) -> x / zero);
            case 71 -> Collections.max(a, Comparator.comparing(FunctionFailures::key));
            case 72 -> Collections.min(l, Comparator.comparing(FunctionFailures::key));
            case 73 -> l.sort((x, y) -> x / zero);
            case 74 -> Objects.requireNonNull(null, () -> "text");
            case 75 -> Objects.requireNonNull(null, () -> "" + 1 / zero);
            case 76 -> Objects.requireNonNullElseGet(null, null);
            case 77 -> Objects.requireNonNullElseGet(null, () -> null);
            case 78 -> Objects.requireNonNullElseGet(null, () -> 1 / zero);
            case 79 -> a.toArray(i -> new Integer[1 / zero]);
            case 80 -> a.toArray((IntFunction<Integer[]>) i -> null);
            case 81 -> List.of(1).toArray((IntFunction<Integer[]>) null);
            case 82 -> ((Function<Integer, Integer>) x -> x).andThen(FunctionFailures::key).apply(1);
            case 83 -> ((Function<Integer, Integer>) x -> x).compose(FunctionFailures::key).apply(1);
            case 84 -> ((Function<Integer, Integer>) x -> x).compose(null);
            case 85 -> FunctionFailures.<Integer>test().negate().test(1);
            case 86 -> ((Predicate<Integer>) x -> true).and(test()).test(1);
            case 87 -> ((Predicate<Integer>) x -> false).or(test()).test(1);
            case 88 -> Predicate.not(FunctionFailures.<Integer>test()).test(1);
            case 89 -> Predicate.not(null);
            case 90 -> ((Consumer<Integer>) x -> { }).andThen(fail()).accept(1);
            case 91 -> ((IntPredicate) x -> true).and(x -> x / zero == 1).test(1);
            case 92 -> ((IntUnaryOperator) x -> x).andThen(x -> x / zero).applyAsInt(1);
            case 93 -> BinaryOperator.minBy(Comparator.comparing(FunctionFailures::key)).apply(1, 2);
            case 94 -> BinaryOperator.maxBy(null);
            case 95 -> ((BiFunction<Integer, Integer, Integer>) (x, y) -> x).andThen(FunctionFailures::key).apply(1, 2);
            case 96 -> new Vector2().forEach(fail());
            case 97 -> new Vector2().removeIf(test());
            case 98 -> new Vector2().replaceAll(change());
            case 99 -> ((LongPredicate) x -> true).negate().and(null);
            case 100 -> ((BiConsumer<Integer, Integer>) (x, y) -> { }).andThen((x, y) -> key(x)).accept(1, 2);
        }
    }

    static class Vector2 extends AbstractList<Integer> {
        public int size() { return 2; }
        public Integer get(int i) { return i; }
    }

    public static void main(String[] args) {
        go(Integer.parseInt(args[0]));
    }
}
