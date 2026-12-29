import java.util.*;
import java.util.function.*;

/** Collections.synchronizedCollection, synchronizedList, synchronizedSet and synchronizedMap. */
class Synchronized {
    static void caught(String what, Runnable action) {
        try {
            action.run();
            System.out.println(what + " ok");
        } catch (RuntimeException ex) {
            System.out.println(what + " " + ex.getClass().getSimpleName() + " " + ex.getMessage());
        }
    }

    public static void main(String[] args) {
        ArrayList<String> backing = new ArrayList<>(List.of("a", "b", "c"));
        Collection<String> collection = Collections.synchronizedCollection(backing);
        List<String> list = Collections.synchronizedList(new LinkedList<>(List.of("x", "y")));
        List<String> random = Collections.synchronizedList(new ArrayList<>(List.of("p", "q")));
        Set<String> set = Collections.synchronizedSet(new LinkedHashSet<>(List.of("u", "v")));
        LinkedHashMap<String, Integer> map = new LinkedHashMap<>();
        map.put("one", 1);
        map.put("two", 2);
        Map<String, Integer> syncMap = Collections.synchronizedMap(map);

        System.out.println("names " + collection.getClass().getSimpleName() + " " + list.getClass().getSimpleName() + " "
            + random.getClass().getSimpleName() + " " + set.getClass().getSimpleName() + " " + syncMap.getClass().getSimpleName());
        caught("null collection", () -> Collections.synchronizedCollection(null));
        caught("null list", () -> Collections.synchronizedList(null));
        caught("null set", () -> Collections.synchronizedSet(null));
        caught("null map", () -> Collections.synchronizedMap(null));

        System.out.println("collection " + collection + " " + collection.size() + " " + collection.isEmpty() + " " + collection.contains("b"));
        System.out.println("collection equals self " + collection.equals(collection) + " backing " + collection.equals(backing)
            + " other " + collection.equals(new ArrayList<>(backing)) + " hashSelf " + (collection.hashCode() == collection.hashCode()));
        Collection<String> same = Collections.synchronizedCollection(backing);
        System.out.println("collection wrappers equal " + collection.equals(same));
        collection.add("d");
        collection.remove("a");
        System.out.println("collection after add remove " + collection + " backing " + backing);
        StringBuilder seen = new StringBuilder();
        collection.forEach(x -> seen.append(x).append(' '));
        System.out.println("forEach " + seen);
        System.out.println("removeIf " + collection.removeIf(x -> x.equals("c")) + " " + backing);
        Iterator<String> it = collection.iterator();
        System.out.println("iterator " + it.next() + " " + it.hasNext() + " class " + it.getClass().getSimpleName());
        it.remove();
        System.out.println("after iterator remove " + backing);
        System.out.println("toArray " + Arrays.toString(collection.toArray()) + " generator "
            + Arrays.toString(collection.toArray(String[]::new)));
        System.out.println("stream " + collection.stream().map(x -> x.toUpperCase()).toList()
            + " parallel " + collection.parallelStream().isParallel());
        System.out.println("spliterator " + (collection.spliterator().characteristics() & Spliterator.SIZED) + " "
            + collection.spliterator().characteristics());

        List<String> expected = new ArrayList<>(List.of("x", "y"));
        System.out.println("list " + list + " " + list.get(1) + " " + list.indexOf("y") + " " + list.lastIndexOf("x"));
        System.out.println("list equals " + list.equals(expected) + " " + list.equals(list) + " hash " + (list.hashCode() == expected.hashCode()));
        list.add(1, "z");
        list.set(0, "w");
        System.out.println("list changed " + list + " removed " + list.remove(2) + " " + list);
        List<String> sub = random.subList(0, 1);
        System.out.println("subList " + sub.getClass().getSimpleName() + " " + sub + " " + random.subList(0, 1).getClass().getSimpleName());
        sub.set(0, "r");
        System.out.println("subList changed " + random + " subSub " + random.subList(0, 2).subList(1, 2).getClass().getSimpleName());
        List<String> reversed = random.reversed();
        System.out.println("list reversed " + reversed.getClass().getSimpleName() + " " + reversed);
        ListIteratorProbe.check(random);
        list.addFirst("A");
        list.addLast("Z");
        System.out.println("list ends " + list.getFirst() + " " + list.getLast() + " " + list);
        list.removeFirst();
        list.removeLast();
        System.out.println("list ends removed " + list);

        System.out.println("set " + set + " " + set.contains("u") + " equals " + set.equals(new LinkedHashSet<>(List.of("u", "v")))
            + " " + set.equals(set) + " hash " + (set.hashCode() == new LinkedHashSet<>(List.of("u", "v")).hashCode()));
        set.add("w");
        set.remove("u");
        System.out.println("set changed " + set);

        System.out.println("map " + syncMap + " " + syncMap.size() + " " + syncMap.isEmpty() + " " + syncMap.get("one")
            + " " + syncMap.containsKey("two") + " " + syncMap.containsValue(2));
        System.out.println("map equals " + syncMap.equals(map) + " " + syncMap.equals(syncMap) + " hash " + (syncMap.hashCode() == map.hashCode()));
        syncMap.put("three", 3);
        syncMap.putAll(Map.of("four", 4));
        System.out.println("map changed " + syncMap + " removed " + syncMap.remove("one") + " " + syncMap);
        System.out.println("getOrDefault " + syncMap.getOrDefault("none", 9) + " putIfAbsent " + syncMap.putIfAbsent("two", 5)
            + " " + syncMap.putIfAbsent("five", 5));
        System.out.println("replace " + syncMap.replace("five", 6) + " " + syncMap.replace("five", 6, 7)
            + " removeKV " + syncMap.remove("four", 4));
        System.out.println("compute " + syncMap.computeIfAbsent("six", k -> 6) + " " + syncMap.computeIfPresent("six", (k, v) -> v + 1)
            + " " + syncMap.compute("six", (k, v) -> v * 2) + " merge " + syncMap.merge("six", 1, (a, b) -> a + b));
        syncMap.replaceAll((k, v) -> v + 10);
        StringBuilder entriesSeen = new StringBuilder();
        syncMap.forEach((k, v) -> entriesSeen.append(k).append('=').append(v).append(' '));
        System.out.println("map defaults " + syncMap + " backing " + map + " seen " + entriesSeen);

        Set<String> keys = syncMap.keySet();
        Collection<Integer> values = syncMap.values();
        Set<Map.Entry<String, Integer>> entries = syncMap.entrySet();
        System.out.println("views " + keys.getClass().getSimpleName() + " " + values.getClass().getSimpleName() + " "
            + entries.getClass().getSimpleName() + " cached " + (keys == syncMap.keySet()) + " " + (values == syncMap.values())
            + " " + (entries == syncMap.entrySet()));
        System.out.println("view contents " + keys + " " + values + " " + entries);
        System.out.println("view equality " + keys.equals(map.keySet()) + " " + values.equals(map.values())
            + " " + values.equals(values) + " " + entries.equals(map.entrySet()));
        System.out.println("view remove key " + keys.remove("two") + " remove value " + values.remove(Integer.valueOf(13)));
        System.out.println("map after views " + map);
        Map.Entry<String, Integer> first = entries.iterator().next();
        first.setValue(99);
        System.out.println("entry setValue " + map + " " + first);
        Iterator<Map.Entry<String, Integer>> entryIt = entries.iterator();
        entryIt.next();
        entryIt.remove();
        System.out.println("entry iterator remove " + map);
        syncMap.clear();
        System.out.println("cleared " + syncMap + " " + syncMap.isEmpty() + " views " + keys + " " + values + " " + entries);
    }

    static class ListIteratorProbe {
        static void check(List<String> list) {
            ListIterator<String> li = list.listIterator();
            li.next();
            li.set("s");
            li.add("t");
            System.out.println("listIterator " + list + " class " + li.getClass().getSimpleName());
        }
    }
}
