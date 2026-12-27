/** JLS 8.4.6, 11.2: generic throws clauses, sneaky throw through an unchecked cast. */
class GenericThrow {
    static class CheckedA extends Exception { CheckedA(String m) { super(m); } }
    static class CheckedB extends Exception { CheckedB(String m) { super(m); } }
    static class Unchecked extends RuntimeException { Unchecked(String m) { super(m); } }

    static <E extends Exception> void f(E e) throws E {
        throw e;
    }

    static <E extends Throwable> void g(E e) throws E {
        throw e;
    }

    @SuppressWarnings("unchecked")
    static <E extends Throwable> void sneaky(Throwable t) throws E {
        throw (E) t;
    }

    static void sneakyThrow(Throwable t) {
        GenericThrow.<RuntimeException>sneaky(t);
    }

    static <E extends Exception> int callAndCatch(E e) {
        try {
            f(e);
            return 0;
        } catch (Exception caught) {
            return caught == e ? 1 : 2;
        }
    }

    static <E extends Exception> void declared(E e) throws E {
        f(e);
    }

    static void declaredCaller() throws CheckedA, CheckedB {
        declared(new CheckedA("a"));
    }

    public static void main(String[] args) {
        try {
            f(new CheckedA("one"));
        } catch (CheckedA e) {
            System.out.println("A " + e.getMessage());
        }
        try {
            f(new CheckedB("two"));
        } catch (CheckedB e) {
            System.out.println("B " + e.getMessage());
        }
        try {
            f(new Unchecked("three"));
        } catch (RuntimeException e) {
            System.out.println("R " + e.getMessage());
        }
        try {
            g(new CheckedA("gee"));
        } catch (CheckedA e) {
            System.out.println("g " + e.getMessage());
        }
        System.out.println("callAndCatch=" + callAndCatch(new CheckedB("same")));
        try {
            declaredCaller();
        } catch (CheckedA | CheckedB e) {
            System.out.println("decl " + e.getClass().getSimpleName() + " " + e.getMessage());
        }
        // sneaky throw of a checked exception from a method that declares nothing
        try {
            sneakyThrow(new CheckedA("sneaky-a"));
        } catch (Exception e) {
            System.out.println("sneaky " + e.getClass().getName() + " " + e.getMessage());
        }
        try {
            sneakyThrow(new java.io.IOException("sneaky-io"));
        } catch (Exception e) {
            System.out.println("sneaky2 " + e.getClass().getName() + " " + e.getMessage());
        }
        try {
            sneakyThrow(new Unchecked("sneaky-r"));
        } catch (RuntimeException e) {
            System.out.println("sneaky3 " + e.getClass().getSimpleName() + " " + e.getMessage());
        }
        // generic throws through a field and an array
        CheckedA[] arr = {new CheckedA("arr")};
        try {
            for (CheckedA a : arr) f(a);
        } catch (CheckedA e) {
            System.out.println("from array " + e.getMessage());
        }
        // generic exception factory preserving the type
        try {
            throw get(new CheckedB("factory"));
        } catch (CheckedB e) {
            System.out.println("factory " + e.getMessage());
        }
    }

    static <E extends Exception> E get(E e) throws E {
        return e;
    }
}
