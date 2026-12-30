import java.time.ZoneId;
import java.util.*;

/** Reconstruct HashSet order of getAvailableZoneIds from String.hashCode. */
public class ProbeOrder {
    static int hash(Object key) {
        int h = key.hashCode();
        return h ^ (h >>> 16);
    }

    static List<String> simulate(List<String> insert, int cap0) {
        // Open-address-free HashMap: array of buckets, each a list in insertion order.
        int cap = cap0;
        int threshold = (int) (cap * 0.75f);
        List<List<String>> buckets = new ArrayList<>();
        for (int i = 0; i < cap; i++) buckets.add(new ArrayList<>());
        int size = 0;
        for (String s : insert) {
            if (size + 1 > threshold) {
                cap *= 2;
                threshold = (int) (cap * 0.75f);
                List<List<String>> nb = new ArrayList<>();
                for (int i = 0; i < cap; i++) nb.add(new ArrayList<>());
                for (List<String> b : buckets) {
                    for (String x : b) {
                        nb.get(hash(x) & (cap - 1)).add(x);
                    }
                }
                buckets = nb;
            }
            buckets.get(hash(s) & (cap - 1)).add(s);
            size++;
        }
        List<String> out = new ArrayList<>();
        for (List<String> b : buckets) out.addAll(b);
        return out;
    }

    static boolean same(List<String> a, List<String> b) {
        return a.equals(b);
    }

    public static void main(String[] args) {
        List<String> actual = new ArrayList<>(ZoneId.getAvailableZoneIds());
        System.out.println("size=" + actual.size() + " class=" + ZoneId.getAvailableZoneIds().getClass());
        List<String> sorted = new ArrayList<>(actual);
        Collections.sort(sorted);

        // Try insertion orders: sorted, reverse sorted, and the HashSet's own order.
        String[] names = { "sorted", "reverse", "actual" };
        List<List<String>> orders = List.of(sorted, sorted.reversed(), actual);
        for (int i = 0; i < orders.size(); i++) {
            for (int cap : new int[] { 16, 32, 64, 128, 256, 512, 1024 }) {
                List<String> sim = simulate(orders.get(i), cap);
                System.out.println(names[i] + " cap0=" + cap + " match=" + same(sim, actual)
                        + " sim0=" + sim.get(0) + " act0=" + actual.get(0));
            }
        }

        // Provider order: ZoneId.getAvailableZoneIds is a copy of a HashSet.
        // Try inserting in the order returned by iterating a TreeSet vs HashSet copy.
        Set<String> copy = new HashSet<>(actual);
        System.out.println("copy equals actual order=" + new ArrayList<>(copy).equals(actual));

        System.out.println("SHORT_IDS class=" + ZoneId.SHORT_IDS.getClass()
                + " size=" + ZoneId.SHORT_IDS.size());
        System.out.println("SHORT_IDS=" + ZoneId.SHORT_IDS);

        // Hash codes of first 8 actual ids
        for (int i = 0; i < 8; i++) {
            String s = actual.get(i);
            System.out.println("act[" + i + "]=" + s + " hash=" + s.hashCode()
                    + " spread=" + hash(s) + " bucket1024=" + (hash(s) & 1023));
        }
    }
}
