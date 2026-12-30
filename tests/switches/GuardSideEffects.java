// Order of accessors and guards when cases share a record pattern prefix.
class GuardSideEffects {
    static String log = "";

    sealed interface I permits A, B, C {}
    static final class A implements I {}
    static final class B implements I {}
    static final class C implements I {}

    record P(Object first, Object second) {
        public Object first() { log = log + "first;"; return first; }
        public Object second() { log = log + "second;"; return second; }
    }

    static boolean yes(String name) {
        log = log + "guard-" + name + ";";
        return true;
    }

    static boolean no(String name) {
        log = log + "guard-" + name + ";";
        return false;
    }

    static String run(Object value, boolean allow) {
        log = "";
        String result = switch (value) {
            case P(A a, B b) when allow && yes("ab") -> "AB";
            case P(A a, C c) when no("ac") -> "AC";
            case P(A a, C c) -> "AC-fallback";
            default -> "other";
        };
        return result + " | " + log;
    }

    public static void main(String[] args) {
        Object ab = new P(new A(), new B());
        Object ac = new P(new A(), new C());
        Object ad = new P(new A(), new A());
        System.out.println("ab allow: " + run(ab, true));
        System.out.println("ab deny: " + run(ab, false));
        System.out.println("ac: " + run(ac, true));
        System.out.println("ac allow: " + run(ac, true));
        System.out.println("ad: " + run(ad, true));
    }
}
