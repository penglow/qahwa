// TreeMap: insert, look up neighbours, walk in order, remove.
import java.util.Map;
import java.util.TreeMap;

public class TreeMapOrder {
    public static void main(String[] args) {
        long check = 0;
        int seed = 3;
        for (int round = 0; round < 3; round++) {
            TreeMap<Integer, String> map = new TreeMap<>();
            for (int i = 0; i < 25_000; i++) {
                seed = seed * 1103515245 + 12345;
                map.put((seed >>> 8) % 100_000, "v");
            }
            for (int i = 0; i < 100_000; i += 5) {
                Integer floor = map.floorKey(i);
                Integer higher = map.higherKey(i);
                check += (floor == null ? -1 : floor) ^ (higher == null ? -1 : higher);
            }
            for (Map.Entry<Integer, String> entry : map.entrySet()) check = check * 31 + entry.getKey();
            while (map.size() > 12_000) check ^= map.pollFirstEntry().getKey();
        }
        System.out.println(check);
    }
}
