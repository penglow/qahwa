public class EnumValueOfLocal {
    enum Top { A, B }
    static class Holder {
        enum Inner { X, Y }
    }

    static void tryValueOf(String label, Runnable r) {
        try {
            r.run();
            System.out.println(label + ": ok");
        } catch (Throwable t) {
            System.out.println(label + ": " + t.getClass().getName() + ": " + t.getMessage());
        }
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    public static void main(String[] args) {
        enum Local { P, Q }

        tryValueOf("Top bad", () -> Top.valueOf("NOPE"));
        tryValueOf("Top null", () -> Top.valueOf(null));
        tryValueOf("Inner bad", () -> Holder.Inner.valueOf("NOPE"));
        tryValueOf("Inner null", () -> Holder.Inner.valueOf(null));
        tryValueOf("Local ok", () -> System.out.println("got " + Local.valueOf("P")));
        tryValueOf("Local bad", () -> Local.valueOf("NOPE"));
        tryValueOf("Local null", () -> Local.valueOf(null));
        tryValueOf("Enum.valueOf Top bad", () -> Enum.valueOf(Top.class, "NOPE"));
        tryValueOf("Enum.valueOf Top null", () -> Enum.valueOf(Top.class, null));
        tryValueOf("Enum.valueOf Local bad", () -> Enum.valueOf(Local.class, "NOPE"));
        tryValueOf("Enum.valueOf Inner bad", () -> Enum.valueOf(Holder.Inner.class, "NOPE"));
        tryValueOf("Enum.valueOf null class", () -> Enum.valueOf(null, "A"));
        tryValueOf("Enum.valueOf String.class", () -> Enum.valueOf((Class) String.class, "A"));
        enum AbsLocal {
            M { int k() { return 1; } },
            N { int k() { return 2; } };
            abstract int k();
        }
        tryValueOf("AbsLocal subclass", () -> Enum.valueOf((Class) AbsLocal.M.getClass(), "M"));
        tryValueOf("AbsLocal decl", () -> System.out.println("got " + Enum.valueOf(AbsLocal.class, "N")));
    }
}
