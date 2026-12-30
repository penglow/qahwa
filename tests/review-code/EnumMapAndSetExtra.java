import java.util.*;

public class EnumMapAndSetExtra {
    enum Empty {}
    enum K { A, B, C, D }

    public static void main(String[] args) {
        EnumMap<Empty, String> empty = new EnumMap<>(Empty.class);
        System.out.println("empty=" + empty + " size=" + empty.size() + " isEmpty=" + empty.isEmpty());
        System.out.println("emptyEqHash=" + empty.equals(new HashMap<>()) + " h=" + empty.hashCode());
        System.out.println("emptyKeys=" + empty.keySet().size() + " vals=" + empty.values().size() + " ents=" + empty.entrySet().size());

        EnumMap<K, Integer> m = new EnumMap<>(K.class);
        m.put(K.C, 3);
        m.put(K.A, 1);
        System.out.println("toArrK=" + Arrays.toString(m.keySet().toArray()));
        System.out.println("toArrV=" + Arrays.toString(m.values().toArray()));
        System.out.println("toArrE=" + Arrays.toString(m.entrySet().toArray()));
        m.clear();
        System.out.println("afterClear=" + m + " size=" + m.size() + " vals=" + m.values());

        m.put(K.B, 2);
        m.put(K.D, 4);
        Map<K, Integer> other = new LinkedHashMap<>();
        other.put(K.D, 4);
        other.put(K.B, 2);
        System.out.println("eqLhm=" + m.equals(other) + " hEq=" + (m.hashCode() == other.hashCode()));
        System.out.println("putIfAbsent=" + m.putIfAbsent(K.B, 99) + " " + m.putIfAbsent(K.A, 10));
        System.out.println("replace=" + m.replace(K.B, 2, 20) + " " + m.replace(K.B, 2, 30));
        System.out.println("removeKV=" + m.remove(K.A, 99) + " " + m.remove(K.A, 10));
        System.out.println("final=" + m);

        EnumSet<K> s1 = EnumSet.of(K.A, K.B, K.C);
        EnumSet<K> s2 = EnumSet.of(K.B, K.C, K.D);
        s1.retainAll(s2);
        System.out.println("retain=" + s1);
        s1.addAll(EnumSet.of(K.D));
        System.out.println("addAll=" + s1);
        s1.removeAll(EnumSet.of(K.C));
        System.out.println("rmAll=" + s1);
        System.out.println("containsAll=" + s1.containsAll(List.of(K.B, K.D)) + "," + s1.containsAll(List.of(K.A)));
        System.out.println("toArr=" + Arrays.toString(s1.toArray()));
    }
}
