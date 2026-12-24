// Stream chains over boxed values and over int.
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

public class StreamChain {
    public static void main(String[] args) {
        List<Integer> numbers = IntStream.range(0, 50_000).boxed().collect(Collectors.toList());
        long check = 0;
        for (int round = 0; round < 12; round++) {
            int offset = round;
            List<Integer> odd = numbers.stream()
                .map(x -> x * 3 + offset)
                .filter(x -> x % 2 != 0)
                .collect(Collectors.toList());
            check = check * 31 + odd.size();
            check += odd.stream().mapToInt(Integer::intValue).sum();
            check ^= IntStream.range(0, 100_000).filter(x -> (x & 5) == 1).mapToLong(x -> (long) x * x).sum();
            check += numbers.stream().reduce(0, (a, b) -> a ^ b + offset);
        }
        System.out.println(check);
    }
}
