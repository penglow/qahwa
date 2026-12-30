public class EnumAbstractCompare {
    enum E1 {
        A { int val() { return 1; } },
        B { int val() { return 2; } };
        abstract int val();
    }

    enum E2 {
        X { int val() { return 10; } },
        Y { int val() { return 20; } };
        abstract int val();
    }

    enum E3 {
        P { int val() { return 100; } },
        Q;
        int val() { return 200; }
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    static String cmp(Enum a, Enum b) {
        try {
            return String.valueOf(a.compareTo(b));
        } catch (Throwable t) {
            return t.getClass().getName();
        }
    }

    public static void main(String[] args) {
        System.out.println("E1 A vs B: " + cmp(E1.A, E1.B));
        System.out.println("E1 B vs A: " + cmp(E1.B, E1.A));
        System.out.println("E1 A vs E2 X: " + cmp(E1.A, E2.X));
        System.out.println("E1 A vs E3 P: " + cmp(E1.A, E3.P));
        System.out.println("E1 A vs E3 Q: " + cmp(E1.A, E3.Q));
        System.out.println("E3 P vs Q: " + cmp(E3.P, E3.Q));
        System.out.println("E1 A vs null: " + cmp(E1.A, null));
        System.out.println("E1.A decl: " + E1.A.getDeclaringClass().getName());
        System.out.println("E2.X decl: " + E2.X.getDeclaringClass().getName());
        System.out.println("E1.A decl == E2.X decl: " + ((Class<?>) E1.A.getDeclaringClass() == (Class<?>) E2.X.getDeclaringClass()));
        System.out.println("E1.A isEnum: " + E1.A.getClass().isEnum());
        System.out.println("E1.A decl isEnum: " + E1.A.getDeclaringClass().isEnum());
        System.out.println("E3.Q isEnum: " + E3.Q.getClass().isEnum());
    }
}
