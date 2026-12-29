import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.NavigableMap;
import java.util.SequencedCollection;
import java.util.TreeMap;

/** The sequenced methods of `TreeMap`, sorted order and the reversed view. */
class TreeMapSequenced {
    public static void main(String[] args) {
        TreeMap<Integer, String> m = new TreeMap<>();
        m.put(10, "ten");
        m.put(30, "thirty");
        m.put(20, "twenty");
        try {
            m.putFirst(1, "one");
        } catch (UnsupportedOperationException ex) {
            System.out.println("putFirst refused " + m);
        }
        try {
            m.putLast(40, "forty");
        } catch (UnsupportedOperationException ex) {
            System.out.println("putLast refused " + m);
        }

        System.out.println("first " + m.firstEntry() + " last " + m.lastEntry());
        System.out.println("seq keys " + m.sequencedKeySet() + " values " + m.sequencedValues() + " entries " + m.sequencedEntrySet());
        List<Integer> keys = new ArrayList<>(m.sequencedKeySet());
        List<String> values = new ArrayList<>(m.sequencedValues());
        List<String> entries = new ArrayList<>();
        for (Map.Entry<Integer, String> e : m.sequencedEntrySet()) entries.add(e.getKey() + "=" + e.getValue());
        System.out.println(keys + " " + values + " " + entries);

        NavigableMap<Integer, String> reversed = m.reversed();
        System.out.println("reversed " + reversed + " first " + reversed.firstEntry() + " last " + reversed.lastEntry());
        System.out.println("reversed keys " + reversed.keySet() + " values " + reversed.values() + " entries " + reversed.entrySet());
        System.out.println("reversed poll " + reversed.pollFirstEntry() + " " + reversed.pollLastEntry() + " " + m);
        reversed.put(25, "twenty five");
        reversed.put(35, "thirty five");
        System.out.println("after reversed puts " + m + " reversed " + reversed);
        System.out.println("reversed remove " + reversed.remove(25) + " " + m);
        System.out.println("reversed get " + reversed.get(35) + " " + reversed.floorKey(32) + " " + reversed.ceilingKey(32));
        System.out.println("reversed head " + reversed.headMap(30, true) + " tail " + reversed.tailMap(30, false));
        System.out.println("reversed sub " + reversed.subMap(35, true, 10, true));

        System.out.println("reversed again " + reversed.reversed() + " " + reversed.reversed().firstEntry());
        System.out.println("descendingMap " + m.descendingMap() + " " + reversed.equals(m.descendingMap()));
        System.out.println("descendingKeySet " + m.descendingKeySet() + " " + m.navigableKeySet());

        Map.Entry<Integer, String> first = m.firstEntry();
        try {
            first.setValue("edit");
            System.out.println("first entry edited " + m);
        } catch (UnsupportedOperationException ex) {
            System.out.println("first entry is immutable");
        }
        Map.Entry<Integer, String> last = m.lastEntry();
        try {
            last.setValue("edit");
            System.out.println("last entry edited " + m);
        } catch (UnsupportedOperationException ex) {
            System.out.println("last entry is immutable");
        }
        Map.Entry<Integer, String> setEntry = m.entrySet().iterator().next();
        System.out.println("entry set edit " + setEntry.setValue("edited") + " " + m);
        Map.Entry<Integer, String> reversedEntry = m.reversed().entrySet().iterator().next();
        System.out.println("reversed entry " + reversedEntry + " " + reversedEntry.setValue("back") + " " + m);

        SequencedCollection<String> vals = m.sequencedValues();
        try {
            vals.addFirst("first value");
        } catch (UnsupportedOperationException ex) {
            System.out.println("values addFirst refused");
        }
        try {
            vals.addLast("last value");
        } catch (UnsupportedOperationException ex) {
            System.out.println("values addLast refused");
        }
        System.out.println("values reversed " + vals.reversed());
        vals.removeFirst();
        vals.removeLast();
        System.out.println("after values ends " + m);
        try {
            m.sequencedKeySet().addFirst(0);
        } catch (UnsupportedOperationException ex) {
            System.out.println("keySet addFirst refused");
        }
        m.put(40, "forty");
        m.sequencedEntrySet().iterator().next().setValue("start");
        System.out.println("after sequenced entry edit " + m);

        TreeMap<Integer, String> single = new TreeMap<>();
        single.put(5, "five");
        System.out.println("single " + single.pollFirstEntry() + " " + single.pollLastEntry() + " " + single.firstEntry());
        System.out.println("empty reversed " + new TreeMap<Integer, String>().reversed() + " " + new TreeMap<Integer, String>().reversed().firstEntry());
    }
}
