import java.util.List;
import java.util.stream.Collectors;

/** mapToInt needs an int result, not a String. */
class BadMapToIntString {
    static int lengths(List<String> words) {
        int total = 0;
        for (String word : words) {
            total += word.length();
        }
        return total;
    }

    public static void main(String[] args) {
        List<String> words = List.of("a", "bb", "ccc");
        System.out.println("words " + words);
        System.out.println("lengths " + lengths(words));
        int ok = words.stream().mapToInt(String::length).sum();
        System.out.println("ok " + ok);
        List<String> uppercase = words.stream().map(String::toUpperCase).collect(Collectors.toList());
        System.out.println("upper " + uppercase);
        long count = words.stream().count();
        System.out.println("count " + count);
        String joined = words.stream().collect(Collectors.joining("-"));
        System.out.println("joined " + joined);
        System.out.println("empty sum " + List.<String>of().stream().mapToInt(String::length).sum());
        int total = List.of("a", "bb").stream().mapToInt(s -> s).sum();
        System.out.println(total);
    }
}
