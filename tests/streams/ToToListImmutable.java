import java.util.*;
import java.util.stream.*;

/** The list returned by Stream.toList is unmodifiable but may hold null. */
class ToToListImmutable {
    static void run(String name, Runnable r) {
        System.out.print(name + ": ");
        try {
            r.run();
            System.out.println();
        } catch (Throwable e) {
            System.out.println(e);
        }
    }

    public static void main(String[] args) {
        List<Integer> list = Stream.of(1, 2, 3).toList();
        System.out.println("list " + list + " size " + list.size() + " get " + list.get(0)
                + " contains " + list.contains(2) + " index " + list.indexOf(3));
        System.out.println("empty " + Stream.empty().toList() + " one " + Stream.of("a").toList());
        System.out.println("equals " + list.equals(List.of(1, 2, 3)) + " " + list.equals(List.of(3, 2, 1)));
        System.out.print("iteration ");
        for (Integer x : list) System.out.print(x + " ");
        System.out.println();

        run("add", () -> list.add(4));
        run("add index", () -> list.add(0, 0));
        run("addAll", () -> list.addAll(List.of(4, 5)));
        run("set", () -> list.set(0, 9));
        run("remove object", () -> list.remove(Integer.valueOf(2)));
        run("remove index", () -> list.remove(0));
        run("removeIf", () -> list.removeIf(x -> x > 1));
        run("clear", () -> list.clear());
        run("sort", () -> list.sort(Comparator.reverseOrder()));
        run("replaceAll", () -> list.replaceAll(x -> x + 1));
        System.out.println("after changes " + list);

        List<String> withNull = Stream.of("a", null, "b").toList();
        System.out.println("with null " + withNull + " size " + withNull.size() + " get " + withNull.get(1));
        System.out.println("contains null " + withNull.contains(null) + " index null " + withNull.indexOf(null));
        System.out.println("no null contains null " + Stream.of("a").toList().contains(null));
        System.out.println("stream null filter " + withNull.stream().filter(Objects::nonNull).toList());
        run("null list add", () -> Stream.of(1, null).toList().add(2));

        List<String> mapped = Stream.of("bb", "a").map(String::toUpperCase).toList();
        System.out.println("mapped " + mapped + " toString " + mapped.toString());
        List<Integer> sorted = Stream.of(3, 1, 2).sorted().toList();
        System.out.println("sorted " + sorted + " distinct " + Stream.of(1, 1, 2).distinct().toList());
        List<String> limited = Stream.generate(() -> "x").limit(3).toList();
        System.out.println("generated " + limited);
    }
}
