public class ClassPredicates {
    interface I { }
    enum E { A { }, B }
    record R(int x) { }
    static abstract class Base { }
    static class Sub extends Base { }
    public static void main(String[] args) {
        System.out.println(ClassPredicates.class.isInterface() + " " + I.class.isInterface());
        System.out.println(int.class.isPrimitive() + " " + void.class.isPrimitive() + " " + ClassPredicates.class.isPrimitive() + " " + int[].class.isPrimitive());
        System.out.println(int[].class.isArray() + " " + int[][].class.isArray() + " " + int.class.isArray() + " " + ClassPredicates.class.isArray());
        System.out.println(E.class.isEnum() + " " + E.A.getClass().isEnum() + " " + R.class.isEnum() + " " + I.class.isEnum());
        System.out.println(R.class.isRecord() + " " + E.class.isRecord() + " " + ClassPredicates.class.isRecord());
        System.out.println(int[].class.getComponentType() == int.class);
        System.out.println(String[][].class.getComponentType() == String[].class);
        System.out.println(Object.class.getComponentType() == null);
        System.out.println(void.class.getComponentType() == null);
        System.out.println(Base.class.isInstance(new Sub()));
        System.out.println(Sub.class.isInstance(new Base() { }));
        System.out.println(E.A.getClass().getSimpleName().isEmpty());
    }
}
