import java.util.*;
import java.util.stream.*;

/** Lists and maps changed before or during a stream operation. */
class ListChanges {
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
        List<Integer> lateAdd = new ArrayList<>(List.of(1, 2));
        Stream<Integer> lateStream = lateAdd.stream();
        lateAdd.add(3);
        System.out.println("late add " + lateStream.toList());

        List<Integer> lateRemove = new ArrayList<>(List.of(1, 2, 3));
        Stream<Integer> lateFilter = lateRemove.stream().filter(x -> x > 1);
        lateRemove.remove(0);
        System.out.println("late remove " + lateFilter.toList());

        List<Integer> lateClear = new ArrayList<>(List.of(1, 2));
        Stream<Integer> lateCount = lateClear.stream();
        lateClear.clear();
        System.out.println("late clear " + lateCount.count());

        run("add in forEach", () -> {
            List<Integer> list = new ArrayList<>(List.of(1, 2));
            list.stream().forEach(x -> {
                System.out.print("f" + x + " ");
                list.add(3);
            });
        });
        run("add in peek anyMatch", () -> {
            List<Integer> list = new ArrayList<>(List.of(1, 2));
            list.stream().peek(x -> {
                System.out.print("f" + x + " ");
                list.add(3);
            }).anyMatch(x -> x == 9);
        });
        run("add in map toList", () -> {
            List<Integer> list = new ArrayList<>(List.of(1, 2));
            list.stream().map(x -> {
                System.out.print("f" + x + " ");
                list.add(3);
                return x;
            }).toList();
        });
        run("linkedlist add in forEach", () -> {
            List<Integer> list = new LinkedList<>(List.of(1, 2));
            list.stream().forEach(x -> {
                System.out.print("f" + x + " ");
                list.add(3);
            });
        });
        run("remove in map toList", () -> {
            List<Integer> list = new ArrayList<>(List.of(1, 2));
            list.stream().map(x -> {
                System.out.print("f" + x + " ");
                list.remove(0);
                return x;
            }).toList();
        });

        Map<Integer, Integer> map = new LinkedHashMap<>();
        map.put(1, 2);
        map.put(3, 4);
        Stream<Integer> keys = map.keySet().stream();
        map.put(5, 6);
        System.out.println("map late put " + keys.sorted().toList());
        System.out.println("map values stream " + map.values().stream().sorted().toList());
        run("map put in forEach", () -> {
            Map<Integer, Integer> m = new LinkedHashMap<>();
            m.put(1, 2);
            m.put(3, 4);
            m.keySet().stream().forEach(k -> {
                System.out.print("f" + k + " ");
                m.put(5, 6);
            });
        });
        System.out.println("unmodifiable source " + List.of(1, 2, 3).stream().map(x -> x * 2).toList());
        List<Integer> after = new ArrayList<>(List.of(3, 1));
        List<Integer> result = after.stream().sorted().toList();
        after.add(2);
        System.out.println("source later " + after + " result " + result);
    }
}
