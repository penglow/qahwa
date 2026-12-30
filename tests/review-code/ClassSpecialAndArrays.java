public class ClassSpecialAndArrays {
    interface I {}
    static class A implements I {}
    static class B extends A {}
    static class C {}

    public static void main(String[] args) {
        Class<?>[] cs = {
            void.class, boolean.class, byte.class, short.class, char.class,
            int.class, long.class, float.class, double.class,
            int[].class, String[][].class, I[].class, A[].class, B[].class,
        };
        for (Class<?> c : cs) {
            System.out.println(c.getName() + " | " + c.getSimpleName() + " | " + c.getTypeName()
                + " | " + c.getPackageName() + " | " + c.isPrimitive() + " | " + c.isArray()
                + " | " + c.isInterface() + " | comp=" + c.getComponentType());
        }
        I[] ia = new B[2];
        System.out.println("I[].isInstance(B[])=" + I[].class.isInstance(ia));
        System.out.println("A[].isInstance(B[])=" + A[].class.isInstance(ia));
        System.out.println("B[].isInstance(A[])=" + B[].class.isInstance(new A[1]));
        System.out.println("I.isInstance(B)=" + I.class.isInstance(new B()));
        System.out.println("I.isInstance(C)=" + I.class.isInstance(new C()));
        System.out.println("Object[].isInstance(int[])=" + Object[].class.isInstance(new int[1]));
        System.out.println("Object.isInstance(int[])=" + Object.class.isInstance(new int[1]));
        System.out.println("int.isInstance(1)=" + int.class.isInstance(1));
        System.out.println("castB=" + (I.class.cast(new B()) != null));
        System.out.println("castNull=" + int.class.cast(null));
        try { int.class.cast(1); }
        catch (ClassCastException e) { System.out.println("intCastEx=" + e.getMessage()); }
        try { A[].class.cast(new C[1]); }
        catch (ClassCastException e) { System.out.println("arrCastEx=" + e.getMessage()); }
    }
}
