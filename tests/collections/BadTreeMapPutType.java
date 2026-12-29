import java.util.TreeMap;

/** The key type of `TreeMap.put` must match the map's key type. */
class BadTreeMapPutType {
    public static void main(String[] args) {
        TreeMap<String, Integer> map = new TreeMap<>();
        map.put("one", 1);
        map.put("two", 2);
        map.put("three", 3);
        System.out.println(map + " " + map.size());
        System.out.println("get two " + map.get("two") + " missing " + map.get("zero"));
        System.out.println("first " + map.firstEntry() + " last " + map.lastEntry());
        System.out.println("floor two " + map.floorEntry("two") + " ceiling two " + map.ceilingEntry("two"));
        System.out.println("lower two " + map.lowerKey("two") + " higher two " + map.higherKey("two"));
        System.out.println("head " + map.headMap("three") + " tail " + map.tailMap("two"));
        System.out.println("descending " + map.descendingMap());
        map.putIfAbsent("four", 4);
        map.replace("one", 10);
        System.out.println("updated " + map);
        System.out.println("containsKey " + map.containsKey("four") + " containsValue " + map.containsValue(10));
        System.out.println("removed " + map.remove("two") + " " + map);
        System.out.println("keys " + map.keySet() + " values " + map.values());
        System.out.println("entries " + map.entrySet());
        System.out.println("empty? " + map.isEmpty() + " size " + map.size());
        System.out.println("compare " + (map.comparator() == null ? "natural" : "custom"));
        map.computeIfAbsent("five", key -> key.length());
        System.out.println("computed " + map);
        StringBuilder text = new StringBuilder();
        map.forEach((key, value) -> text.append(key).append('=').append(value).append(';'));
        System.out.println(text);
        map.put(2, 22);
        System.out.println(map);
    }
}
