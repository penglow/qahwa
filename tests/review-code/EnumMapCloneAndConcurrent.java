import java.util.*;

public class EnumMapCloneAndConcurrent {
    enum K { A, B, C, D }

    public static void main(String[] args) {
        EnumMap<K, String> m = new EnumMap<>(K.class);
        m.put(K.A, "1");
        m.put(K.B, null);
        m.put(K.C, "3");

        System.out.println("rmWrong=" + m.entrySet().remove(new AbstractMap.SimpleEntry<>(K.A, "wrong")));
        System.out.println("rmNullMismatch=" + m.entrySet().remove(new AbstractMap.SimpleEntry<>(K.A, null)));
        System.out.println("rmNullMatch=" + m.entrySet().remove(new AbstractMap.SimpleEntry<>(K.B, null)));
        System.out.println("afterRm=" + m + " size=" + m.size());

        m.put(K.B, "2");
        m.put(K.D, null);
        m.replaceAll((k, v) -> v == null ? k.name() : v + "!");
        System.out.println("replaceAll=" + m);
        System.out.println("cia=" + m.computeIfAbsent(K.B, K::name));
        m.remove(K.D);
        System.out.println("ciaD=" + m.computeIfAbsent(K.D, k -> "new:" + k));
        System.out.println("merge=" + m.merge(K.A, "x", (a, b) -> a + b));
        System.out.println("mergeRm=" + m.merge(K.C, "x", (a, b) -> null));
        System.out.println("afterMerge=" + m);

        EnumMap<K, String> m2 = new EnumMap<>(K.class);
        m2.put(K.A, "a");
        m2.put(K.B, "b");
        m2.keySet().retainAll(Set.of(K.B, K.C));
        System.out.println("retain=" + m2 + " size=" + m2.size());

        Iterator<K> it = m.keySet().iterator();
        System.out.println("first=" + it.next());
        m.put(K.C, "added");
        while (it.hasNext()) System.out.println("rest=" + it.next());
    }
}
