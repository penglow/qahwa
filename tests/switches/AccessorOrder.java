// Accessor call counts and order when record pattern cases share prefixes.
class AccessorOrder {
    static String log = "";

    sealed interface I permits A, B, C, D {}
    static final class A implements I {}
    static final class B implements I {}
    static final class C implements I {}
    static final class D implements I {}

    record P(Object first, Object second) {
        public Object first() { log = log + "P.first;"; return first; }
        public Object second() { log = log + "P.second;"; return second; }
    }
    record N(Object inner) {
        public Object inner() { log = log + "N.inner;"; return inner; }
    }

    static String two(Object o) {
        log = "";
        String r = switch (o) {
            case P(A a, B b) -> "AB";
            case P(A a, C c) -> "AC";
            default -> "other";
        };
        return r + " [" + log + "]";
    }

    static String wildcard(Object o) {
        log = "";
        String r = switch (o) {
            case P(A a, B b) -> "AB";
            case P(_, C c) -> "xC";
            default -> "other";
        };
        return r + " [" + log + "]";
    }

    static String nested(Object o) {
        log = "";
        String r = switch (o) {
            case P(N(A a), B b) -> "NAB";
            default -> "other";
        };
        return r + " [" + log + "]";
    }

    static String differentFirst(Object o) {
        log = "";
        String r = switch (o) {
            case P(A a, B b) -> "AB";
            case P(D d, C c) -> "DC";
            default -> "other";
        };
        return r + " [" + log + "]";
    }

    public static void main(String[] args) {
        System.out.println("two AC: " + two(new P(new A(), new C())));
        System.out.println("two AB: " + two(new P(new A(), new B())));
        System.out.println("wildcard AC: " + wildcard(new P(new A(), new C())));
        System.out.println("wildcard AB: " + wildcard(new P(new A(), new B())));
        System.out.println("nested A,C: " + nested(new P(new N(new A()), new C())));
        System.out.println("nested A,B: " + nested(new P(new N(new A()), new B())));
        System.out.println("different DC: " + differentFirst(new P(new D(), new C())));
        System.out.println("different AB: " + differentFirst(new P(new A(), new B())));
    }
}
