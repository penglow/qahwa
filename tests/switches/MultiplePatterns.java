// Case labels with several patterns, named and unnamed, with and without guards.
class MultiplePatterns {
    sealed interface I permits A, B, C {}
    static final class A implements I {}
    static final class B implements I {}
    static final class C implements I {}

    static String unnamed(Object o) {
        return switch (o) {
            case A _, B _ -> "A or B";
            case C _ -> "C";
            default -> "other";
        };
    }

    static String guarded(I value) {
        return switch (value) {
            case A _, B _ when true -> "A or B";
            case C _ -> "C";
        };
    }

    static String named(I value) {
        return switch (value) {
            case A a -> "one A";
            case B b -> "one B";
            case C c -> "one C";
        };
    }

    static String mixed(I value) {
        return switch (value) {
            case A a -> "named A";
            case B _, C _ -> "wild B or C";
        };
    }

    static String withGuard(Object value, boolean allow) {
        return switch (value) {
            case Integer _, String _ when allow -> "number or text";
            case Integer i -> "int:" + i;
            case String s -> "str:" + s;
            default -> "other";
        };
    }

    public static void main(String[] args) {
        Object[] values = { new A(), new B(), new C(), "x", 3, true };
        for (Object value : values) {
            System.out.println(unnamed(value));
        }
        I[] items = { new A(), new B(), new C() };
        for (I item : items) {
            System.out.println(guarded(item) + " | " + named(item) + " | " + mixed(item));
        }
        System.out.println(withGuard("hi", true) + " " + withGuard("hi", false) + " " + withGuard(5, false));
    }
}
