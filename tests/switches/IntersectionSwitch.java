// Switches on type variables with intersection bounds and cast intersection types.
class IntersectionSwitch {
    sealed interface S1 permits A, B {}
    sealed interface S2 permits A {}
    static final class A implements S1, S2 {}
    static final class B implements S1 {}

    static <T extends S1 & S2> String bothSealed(T t) {
        return switch (t) {
            case A a -> "A";
        };
    }

    static <T extends S1 & S2> String byS2(T t) {
        return switch (t) {
            case S2 s -> "S2";
        };
    }

    static <T extends S1 & S2> String byS1(T t) {
        return switch (t) {
            case S1 s -> "S1";
        };
    }

    static <T extends S1 & S2> String byObject(T t) {
        return switch (t) {
            case Object o -> "object";
        };
    }

    static String castIntersection(Object o) {
        var t = (S1 & S2) o;
        return switch (t) {
            case A a -> "cast A";
        };
    }

    public static void main(String[] args) {
        A a = new A();
        System.out.println(bothSealed(a));
        System.out.println(byS2(a));
        System.out.println(byS1(a));
        System.out.println(byObject(a));
        System.out.println(castIntersection(a));
        S1 s1 = new B();
        System.out.println("a is S1=" + (a instanceof S1) + " a is S2=" + (a instanceof S2));
        System.out.println("b is S2=" + (s1 instanceof S2));
    }
}
