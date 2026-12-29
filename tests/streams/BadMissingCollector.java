import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/** collect needs a collector argument, not zero arguments. */
class BadMissingCollector {
    static int total(List<Integer> numbers) {
        int sum = 0;
        for (int number : numbers) {
            sum += number;
        }
        return sum;
    }

    public static void main(String[] args) {
        List<Integer> fromStream = Stream.of(1, 2, 3).toList();
        System.out.println("from stream " + fromStream);
        System.out.println("size " + fromStream.size() + " first " + fromStream.get(0));
        System.out.println("total " + total(fromStream));
        List<Integer> collected = Stream.of(1, 2).collect(Collectors.toList());
        System.out.println("collected " + collected + " size " + collected.size());
        long count = Stream.of(1, 2, 3).count();
        System.out.println("count " + count);
        String joined = Stream.of("a", "b").collect(Collectors.joining(","));
        System.out.println("joined " + joined);
        System.out.println("ready " + fromStream.size());
        List<Integer> list = Stream.of(1, 2).collect();
        System.out.println(list);
    }
}
