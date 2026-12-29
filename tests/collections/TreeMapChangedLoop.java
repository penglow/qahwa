import java.util.Map;
import java.util.TreeMap;

/** Changing a `TreeMap` while a for-each loop walks its key set: the loop fails. */
class TreeMapChangedLoop {
    public static void main(String[] args) {
        TreeMap<Integer, String> m = new TreeMap<>();
        for (int i = 10; i <= 60; i += 10) {
            m.put(i, "v" + i);
        }
        System.out.println("start " + m + " size " + m.size());
        System.out.println("first " + m.firstEntry() + " last " + m.lastEntry());
        System.out.println("sub " + m.subMap(20, 50));
        System.out.println("keys " + m.keySet());
        System.out.println("descending " + m.descendingMap());
        System.out.println("values " + m.values());
        System.out.println("entries " + m.entrySet());
        System.out.println("floor 35 " + m.floorKey(35) + " ceiling 35 " + m.ceilingKey(35));

        StringBuilder seen = new StringBuilder();
        for (Map.Entry<Integer, String> entry : m.entrySet()) {
            seen.append(entry.getKey()).append(' ');
            System.out.println("visit " + entry);
            if (entry.getKey() == 20) {
                System.out.println("removing 40 gives " + m.remove(40));
            }
        }
        System.out.println("loop finished " + seen + " " + m);
    }
}
