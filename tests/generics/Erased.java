/** JLS 4.6: what is left at run time. */
class Erased {
    static class A<T> { }
    static class B extends A<String> { }
    static <T> String test(Object o) { return (o instanceof A<?>) + " " + (o instanceof A) + " " + (o instanceof B); }
    @SuppressWarnings("unchecked")
    public static void main(String[] args) {
        System.out.println(test(new A<Integer>()) + " " + test(new B()) + " " + test("s"));
        A<String> a = new B();
        System.out.println(a instanceof B);
        Object o = new A<Integer>();
        A<String> wrong = (A<String>) o;
        System.out.println(wrong.getClass().getName() + " " + (wrong == o));
        A<?>[] many = {new A<>(), new B(), null};
        System.out.println(many.getClass().getSimpleName() + many.length + many[1].getClass());
        A<String>[] typed = (A<String>[]) new A<?>[1];
        typed[0] = a;
        System.out.println(typed[0] == a);
    }
}
