public class ClassIsInstance {
    interface Shape { }
    static class Circle implements Shape { }
    static class Rect implements Shape { }
    static abstract class Base { }
    static class Sub extends Base { }
    enum E { A, B }
    record R(int x) { }
    public static void main(String[] args) {
        Object o = new Circle();
        System.out.println(Shape.class.isInstance(o));
        System.out.println(Circle.class.isInstance(o));
        System.out.println(Rect.class.isInstance(o));
        System.out.println(Object.class.isInstance(o));
        System.out.println(String.class.isInstance(o));
        System.out.println(Shape.class.isInstance(null));
        System.out.println(Object.class.isInstance(null));
        System.out.println(Base.class.isInstance(new Sub()));
        System.out.println(Base.class.isInstance(new Object()));
        System.out.println(E.class.isInstance(E.A));
        System.out.println(Enum.class.isInstance(E.A));
        System.out.println(R.class.isInstance(new R(1)));
        System.out.println(Record.class.isInstance(new R(1)));
        System.out.println(Object[].class.isInstance(new String[1]));
        System.out.println(String[].class.isInstance(new Object[1]));
        System.out.println(Object.class.isInstance(new int[1]));
        System.out.println(Cloneable.class.isInstance(new int[1]));
        System.out.println(int[].class.isInstance(new int[1]));
        System.out.println(int.class.isInstance(1));
        System.out.println(Integer.class.isInstance(1));
        System.out.println(Cloneable.class.isInstance(new Circle()));
        System.out.println(Comparable.class.isInstance("x"));
        System.out.println(CharSequence.class.isInstance("x"));
        System.out.println(String.class.isInstance("x"));
    }
}
