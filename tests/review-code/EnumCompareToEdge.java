public class EnumCompareToEdge {
    enum A { A0, A1, A2 }
    enum B { B0, B1 }
    enum C {
        C0 { public String toString() { return "c-zero"; } },
        C1 { public String toString() { return "c-one"; } };
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    static void check(String label, Enum x, Enum y) {
        try {
            System.out.println(label + "=" + x.compareTo(y));
        } catch (Throwable t) {
            System.out.println(label + "=" + t.getClass().getName() + ":" + t.getMessage());
        }
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    static void checkComp(String label, Comparable x, Object y) {
        try {
            System.out.println(label + "=" + x.compareTo(y));
        } catch (Throwable t) {
            System.out.println(label + "=" + t.getClass().getName() + ":" + t.getMessage());
        }
    }

    public static void main(String[] args) {
        check("A0-A2", A.A0, A.A2);
        check("A2-A0", A.A2, A.A0);
        check("A1-A1", A.A1, A.A1);
        check("A0-B0", A.A0, B.B0);
        check("A0-C0", A.A0, C.C0);
        check("A0-null", A.A0, null);
        checkComp("comp-A0-str", A.A0, "str");
        checkComp("comp-A0-null", A.A0, null);
        System.out.println("C0.name=" + C.C0.name() + " C0.toString=" + C.C0.toString());
        System.out.println("A0.eq=" + A.A0.equals(A.A0) + "," + A.A0.equals(A.A1) + "," + A.A0.equals("A0") + "," + A.A0.equals(null));
        System.out.println("hashSame=" + (A.A0.hashCode() == System.identityHashCode(A.A0)));
    }
}
