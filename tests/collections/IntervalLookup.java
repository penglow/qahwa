import java.util.Map;
import java.util.TreeMap;

/** Looking up a meeting by start time with `floorEntry` in a `TreeMap`. */
class IntervalLookup {
    static class Meeting {
        final String name;
        final int start;
        final int end;

        Meeting(String name, int start, int end) {
            this.name = name;
            this.start = start;
            this.end = end;
        }

        boolean covers(int time) {
            return time >= start && time < end;
        }

        public String toString() {
            return name + " [" + start + "," + end + ")";
        }
    }

    static TreeMap<Integer, Meeting> calendar = new TreeMap<>();

    static void book(String name, int start, int end) {
        if (end <= start) throw new IllegalArgumentException("bad interval");
        Map.Entry<Integer, Meeting> before = calendar.lowerEntry(start);
        if (before != null && before.getValue().end > start) {
            System.out.println("refuse " + name + " overlaps " + before.getValue());
            return;
        }
        Map.Entry<Integer, Meeting> after = calendar.ceilingEntry(start);
        if (after != null && after.getKey() < end) {
            System.out.println("refuse " + name + " overlaps " + after.getValue());
            return;
        }
        calendar.put(start, new Meeting(name, start, end));
        System.out.println("booked " + name + " " + start + ".." + end);
    }

    static String at(int time) {
        Map.Entry<Integer, Meeting> entry = calendar.floorEntry(time);
        if (entry == null) return "before calendar";
        if (entry.getValue().covers(time)) return "in " + entry.getValue().name;
        return "free after " + entry.getValue().name;
    }

    public static void main(String[] args) {
        book("lecture", 9, 11);
        book("lab", 13, 15);
        book("meeting", 15, 16);
        book("lunch", 12, 14);
        book("seminar", 16, 18);
        System.out.println("calendar " + calendar);
        for (int time : new int[] {8, 9, 10, 11, 12, 14, 15, 16, 17, 18, 20}) {
            System.out.println(time + " " + at(time));
        }
        System.out.println("first " + calendar.firstEntry() + " last " + calendar.lastEntry());
        System.out.println("before 16 " + calendar.lowerEntry(16) + " cover 16 " + calendar.ceilingEntry(16));
        System.out.println("from 13 " + calendar.tailMap(13) + " until 16 " + calendar.headMap(16));
        book("early", 7, 8);
        System.out.println("final " + calendar + " size " + calendar.size());
        calendar.remove(9);
        System.out.println("after cancel " + calendar + " at 10 " + at(10));
        try {
            book("bad", 5, 5);
        } catch (IllegalArgumentException ex) {
            System.out.println("bad interval " + ex.getMessage());
        }
    }
}
