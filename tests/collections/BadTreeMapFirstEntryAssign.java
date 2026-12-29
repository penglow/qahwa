import java.util.Map;
import java.util.TreeMap;

/** `firstEntry` returns a map entry, not a `String`. */
class BadTreeMapFirstEntryAssign {
    public static void main(String[] args) {
        TreeMap<String, Integer> map = new TreeMap<>();
        map.put("apple", 1);
        map.put("banana", 2);
        map.put("cherry", 3);
        System.out.println("map " + map);
        System.out.println("size " + map.size() + " empty " + map.isEmpty());
        System.out.println("get " + map.get("banana") + " missing " + map.get("date"));
        System.out.println("contains " + map.containsKey("apple") + " " + map.containsValue(3));
        Map.Entry<String, Integer> first = map.firstEntry();
        Map.Entry<String, Integer> last = map.lastEntry();
        System.out.println("first " + first + " last " + last);
        System.out.println("first key " + first.getKey() + " value " + first.getValue());
        System.out.println("poll " + map.pollFirstEntry() + " " + map);
        System.out.println("floor " + map.floorEntry("cat") + " ceiling " + map.ceilingEntry("cat"));
        System.out.println("head " + map.headMap("cherry") + " tail " + map.tailMap("banana"));
        map.put("date", 4);
        map.remove("banana");
        System.out.println("after changes " + map);
        System.out.println("descending " + map.descendingMap());
        System.out.println("keys " + map.keySet());
        System.out.println("values " + map.values());
        System.out.println("entries " + map.entrySet());
        StringBuilder sb = new StringBuilder();
        for (String key : map.keySet()) sb.append(key).append(',');
        System.out.println(sb);
        map.clear();
        System.out.println("cleared " + map + " " + map.isEmpty());
        String wrong = new TreeMap<String, Integer>().firstEntry();
        System.out.println(wrong);
    }
}
