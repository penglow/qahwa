import java.util.*;

public class EnumAsKeys {
    enum K {
        A { int tag() { return 1; } },
        B,
        C { int tag() { return 3; } },
        D;
        int tag() { return 0; }
    }

    enum Other { X, Y }

    public static void main(String[] args) {
        EnumMap<K, String> em = new EnumMap<>(K.class);
        em.put(K.C, "three");
        em.put(K.A, null);
        em.put(K.D, "four");
        System.out.println("em=" + em + " size=" + em.size());
        System.out.println("containsA=" + em.containsKey(K.A) + " getA=" + em.get(K.A));
        System.out.println("containsNullVal=" + em.containsValue(null));
        System.out.println("containsOther=" + em.containsKey(Other.X));
        System.out.println("getOther=" + em.get(Other.X));
        System.out.println("removeOther=" + em.remove(Other.X));
        System.out.println("removeNull=" + em.remove(null));
        System.out.println("getNull=" + em.get(null));

        TreeMap<K, Integer> tm = new TreeMap<>();
        tm.put(K.D, 4);
        tm.put(K.A, 1);
        tm.put(K.C, 3);
        System.out.println("tm=" + tm + " eq=" + (tm.keySet().equals(em.keySet())));

        HashMap<K, String> hm = new HashMap<>(em);
        System.out.println("hmEqEm=" + hm.equals(em) + " emEqHm=" + em.equals(hm));
        System.out.println("hashEq=" + (hm.hashCode() == em.hashCode()));
        System.out.println("emFromHm=" + new EnumMap<>(hm));
        System.out.println("emFromEm=" + new EnumMap<>(em));

        EnumSet<K> es = EnumSet.of(K.C, K.A);
        System.out.println("es=" + es + " comp=" + EnumSet.complementOf(es));
        System.out.println("range=" + EnumSet.range(K.B, K.D));
        System.out.println("containsOther=" + es.contains(Other.X));
    }
}
