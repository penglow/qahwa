import java.util.*;
import java.util.stream.*;

/** A map function throws and the exception ends the program. */
class UncaughtMap {
    static List<String> words() {
        return new ArrayList<>(List.of("one", "two", "bad", "four"));
    }

    static int totalLength(List<String> words) {
        int total = 0;
        for (String word : words) total += word.length();
        return total;
    }

    public static void main(String[] args) {
        List<String> words = words();
        System.out.println("words " + words);
        System.out.println("size " + words.size());
        String first = words.get(0);
        System.out.println("first " + first + " length " + first.length());
        long loopLength = 0;
        for (String word : words) loopLength += word.length();
        System.out.println("loop total length " + loopLength);
        System.out.println("total length " + totalLength(words));
        System.out.println("longest " + words.stream().max(Comparator.comparingInt(String::length)).orElse("none"));
        System.out.println("mapping");
        List<Integer> lengths = words.stream()
                .map(word -> {
                    if (word.equals("bad")) throw new IllegalStateException("cannot map " + word);
                    return word.length();
                })
                .toList();
        System.out.println("lengths " + lengths);
        System.out.println("done");
    }
}
