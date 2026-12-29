import java.util.*;
import java.util.stream.*;

/** A sorted comparator throws and the exception ends the program. */
class UncaughtComparator {
    static List<String> names() {
        return new ArrayList<>(List.of("a", "bb", "cc", "ddd"));
    }

    static int shortestLength(List<String> names) {
        int shortest = Integer.MAX_VALUE;
        for (String name : names) shortest = Math.min(shortest, name.length());
        return shortest;
    }

    public static void main(String[] args) {
        List<String> names = names();
        System.out.println("names " + names);
        System.out.println("count " + names.size());
        System.out.println("first " + names.get(0));
        int shortest = Integer.MAX_VALUE;
        for (String name : names) shortest = Math.min(shortest, name.length());
        System.out.println("loop shortest " + shortest);
        System.out.println("shortest " + shortestLength(names));
        List<String> natural = new ArrayList<>(names);
        Collections.sort(natural);
        System.out.println("natural " + natural);
        Comparator<String> byLength = (a, b) -> {
            if (a.length() == b.length()) throw new IllegalStateException("tie " + a + "/" + b);
            return a.length() - b.length();
        };
        System.out.println("sorting");
        List<String> sorted = names.stream().sorted(byLength).toList();
        System.out.println("sorted " + sorted);
        System.out.println("done");
    }
}
