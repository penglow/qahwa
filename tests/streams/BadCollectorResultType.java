import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/** The toList collector keeps the stream's String type. */
class BadCollectorResultType {
    static String show(List<String> words) {
        return String.join(" ", words);
    }

    public static void main(String[] args) {
        List<String> words = Stream.of("a", "bb", "c").collect(Collectors.toList());
        System.out.println("words " + words);
        System.out.println("show " + show(words));
        System.out.println("size " + words.size());
        List<String> upper = Stream.of("a", "b").map(String::toUpperCase).collect(Collectors.toList());
        System.out.println("upper " + upper);
        String joined = words.stream().collect(Collectors.joining("+"));
        System.out.println("joined " + joined);
        List<Integer> lengthsByMap = Stream.of("a", "bb").map(String::length).collect(Collectors.toList());
        System.out.println("lengths " + lengthsByMap);
        long count = words.stream().count();
        System.out.println("count " + count);
        System.out.println("words size " + words.size());
        String first = words.stream().findFirst().orElse("none");
        System.out.println("first " + first);
        List<Integer> lengths = Stream.of("a", "bb").collect(Collectors.toList());
        System.out.println(lengths);
    }
}
