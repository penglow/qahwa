// Record patterns nested two and three levels deep, with exhaustive switches.
class NestedRecordSwitch {
    sealed interface I permits A, B, C {}
    static final class A implements I {}
    static final class B implements I {}
    static final class C implements I {}
    record Box(I item) {}
    record Wrap(Box box) {}
    record Outer(Wrap wrap) {}

    static String box(Box b) {
        return switch (b) {
            case Box(A a) -> "box A";
            case Box(B b2) -> "box B";
            case Box(C c) -> "box C";
        };
    }

    static String wrap(Wrap w) {
        return switch (w) {
            case Wrap(Box(A a)) -> "wrap A";
            case Wrap(Box(B b)) -> "wrap B";
            case Wrap(Box(C c)) -> "wrap C";
        };
    }

    static String outer(Outer o) {
        return switch (o) {
            case Outer(Wrap(Box(A a))) -> "outer A";
            case Outer(Wrap(Box(B b))) -> "outer B";
            case Outer(Wrap(Box(C c))) -> "outer C";
        };
    }

    static String flat(Outer o) {
        return switch (o) {
            case Outer(Wrap(Box(I item))) -> "flat " + item.getClass().getSimpleName();
        };
    }

    public static void main(String[] args) {
        I[] items = { new A(), new B(), new C() };
        for (I item : items) {
            Box b = new Box(item);
            Wrap w = new Wrap(b);
            Outer o = new Outer(w);
            System.out.println(box(b) + " | " + wrap(w) + " | " + outer(o) + " | " + flat(o));
        }
        Outer o = new Outer(new Wrap(new Box(new B())));
        if (o instanceof Outer(Wrap(Box(B b)))) {
            System.out.println("instanceof B " + b.getClass().getSimpleName());
        }
        System.out.println("not A=" + (o instanceof Outer(Wrap(Box(A a)))));
    }
}
