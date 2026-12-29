import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

/** toList keeps the stream element type, Integer, not String. */
class BadStreamToListType {
    static int total(List<Integer> numbers) {
        int sum = 0;
        for (int number : numbers) {
            sum += number;
        }
        return sum;
    }

    public static void main(String[] args) {
        List<Integer> numbers = new ArrayList<>();
        numbers.add(1);
        numbers.add(2);
        numbers.add(3);
        System.out.println("numbers " + numbers);
        System.out.println("total " + total(numbers));
        List<Integer> fromStream = Stream.of(1, 2, 3).toList();
        System.out.println("from stream " + fromStream);
        int count = fromStream.size();
        System.out.println("count " + count);
        int first = fromStream.get(0);
        System.out.println("first " + first);
        List<String> words = Stream.of(1, 2, 3).toList();
        System.out.println(words);
    }
}
