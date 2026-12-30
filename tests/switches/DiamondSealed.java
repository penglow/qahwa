// A non-sealed class implementing two sealed interfaces (a diamond).
class DiamondSealed {
    sealed interface I permits A, B {}
    sealed interface J permits A {}
    non-sealed static class A implements I, J {
        final String name;
        A(String name) { this.name = name; }
    }
    static final class B implements I {}

    static String viaI(I i) {
        return switch (i) {
            case A a -> "A:" + a.name;
            case B b -> "B";
        };
    }

    static String viaJ(J j) {
        return switch (j) {
            case A a -> "J-A:" + a.name;
        };
    }

    static String castToJ(I i) {
        if (i instanceof J j) {
            return "also J";
        }
        return "not J";
    }

    public static void main(String[] args) {
        I[] values = { new A("one"), new B(), new A("two") };
        for (I value : values) {
            System.out.println(viaI(value) + " | " + castToJ(value));
        }
        A a = new A("three");
        System.out.println(viaJ(a));
        System.out.println("a is I=" + (a instanceof I));
        System.out.println("a is J=" + (a instanceof J));
        J j = (J) values[0];
        System.out.println("cast back A=" + (((I) j) instanceof A));
        System.out.println("b is J=" + (values[1] instanceof J));
    }
}
