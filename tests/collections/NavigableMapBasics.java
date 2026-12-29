import java.util.Map;
import java.util.NavigableMap;
import java.util.NavigableSet;
import java.util.TreeMap;

/** The extra methods of `NavigableMap`, called on a `TreeMap`. */
class NavigableMapBasics {
    public static void main(String[] args) {
        NavigableMap<Integer, String> m = new TreeMap<>();
        for (int key : new int[] {40, 10, 30, 20, 60, 50}) m.put(key, "v" + key);
        System.out.println(m + " " + m.size() + " " + (m.comparator() == null ? "natural" : "custom"));
        System.out.println("first " + m.firstKey() + " last " + m.lastKey() + " " + m.firstEntry() + " " + m.lastEntry());

        System.out.println("lower 30 " + m.lowerKey(30) + " " + m.lowerEntry(30));
        System.out.println("floor 30 " + m.floorKey(30) + " " + m.floorEntry(30));
        System.out.println("floor 35 " + m.floorKey(35) + " " + m.floorEntry(35));
        System.out.println("ceiling 30 " + m.ceilingKey(30) + " " + m.ceilingEntry(30));
        System.out.println("ceiling 35 " + m.ceilingKey(35) + " " + m.ceilingEntry(35));
        System.out.println("higher 30 " + m.higherKey(30) + " " + m.higherEntry(30));
        System.out.println("missing " + m.lowerKey(5) + " " + m.floorKey(5) + " " + m.ceilingKey(99) + " " + m.higherKey(99));

        System.out.println("old views " + m.headMap(35) + " " + m.tailMap(35) + " " + m.subMap(20, 50));
        System.out.println("closed open " + m.subMap(20, true, 50, false));
        System.out.println("open closed " + m.subMap(20, false, 50, true));
        System.out.println("open open " + m.subMap(20, false, 50, false));
        System.out.println("closed closed " + m.subMap(20, true, 50, true));
        System.out.println("head true " + m.headMap(30, true) + " head false " + m.headMap(30, false));
        System.out.println("tail true " + m.tailMap(30, true) + " tail false " + m.tailMap(30, false));
        System.out.println("contains endpoints " + m.subMap(20, false, 50, false).containsKey(20) + " " + m.subMap(20, false, 50, false).containsKey(30));

        NavigableMap<Integer, String> descending = m.descendingMap();
        System.out.println("descending " + descending + " first " + descending.firstKey() + " last " + descending.lastKey());
        System.out.println(descending.lowerKey(30) + " " + descending.floorKey(30) + " " + descending.ceilingKey(30) + " " + descending.higherKey(30));
        System.out.println(descending.headMap(40, true) + " " + descending.tailMap(40, false) + " " + descending.subMap(50, true, 20, false));

        NavigableSet<Integer> descKeys = m.descendingKeySet();
        NavigableSet<Integer> navKeys = m.navigableKeySet();
        System.out.println("descKeys " + descKeys + " " + descKeys.first() + " " + descKeys.last());
        System.out.println("navKeys " + navKeys + " " + navKeys.pollFirst() + " " + navKeys.pollLast() + " " + m);

        NavigableMap<Integer, String> rev = m.reversed();
        System.out.println("reversed " + rev + " " + rev.firstEntry() + " " + rev.lastEntry());
        System.out.println("seq views " + m.sequencedKeySet() + " " + m.sequencedValues() + " " + m.sequencedEntrySet());
        try {
            m.putFirst(1, "first");
        } catch (UnsupportedOperationException ex) {
            System.out.println("putFirst refused");
        }
        try {
            m.putLast(99, "last");
        } catch (UnsupportedOperationException ex) {
            System.out.println("putLast refused");
        }
        System.out.println("put via reversed " + rev.put(70, "v70") + " " + m);
        System.out.println("poll via reversed " + rev.pollFirstEntry() + " " + rev.pollLastEntry() + " " + m);

        NavigableMap<Integer, String> empty = new TreeMap<>();
        System.out.println("empty " + empty.firstEntry() + " " + empty.lastEntry() + " " + empty.pollFirstEntry() + " " + empty.pollLastEntry());
        System.out.println("empty nav " + empty.lowerKey(1) + " " + empty.floorKey(1) + " " + empty.ceilingKey(1) + " " + empty.higherKey(1));
        Map.Entry<Integer, String> entry = m.ceilingEntry(25);
        System.out.println("entry " + entry + " " + entry.getKey() + " " + entry.getValue());
    }
}
