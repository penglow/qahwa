public class ClassGetEnumConstants {
    enum E1 { A, B }
    enum E2 {
        X { int v() { return 1; } },
        Y { int v() { return 2; } };
        abstract int v();
    }
    enum Empty {}
    enum Failing {
        OK;
        static {
            if (true) throw new IllegalStateException("fail init");
        }
    }

    public static void main(String[] args) {
        System.out.println("E1=" + E1.class.getEnumConstants().length);
        System.out.println("E2=" + E2.class.getEnumConstants().length);
        System.out.println("E2.X.cls=" + E2.X.getClass().getEnumConstants());
        System.out.println("E2.X.decl=" + E2.X.getDeclaringClass().getEnumConstants().length);
        System.out.println("Empty=" + Empty.class.getEnumConstants().length);
        System.out.println("Object=" + Object.class.getEnumConstants());
        System.out.println("Enum=" + Enum.class.getEnumConstants());
        System.out.println("int=" + int.class.getEnumConstants());
        System.out.println("E1[]=" + E1[].class.getEnumConstants());
        System.out.println("E1.isEnum=" + E1.class.isEnum() + " E2.isEnum=" + E2.class.isEnum() + " Enum.isEnum=" + Enum.class.isEnum());
        try {
            Failing.class.getEnumConstants();
        } catch (Throwable t) {
            System.out.println("fail1=" + t.getClass().getName() + ":" + (t.getCause() == null ? "null" : t.getCause().getClass().getName()));
        }
        try {
            Failing.class.getEnumConstants();
        } catch (Throwable t) {
            System.out.println("fail2=" + t.getClass().getName());
        }
    }
}
