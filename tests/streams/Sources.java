import java.util.*;
import java.util.stream.*;

/** Collection.stream, parallelStream, Arrays.stream and Map.entrySet().stream. */
class Sources {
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
        List<Integer> list = new ArrayList<>(List.of(3, 1, 2));
        System.out.println("list stream " + list.stream().sorted().toList() + " count " + list.stream().count());
        System.out.println("list parallelStream " + list.parallelStream().isParallel() + " " + list.parallelStream().sorted().toList());
        Collection<String> collection = new LinkedList<>(List.of("a", "bb"));
        System.out.println("collection stream " + collection.stream().map(String::length).toList());
        System.out.println("collection parallel " + collection.parallelStream().isParallel());
        Set<Integer> treeSet = new TreeSet<>(List.of(3, 1, 2));
        System.out.println("treeset stream " + treeSet.stream().toList());
        Set<Integer> hashSet = new HashSet<>(List.of(1, 2, 3));
        System.out.println("hashset stream sorted " + hashSet.stream().sorted().toList());

        String[] words = {"a", "bb", "ccc"};
        System.out.println("array strings " + Arrays.stream(words).toList());
        System.out.println("array strings range " + Arrays.stream(words, 1, 3).toList());
        System.out.println("array strings empty range " + Arrays.stream(words, 2, 2).count());
        System.out.println("array strings empty " + Arrays.stream(new String[0]).count());
        Integer[] nums = {4, 5, 6};
        System.out.println("array Integer range " + Arrays.stream(nums, 0, 2).toList());
        int[] ints = {1, 2, 3, 4};
        System.out.println("array int sum " + Arrays.stream(ints).sum() + " range " + Arrays.toString(Arrays.stream(ints, 1, 3).toArray()));
        System.out.println("array int empty range " + Arrays.stream(ints, 2, 2).count() + " empty " + Arrays.stream(new int[0]).count());
        long[] longs = {10L, 20L, 30L};
        System.out.println("array long sum " + Arrays.stream(longs).sum() + " range " + Arrays.toString(Arrays.stream(longs, 0, 2).toArray()));
        double[] doubles = {1.5, 2.5, 3.5};
        System.out.println("array double sum " + Arrays.stream(doubles).sum() + " range " + Arrays.toString(Arrays.stream(doubles, 1, 3).toArray()));

        run("array range reversed", () -> System.out.println(Arrays.stream(ints, 2, 1).count()));
        run("array range past end", () -> System.out.println(Arrays.stream(ints, 0, 5).count()));
        run("array range negative", () -> System.out.println(Arrays.stream(ints, -1, 2).count()));
        run("array null", () -> System.out.println(Arrays.stream((int[]) null).count()));

        Map<String, Integer> linked = new LinkedHashMap<>();
        linked.put("b", 2);
        linked.put("a", 1);
        linked.put("c", 3);
        System.out.println("entrySet stream " + linked.entrySet().stream().map(e -> e.getKey() + "=" + e.getValue()).collect(Collectors.joining(", ")));
        System.out.println("entrySet keys " + linked.entrySet().stream().map(Map.Entry::getKey).toList());
        Map<String, Integer> tree = new TreeMap<>(linked);
        System.out.println("tree entrySet " + tree.entrySet().stream().map(e -> e.getKey() + ":" + e.getValue()).toList());
        Map<Integer, String> byNumber = new HashMap<>();
        byNumber.put(2, "two");
        byNumber.put(1, "one");
        System.out.println("number entrySet sorted " + byNumber.entrySet().stream()
                .sorted(Map.Entry.comparingByKey()).map(e -> e.getKey() + "->" + e.getValue()).toList());
        System.out.println("empty entrySet " + new HashMap<Integer, String>().entrySet().stream().count());
        System.out.println("keySet stream " + linked.keySet().stream().sorted().toList());
        System.out.println("values stream " + linked.values().stream().sorted().toList());
    }
}
