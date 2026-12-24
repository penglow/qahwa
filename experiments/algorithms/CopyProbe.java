import java.util.*;

/** Table size picked by copy constructors and putAll. */
public class CopyProbe {
    static int tableSize(Collection<Integer> keys) {
        List<Integer> order = new ArrayList<>(keys);
        int one = order.indexOf(1);
        for (int p = 16; p <= 8192; p *= 2) if (order.indexOf(p) < one) return p;
        return -1;
    }
    public static void main(String[] args) {
        for (int n : new int[] {20, 48, 49, 96, 97, 192, 193, 1000}) {
            List<Integer> distinct = new ArrayList<>(List.of(1));
            for (int p = 16; p <= 8192; p *= 2) distinct.add(p);
            for (int i = 0; distinct.size() < n; i++) distinct.add(20000 + i);
            List<Integer> dups = new ArrayList<>(distinct);
            for (int i = 0; i < 900; i++) dups.add(1);
            var src = new HashMap<Integer, Integer>(); for (int k : distinct) src.put(k, 0);
            var into = new HashMap<Integer, Integer>(); into.putAll(src);
            var addAll = new HashSet<Integer>(); addAll.addAll(distinct);
            System.out.println("n=" + n + " incremental=" + tableSize(src.keySet()) + " new HashMap(map)=" + tableSize(new HashMap<>(src).keySet())
                + " emptyMap.putAll=" + tableSize(into.keySet()) + " new HashSet(list)=" + tableSize(new HashSet<>(distinct))
                + " set.addAll=" + tableSize(addAll) + " new HashSet(list+900 duplicates)=" + tableSize(new HashSet<>(dups)));
        }
    }
}
