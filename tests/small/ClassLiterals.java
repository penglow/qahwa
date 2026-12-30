public class ClassLiterals {
    interface I { }
    enum E { A, B { } }
    record R(int x) { }
    static class Nested { }
    public static void main(String[] args) {
        Class<?> c = ClassLiterals.class;
        System.out.println(c.getName());
        System.out.println(c.getSimpleName());
        System.out.println(c);
        System.out.println(c == new ClassLiterals().getClass());
        System.out.println(c.hashCode() == ClassLiterals.class.hashCode());
        System.out.println(c.equals(ClassLiterals.class));
        System.out.println(Nested.class.getName());
        System.out.println(Nested.class.getSimpleName());
        System.out.println(Nested.class);
        System.out.println(I.class.getName());
        System.out.println(I.class.getSimpleName());
        System.out.println(I.class);
        System.out.println(E.class.getName());
        System.out.println(E.class.getSimpleName());
        System.out.println(E.class);
        System.out.println(R.class.getName());
        System.out.println(R.class.getSimpleName());
        System.out.println(R.class);
        class Local { }
        System.out.println(Local.class.getSimpleName());
        System.out.println(Local.class.getName());
        Object anon = new Object() { };
        System.out.println(anon.getClass().getSimpleName().isEmpty());
        System.out.println(anon.getClass() == anon.getClass());
        System.out.println(anon.getClass().hashCode() == anon.getClass().hashCode());
    }
}
