import java.util.*;

@SuppressWarnings({ "unchecked", "rawtypes" })
class EnumSetFailures {
    enum Color { A, B, C }
    enum Other { X, Y }
    static EnumSet<Color> s, t;

    static void show(String label, Runnable r) {
        try {
            r.run();
            System.out.println(label + ": no exception");
        } catch (RuntimeException e) {
            System.out.println(label + ": " + e.getClass().getName() + " / " + e.getMessage());
        }
    }

    static void showValue(String label, java.util.function.Supplier<Object> s) {
        try {
            System.out.println(label + ": " + s.get());
        } catch (RuntimeException e) {
            System.out.println(label + ": " + e.getClass().getName() + " / " + e.getMessage());
        }
    }

    public static void main(String[] args) {
        show("noneOf null", () -> EnumSet.noneOf(null));
        show("allOf null", () -> EnumSet.allOf(null));
        show("noneOf object", () -> EnumSet.noneOf((Class) Object.class));
        show("allOf string", () -> EnumSet.allOf((Class) String.class));
        show("copyOf null set", () -> EnumSet.copyOf((EnumSet<Color>) null));
        show("copyOf null coll", () -> EnumSet.copyOf((Collection<Color>) null));
        show("copyOf empty", () -> EnumSet.copyOf(new ArrayList<Color>()));
        show("complementOf null", () -> EnumSet.complementOf(null));
        show("of1 null", () -> EnumSet.of((Color) null));
        show("of2 null first", () -> EnumSet.of((Color) null, Color.A));
        show("of2 null second", () -> EnumSet.of(Color.A, (Color) null));
        show("of3 null first", () -> EnumSet.of((Color) null, Color.A, Color.B));
        show("of3 null mid", () -> EnumSet.of(Color.A, (Color) null, Color.B));
        show("of3 null last", () -> EnumSet.of(Color.A, Color.B, (Color) null));
        show("of5 null", () -> EnumSet.of(Color.A, Color.B, Color.C, Color.A, (Color) null));
        show("ofvar null elem", () -> EnumSet.of(Color.A, Color.B, Color.C, Color.A, Color.B, (Color) null));
        show("range null from", () -> EnumSet.range((Color) null, Color.A));
        show("range null to", () -> EnumSet.range(Color.A, (Color) null));
        show("range both null", () -> EnumSet.range((Color) null, (Color) null));
        show("range reverse", () -> EnumSet.range(Color.C, Color.A));
        show("copyOf list first null", () -> EnumSet.copyOf(Arrays.asList((Color) null, Color.A)));
        show("copyOf list second null", () -> EnumSet.copyOf(Arrays.asList(Color.A, (Color) null)));
        show("copyOf list other first", () -> EnumSet.copyOf((Collection) Arrays.asList(Other.X, Color.A)));
        show("copyOf list other second", () -> EnumSet.copyOf((Collection) Arrays.asList(Color.A, Other.X)));

        s = EnumSet.of(Color.A, Color.B);
        show("add null", () -> s.add(null));
        show("add other", () -> ((Set) s).add(Other.X));
        show("containsAll null", () -> s.containsAll(null));
        show("addAll null", () -> s.addAll(null));
        show("removeAll null", () -> s.removeAll(null));
        show("retainAll null", () -> s.retainAll(null));
        show("addAll other", () -> ((Set) s).addAll(EnumSet.of(Other.X)));
        show("addAll empty other", () -> ((Set) s).addAll(EnumSet.noneOf(Other.class)));
        show("addAll mixed", () -> ((Collection) s).addAll(Arrays.asList(Color.C, Other.X)));
        System.out.println("after mixed addAll " + s);
        show("addAll null elem", () -> s.addAll(Arrays.asList(Color.A, null)));
        t = EnumSet.of(Color.A, Color.B);
        showValue("containsAll other", () -> t.containsAll(EnumSet.of(Other.X)));
        showValue("containsAll other empty", () -> t.containsAll(EnumSet.noneOf(Other.class)));
        showValue("containsAll null elem", () -> t.containsAll(Arrays.asList(Color.A, null)));
        showValue("removeAll other", () -> t.removeAll(EnumSet.of(Other.X)) + " " + t);
        showValue("retainAll other", () -> t.retainAll(EnumSet.of(Other.X)) + " " + t);
        t = EnumSet.of(Color.A, Color.B);
        showValue("removeAll mixed", () -> t.removeAll(Arrays.asList(Color.A, Other.X)) + " " + t);
        t = EnumSet.of(Color.A, Color.B);
        showValue("retainAll mixed", () -> t.retainAll(Arrays.asList(Color.A, Other.X)) + " " + t);
        t = EnumSet.of(Color.A, Color.B);
        showValue("removeAll null list", () -> t.removeAll(Arrays.asList(Color.A, null)) + " " + t);
        t = EnumSet.of(Color.A, Color.B);
        showValue("retainAll null list", () -> t.retainAll(Arrays.asList(Color.A, null)) + " " + t);
        System.out.println("lookup null/other " + t.contains(null) + " " + t.contains(Other.X) + " " + t.remove(null) + " " + t.remove(Other.X));
    }
}
