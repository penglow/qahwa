// HashMap<Integer, Integer>: put, get, merge with a lambda, remove, iterate.
import java.util.HashMap;
import java.util.Map;

public class IntegerMap {
    public static void main(String[] args) {
        long check = 0;
        for (int round = 0; round < 6; round++) {
            Map<Integer, Integer> map = new HashMap<>();
            for (int i = 0; i < 60_000; i++) map.put(i * 7, i);
            for (int i = 0; i < 60_000; i++) map.merge(i * 14, 1, Integer::sum);
            for (int i = 0; i < 60_000; i += 3) map.remove(i * 7);
            for (int i = 0; i < 120_000; i++) check += map.getOrDefault(i, -1);
            for (int key : map.keySet()) check = check * 31 + key;
        }
        System.out.println(check);
    }
}
