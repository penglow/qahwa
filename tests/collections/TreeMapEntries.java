import java.util.AbstractMap;
import java.util.Map;
import java.util.TreeMap;

/** The entry methods of `TreeMap`, and which returned entries may be changed. */
class TreeMapEntries {
    public static void main(String[] args) {
        TreeMap<Integer, String> m = new TreeMap<>();
        for (int i = 10; i <= 50; i += 10) m.put(i, "v" + i);
        System.out.println("map " + m);

        Map.Entry<Integer, String> first = m.firstEntry();
        Map.Entry<Integer, String> last = m.lastEntry();
        System.out.println("first " + first + " " + first.getKey() + " " + first.getValue());
        System.out.println("last " + last + " " + last.getKey() + " " + last.getValue());
        try {
            first.setValue("changed");
            System.out.println("first changed " + m);
        } catch (UnsupportedOperationException ex) {
            System.out.println("first setValue refused " + m);
        }
        try {
            last.setValue("changed");
            System.out.println("last changed " + m);
        } catch (UnsupportedOperationException ex) {
            System.out.println("last setValue refused " + m);
        }

        Map.Entry<Integer, String> floor = m.floorEntry(35);
        Map.Entry<Integer, String> ceiling = m.ceilingEntry(35);
        Map.Entry<Integer, String> higher = m.higherEntry(30);
        Map.Entry<Integer, String> lower = m.lowerEntry(30);
        System.out.println("floor " + floor + " ceiling " + ceiling + " higher " + higher + " lower " + lower);
        System.out.println("nulls " + m.floorEntry(5) + " " + m.ceilingEntry(99) + " " + m.higherEntry(50) + " " + m.lowerEntry(10));

        try {
            floor.setValue("floor edit");
            System.out.println("floor changed " + m);
        } catch (UnsupportedOperationException ex) {
            System.out.println("floor setValue refused");
        }
        Map.Entry<Integer, String> ceilingAgain = m.ceilingEntry(35);
        try {
            ceilingAgain.setValue("ceiling edit");
            System.out.println("ceiling changed " + m);
        } catch (UnsupportedOperationException ex) {
            System.out.println("ceiling setValue refused");
        }

        Map.Entry<Integer, String> fromSet = m.entrySet().iterator().next();
        System.out.println("set entry " + fromSet + " " + fromSet.setValue("edited") + " " + m);
        fromSet.setValue("edited again");
        System.out.println("after second set " + m);
        System.out.println("equals " + fromSet.equals(new AbstractMap.SimpleEntry<>(10, "edited again"))
                + " " + fromSet.equals(new AbstractMap.SimpleImmutableEntry<>(10, "edited again"))
                + " " + fromSet.equals(Map.entry(10, "edited again")) + " " + fromSet.equals("10=edited again"));

        Map.Entry<Integer, String> polled = m.pollFirstEntry();
        System.out.println("pollFirst " + polled + " map " + m);
        try {
            polled.setValue("poll edit");
            System.out.println("polled changed " + m);
        } catch (UnsupportedOperationException ex) {
            System.out.println("polled setValue refused " + polled);
        }
        Map.Entry<Integer, String> polledLast = m.pollLastEntry();
        System.out.println("pollLast " + polledLast + " map " + m);
        try {
            polledLast.setValue("poll last edit");
            System.out.println("polled last changed " + m);
        } catch (UnsupportedOperationException ex) {
            System.out.println("polled last setValue refused " + polledLast);
        }

        TreeMap<Integer, String> single = new TreeMap<>();
        single.put(1, "one");
        System.out.println("single first " + single.firstEntry() + " last " + single.lastEntry());
        System.out.println("after polls " + single.pollFirstEntry() + " " + single.pollFirstEntry() + " " + single.pollLastEntry());
        System.out.println("empty entries " + single.firstEntry() + " " + single.lastEntry());
        System.out.println("poll empty " + single.pollFirstEntry() + " " + single.pollLastEntry());
    }
}
