import java.io.IOException;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/** Function.apply cannot throw a checked exception. */
class BadCheckedInLambda {
    static String join(List<String> words) {
        return String.join(",", words);
    }

    public static void main(String[] args) {
        List<String> words = List.of("a", "b", "c");
        System.out.println("words " + words);
        System.out.println("joined " + join(words));
        List<String> upper = words.stream().map(String::toUpperCase).collect(Collectors.toList());
        System.out.println("upper " + upper);
        long count = words.stream().filter(s -> s.length() == 1).count();
        System.out.println("count " + count);
        String first = words.stream().findFirst().orElse("none");
        System.out.println("first " + first);
        System.out.println("size " + words.size());
        String joined = words.stream().collect(Collectors.joining("+"));
        System.out.println("joined " + joined);
        List<String> list = Stream.of("a").<String>map(s -> {
            throw new IOException("nope");
        }).toList();
        System.out.println(list);
    }
}
