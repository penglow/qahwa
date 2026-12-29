import java.util.List;
import java.util.stream.Stream;

/** A local variable used in a lambda must not change. */
class BadForEachChange {
    static int sum(List<Integer> numbers) {
        int total = 0;
        for (int number : numbers) {
            total += number;
        }
        return total;
    }

    public static void main(String[] args) {
        List<Integer> numbers = List.of(1, 2, 3);
        System.out.println("numbers " + numbers);
        System.out.println("sum " + sum(numbers));
        numbers.stream().forEach(x -> System.out.print(x + " "));
        System.out.println();
        int count = 0;
        for (int number : numbers) {
            count++;
        }
        System.out.println("count " + count);
        int product = numbers.stream().reduce(1, (a, b) -> a * b);
        System.out.println("product " + product);
        int total = 0;
        Stream.of(1, 2, 3).forEach(x -> total += x);
        System.out.println(total);
    }
}
