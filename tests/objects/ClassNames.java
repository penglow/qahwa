// The names that getClass() gives.
class ClassNames {
    interface I { }
    static class Inner implements I { static class Deeper { } }

    static void show(Object o) { System.out.println(o.getClass().getName()); }

    public static void main(String[] args) {
        show(new ClassNames());
        show(new Inner());
        show(new Inner.Deeper());
        show("s");
        show(new Object());
        show(new int[0]);
        show(new long[0][0]);
        show(new Inner[0]);
        show(new String[0][][]);
        show(new boolean[0]);
        System.out.println(new Inner().getClass() == new Inner().getClass());
    }
}
