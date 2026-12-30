import java.util.*;

public class EnumMapEdgeErrors {
    enum E1 { A, B }
    enum E2 { X, Y }

    static void check(String label, Runnable r) {
        try {
            r.run();
            System.out.println(label + ": ok");
        } catch (Throwable t) {
            System.out.println(label + ": " + t.getClass().getName() + " | " + t.getMessage());
        }
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    public static void main(String[] args) {
        check("nullClass", () -> new EnumMap((Class) null));
        check("nonEnumClass", () -> new EnumMap((Class) String.class));
        check("emptyMap", () -> new EnumMap(new HashMap()));
        check("nullKeyMap", () -> {
            HashMap hm = new HashMap();
            hm.put(null, 1);
            new EnumMap(hm);
        });
        check("nonEnumKeyMap", () -> {
            HashMap hm = new HashMap();
            hm.put("str", 1);
            new EnumMap(hm);
        });
        EnumMap m1 = new EnumMap(E1.class);
        check("putNull", () -> m1.put(null, "v"));
        check("putWrongEnum", () -> m1.put(E2.X, "v"));
        check("putString", () -> m1.put("bad", "v"));
        check("putAllEmptyOther", () -> {
            EnumMap m2 = new EnumMap(E2.class);
            m1.putAll(m2);
        });
        check("putAllNonEmptyOther", () -> {
            EnumMap m2 = new EnumMap(E2.class);
            m2.put(E2.X, "x");
            m1.putAll(m2);
        });
        check("nullEntrySetContains", () -> System.out.println(m1.entrySet().contains(null)));
        check("entryNextPastEnd", () -> m1.entrySet().iterator().next());
        check("subclassClone", () -> {
            class MyEM extends EnumMap<E1, Integer> {
                int extra = 42;
                MyEM() { super(E1.class); }
            }
            MyEM orig = new MyEM();
            orig.put(E1.A, 1);
            orig.extra = 99;
            MyEM copy = (MyEM) orig.clone();
            System.out.println("sameCls=" + (copy.getClass() == MyEM.class) + " extra=" + copy.extra + " val=" + copy.get(E1.A));
        });
    }
}
