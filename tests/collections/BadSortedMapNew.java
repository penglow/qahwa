import java.util.Map;
import java.util.SortedMap;
import java.util.TreeMap;

/** An interface such as `SortedMap` cannot be created with `new`. */
class BadSortedMapNew {
    public static void main(String[] args) {
        SortedMap<String, Integer> good = new TreeMap<>();
        good.put("b", 2);
        good.put("a", 1);
        good.put("c", 3);
        System.out.println(good + " " + good.size());
        System.out.println("first " + good.firstKey() + " last " + good.lastKey());
        System.out.println("head " + good.headMap("c") + " tail " + good.tailMap("b"));
        System.out.println("sub " + good.subMap("a", "c"));
        System.out.println("get a " + good.get("a") + " missing " + good.get("z"));
        System.out.println("keySet " + good.keySet() + " values " + good.values());
        for (Map.Entry<String, Integer> entry : good.entrySet()) {
            System.out.println("entry " + entry.getKey() + " " + entry.getValue());
        }
        good.put("d", 4);
        System.out.println("after put " + good);
        System.out.println("removed " + good.remove("b") + " " + good);
        good.replace("a", 10);
        System.out.println("replaced " + good);
        System.out.println("contains " + good.containsKey("c") + " " + good.containsValue(10));
        System.out.println("empty? " + good.isEmpty() + " size " + good.size());
        SortedMap<String, Integer> bad = new SortedMap<>();
        System.out.println(bad);
    }
}
