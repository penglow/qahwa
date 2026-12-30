import java.util.*;

public class EnumMapViewsAndMutate {
    enum K { A, B, C, D }

    public static void main(String[] args) {
        EnumMap<K, String> m = new EnumMap<>(K.class);
        m.put(K.A, "one");
        m.put(K.B, null);
        m.put(K.C, "three");

        // Test entry.setValue after map.remove(k)
        Iterator<Map.Entry<K, String>> it = m.entrySet().iterator();
        Map.Entry<K, String> e1 = it.next();
        m.remove(K.A);
        try {
            String prev = e1.setValue("zombie");
            System.out.println("afterRemove setValue prev=" + prev + " size=" + m.size() + " getA=" + m.get(K.A) + " containsA=" + m.containsKey(K.A));
        } catch (Throwable t) {
            System.out.println("afterRemove setValue ex=" + t.getClass().getName());
        }

        // Test entry.getValue / setValue after it.remove()
        m = new EnumMap<>(K.class);
        m.put(K.A, "one");
        m.put(K.B, "two");
        it = m.entrySet().iterator();
        Map.Entry<K, String> e2 = it.next();
        it.remove();
        try {
            System.out.println("afterItRemove getValue=" + e2.getValue());
        } catch (Throwable t) {
            System.out.println("afterItRemove getValue ex=" + t.getClass().getName());
        }
        try {
            System.out.println("afterItRemove setValue=" + e2.setValue("bad"));
        } catch (Throwable t) {
            System.out.println("afterItRemove setValue ex=" + t.getClass().getName());
        }
        try {
            it.remove();
        } catch (Throwable t) {
            System.out.println("doubleRemove ex=" + t.getClass().getName());
        }

        // keySet / values removal and views
        m = new EnumMap<>(K.class);
        m.put(K.A, "a");
        m.put(K.B, "b");
        m.put(K.C, "c");
        m.put(K.D, null);
        Set<K> ks = m.keySet();
        Collection<String> vs = m.values();
        System.out.println("ks=" + ks + " vs=" + vs);
        ks.remove(K.B);
        System.out.println("afterKsRm m=" + m + " size=" + m.size());
        vs.remove(null);
        System.out.println("afterVsRmNull m=" + m + " size=" + m.size());
        Iterator<String> vit = vs.iterator();
        vit.next();
        vit.remove();
        System.out.println("afterVitRm m=" + m + " size=" + m.size());

        // clone independence
        EnumMap<K, String> c = m.clone();
        c.put(K.D, "d2");
        System.out.println("orig=" + m + " clone=" + c);
    }
}
