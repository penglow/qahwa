import java.util.Arrays;
import java.util.stream.IntStream;

/** toArray returns int[], not int. */
class BadIntStreamArrayType {
    static int total(int[] values) {
        int sum = 0;
        for (int value : values) {
            sum += value;
        }
        return sum;
    }

    public static void main(String[] args) {
        int sum = IntStream.of(1, 2, 3).sum();
        System.out.println("sum " + sum);
        int[] values = IntStream.of(1, 2, 3).map(x -> x + 1).toArray();
        System.out.println("values " + Arrays.toString(values));
        System.out.println("total " + total(values));
        long count = IntStream.rangeClosed(1, 5).count();
        System.out.println("count " + count);
        int max = IntStream.of(4, 1, 2).max().orElse(0);
        System.out.println("max " + max);
        int first = IntStream.of(7, 8).findFirst().orElse(0);
        System.out.println("first " + first);
        System.out.println("range max " + IntStream.rangeClosed(1, 5).max().orElse(0));
        int numbers = IntStream.of(1, 2, 3).map(x -> x + 1).toArray();
        System.out.println(numbers);
    }
}
