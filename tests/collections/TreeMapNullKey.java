import java.util.TreeMap;

/** A natural-order `TreeMap` refuses a null key, ending the program with an exception. */
class TreeMapNullKey {
    public static void main(String[] args) {
        TreeMap<Integer, String> map = new TreeMap<>();
        map.put(50, "fifty");
        map.put(20, "twenty");
        map.put(80, "eighty");
        map.put(40, "forty");
        map.put(60, "sixty");
        System.out.println("map " + map + " size " + map.size());
        System.out.println("get 40 " + map.get(40) + " get 30 " + map.get(30));
        System.out.println("floor 45 " + map.floorEntry(45) + " ceiling 45 " + map.ceilingEntry(45));
        System.out.println("lower 50 " + map.lowerKey(50) + " higher 50 " + map.higherKey(50));
        System.out.println("first " + map.firstEntry() + " last " + map.lastEntry());
        System.out.println("head " + map.headMap(60) + " tail " + map.tailMap(40));
        System.out.println("sub " + map.subMap(20, true, 60, false));
        System.out.println("descending " + map.descendingMap());
        System.out.println("removed " + map.remove(80) + " now " + map);
        map.putIfAbsent(30, "thirty");
        System.out.println("after putIfAbsent " + map);
        System.out.println("containsKey 30 " + map.containsKey(30));
        System.out.println("values " + map.values() + " keys " + map.keySet());
        System.out.println("replace 30 " + map.replace(30, "THIRTY") + " " + map.get(30));
        System.out.println("computeIfPresent " + map.computeIfPresent(40, (key, value) -> value + "!"));
        System.out.println("about to put a null key");
        map.put(null, "nothing");
        System.out.println("never printed " + map);
    }
}
