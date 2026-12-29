import java.util.Map;
import java.util.NavigableMap;
import java.util.NavigableSet;
import java.util.Set;
import java.util.TreeMap;

/** Views of a `TreeMap`: ranges, descending order, changes and endpoints. */
class TreeMapViews {
    public static void main(String[] args) {
        TreeMap<Integer, String> m = new TreeMap<>();
        for (int i = 10; i <= 70; i += 10) m.put(i, "v" + i);

        NavigableMap<Integer, String> head = (NavigableMap<Integer, String>) m.headMap(40);
        NavigableMap<Integer, String> headIn = m.headMap(40, true);
        NavigableMap<Integer, String> tail = (NavigableMap<Integer, String>) m.tailMap(40);
        NavigableMap<Integer, String> tailIn = m.tailMap(40, false);
        NavigableMap<Integer, String> sub = (NavigableMap<Integer, String>) m.subMap(20, 60);
        NavigableMap<Integer, String> subOpen = m.subMap(20, false, 60, true);
        NavigableMap<Integer, String> subBoth = m.subMap(20, true, 60, true);
        System.out.println("head " + head + " in " + headIn);
        System.out.println("tail " + tail + " out " + tailIn);
        System.out.println("sub " + sub + " open " + subOpen + " both " + subBoth);

        System.out.println("endpoint contains " + head.containsKey(40) + " " + headIn.containsKey(40) + " " + tail.containsKey(40) + " " + tailIn.containsKey(40));
        System.out.println("sub endpoints " + sub.containsKey(20) + " " + sub.containsKey(60) + " " + subOpen.containsKey(20) + " " + subOpen.containsKey(60));
        System.out.println("sub first last " + sub.firstKey() + " " + sub.lastKey() + " " + subOpen.firstKey() + " " + subOpen.lastKey());

        System.out.println("views of views " + sub.tailMap(30) + " " + sub.headMap(50, true) + " " + headIn.tailMap(20, false));
        System.out.println("desc head " + m.descendingMap().headMap(40) + " " + m.descendingMap().tailMap(40, false));
        System.out.println("desc sub " + m.descendingMap().subMap(60, true, 20, false));
        System.out.println("sub desc " + sub.descendingMap() + " " + sub.descendingMap().headMap(40, true));
        System.out.println("empty view " + m.subMap(30, 30) + " " + m.subMap(30, 30).isEmpty() + " " + m.subMap(30, false, 30, false));

        System.out.println("descendingMap " + m.descendingMap() + " " + m.descendingKeySet());
        NavigableSet<Integer> navKeys = m.navigableKeySet();
        Set<Integer> keys = m.keySet();
        System.out.println("keys " + keys + " navKeys " + navKeys + " values " + m.values());
        System.out.println("entrySet " + m.entrySet());

        sub.put(30, "changed");
        sub.put(50, "added");
        System.out.println("after sub puts " + m + " sub " + sub);
        Map.Entry<Integer, String> subEntry = sub.entrySet().iterator().next();
        System.out.println("entry setValue " + subEntry.setValue("edited") + " " + m);
        System.out.println("keys remove " + keys.remove(40) + " " + m);
        System.out.println("sub remove " + sub.remove(20) + " " + m + " head " + head);
        sub.clear();
        System.out.println("after sub clear " + m + " sub " + sub + " head " + head + " tail " + tail);

        try {
            sub.put(10, "outside");
        } catch (IllegalArgumentException ex) {
            System.out.println("sub put outside " + ex.getClass().getSimpleName());
        }
        try {
            head.put(40, "too high");
        } catch (IllegalArgumentException ex) {
            System.out.println("head put outside " + ex.getClass().getSimpleName());
        }
        System.out.println("get outside " + sub.get(10) + " " + headIn.get(50));
        System.out.println("floor outside " + sub.floorKey(10) + " " + sub.ceilingKey(99));
        System.out.println("descending set " + m.descendingKeySet().descendingSet());
        System.out.println("navigable view " + navKeys.subSet(10, true, 70, false) + " " + navKeys.headSet(30, false) + " " + navKeys.tailSet(60, true));
        navKeys.removeIf(k -> k >= 60);
        System.out.println("after navKeys removeIf " + m);
        m.clear();
        System.out.println("after clear views " + head + " " + headIn + " " + tail + " " + sub + " " + keys + " " + m.values());
    }
}
