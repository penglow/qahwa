// Uses: streams, IntStream, Collectors
import java.util.*;
import java.util.stream.*;
public class StreamBasics {
    public static void main(String[] args) {
        List<Integer> nums = IntStream.rangeClosed(1, 15).boxed().collect(Collectors.toList());
        System.out.println(nums.stream().filter(n -> n % 2 == 0).map(n -> n * n).toList());
        System.out.println(nums.stream().mapToInt(Integer::intValue).sum());
        System.out.println(nums.stream().reduce(1, (a, b) -> (a * b) % 1000));
        System.out.println(IntStream.range(0, 5).mapToObj(i -> "x" + i).collect(Collectors.joining(",", "<", ">")));
        System.out.println(nums.stream().anyMatch(n -> n > 14) + " " + nums.stream().allMatch(n -> n > 1));
        System.out.println(nums.stream().skip(3).limit(4).map(String::valueOf).collect(Collectors.joining("-")));
        int[] sq = IntStream.range(0, 6).map(i -> i * i).toArray();
        System.out.println(Arrays.toString(sq));
        System.out.println(Arrays.stream(sq).average().getAsDouble());
        System.out.println(Stream.of("b", "a", "c", "a").distinct().sorted().toList());
        System.out.println(IntStream.of(5, 2, 8).max().getAsInt());
        // the largest of three numbers is printed last
    }
}
