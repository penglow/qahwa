// Switches on type variables with sealed, numeric and unbounded upper bounds.
class TypeVarBounds {
    sealed interface I permits A, B {}
    static final class A implements I, java.io.Serializable {}
    static final class B implements I, java.io.Serializable {}

    static <T extends I> String sealedBound(T t) {
        return switch (t) {
            case A a -> "A";
            case B b -> "B";
        };
    }

    static <T> String unbounded(T t) {
        return switch (t) {
            case Object o -> "object:" + o.getClass().getSimpleName();
        };
    }

    static <T extends Number> String numeric(T t) {
        return switch (t) {
            case Number n -> "number";
        };
    }

    static <T extends I & java.io.Serializable> String both(T t) {
        return switch (t) {
            case A a -> "serial A";
            case B b -> "serial B";
        };
    }

    public static void main(String[] args) {
        A a = new A();
        B b = new B();
        System.out.println(sealedBound(a) + " " + sealedBound(b));
        System.out.println(unbounded("text") + " " + unbounded(Integer.valueOf(3)));
        System.out.println(numeric(5) + " " + numeric(2.5));
        System.out.println(both(a) + " " + both(b));
        I i = a;
        System.out.println("unbounded sealed=" + unbounded(i));
    }
}
