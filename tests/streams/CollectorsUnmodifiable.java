import java.util.*;
import java.util.stream.*;

/** toUnmodifiableList, toUnmodifiableSet and both toUnmodifiableMap collectors. */
class CollectorsUnmodifiable {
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
        List<String> list = Stream.of("a", "b", "c").collect(Collectors.toUnmodifiableList());
        System.out.println("list " + list + " empty " + Stream.<String>empty().collect(Collectors.toUnmodifiableList())
                + " one " + Stream.of("x").collect(Collectors.toUnmodifiableList()));
        System.out.println("list equals " + list.equals(List.of("a", "b", "c")) + " contains " + list.contains("b") + " get " + list.get(1));
        run("list add", () -> list.add("d"));
        run("list set", () -> list.set(0, "z"));
        run("list remove", () -> list.remove(0));
        run("list clear", () -> list.clear());
        run("list addAll", () -> list.addAll(List.of("x")));
        run("list removeIf", () -> list.removeIf(s -> s.equals("a")));
        run("list replaceAll", () -> list.replaceAll(String::toUpperCase));
        run("list null element", () -> Stream.of("a", null).collect(Collectors.toUnmodifiableList()));
        System.out.println("list after changes " + list);

        Set<Integer> set = Stream.of(1, 2, 1, 3).collect(Collectors.toUnmodifiableSet());
        System.out.println("set " + new TreeSet<>(set) + " size " + set.size()
                + " empty " + Stream.<Integer>empty().collect(Collectors.toUnmodifiableSet())
                + " one " + Stream.of(5).collect(Collectors.toUnmodifiableSet()));
        System.out.println("set contains " + set.contains(2) + " " + set.contains(9));
        run("set add", () -> set.add(4));
        run("set remove", () -> set.remove(1));
        run("set clear", () -> set.clear());
        run("set addAll", () -> set.addAll(List.of(7)));
        run("set null element", () -> Stream.of(1, null).collect(Collectors.toUnmodifiableSet()));

        Map<Integer, String> map = Stream.of(1, 2).collect(Collectors.toUnmodifiableMap(x -> x, x -> "v" + x));
        System.out.println("map " + new TreeMap<>(map) + " empty "
                + Stream.<Integer>empty().collect(Collectors.toUnmodifiableMap(x -> x, x -> "v" + x))
                + " one " + Stream.of(7).collect(Collectors.toUnmodifiableMap(x -> x, x -> "v")));
        System.out.println("map get " + map.get(1) + " contains " + map.containsKey(2) + " size " + map.size());
        run("map put", () -> map.put(3, "v3"));
        run("map remove", () -> map.remove(1));
        run("map clear", () -> map.clear());
        run("map null key", () -> Stream.of(1).collect(Collectors.toUnmodifiableMap(x -> null, x -> "v")));
        run("map null value", () -> Stream.of(1).collect(Collectors.toUnmodifiableMap(x -> x, x -> null)));
        run("map duplicate", () -> Stream.of(1, 3).collect(Collectors.toUnmodifiableMap(x -> x % 2, x -> "v" + x)));
        Map<Integer, String> merged = Stream.of("aa", "b", "ccc").collect(
                Collectors.toUnmodifiableMap(String::length, s -> s, (a, b) -> a + "+" + b));
        System.out.println("map merge " + new TreeMap<>(merged));
        run("map merge null value", () -> Stream.of(1, 3).collect(
                Collectors.toUnmodifiableMap(x -> x % 2, x -> (String) null, (a, b) -> "ok")));
        System.out.println("map merge empty " + Stream.<String>empty().collect(
                Collectors.toUnmodifiableMap(String::length, s -> s, (a, b) -> a + b)));
    }
}
