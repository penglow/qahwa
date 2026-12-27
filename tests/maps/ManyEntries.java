import java.util.HashMap;
import java.util.Map;

/** A hundred thousand entries: put, sum, remove half and hash the remaining iteration order. */
class ManyEntries {
    public static void main(String[] args) {
        Map<Integer, Integer> m = new HashMap<>(100000);
        long sum = 0;
        for (int i = 0; i < 100000; i++) {
            int value = (i * 31) % 1009;
            m.put(i, value);
            sum += value;
        }
        System.out.println(m.size() + " " + sum + " " + m.get(0) + " " + m.get(99999) + " " + m.containsKey(50000) + " " + m.containsKey(100000));
        int removed = 0;
        for (int i = 0; i < 100000; i += 2) {
            if (m.remove(i) != null) removed++;
        }
        long sum2 = 0;
        long orderHash = 17;
        for (Map.Entry<Integer, Integer> e : m.entrySet()) {
            sum2 += e.getValue();
            orderHash = orderHash * 31 + e.getKey() * 3 + e.getValue();
        }
        System.out.println(m.size() + " " + removed + " " + sum2 + " " + orderHash);
        Object[] keys = m.keySet().toArray();
        long firstLast = (Integer) keys[0] * 100000L + (Integer) keys[keys.length - 1];
        System.out.println(keys.length + " " + firstLast + " " + keys.length);
        m.clear();
        System.out.println(m.isEmpty() + " " + m.size());
    }
}
