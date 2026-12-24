// Uses: static and instance fields, initialization order
public class StaticCounters {
    static class Base {
        static int made;
        static { System.out.println("static Base"); }
        int id;
        { System.out.println("init block"); }
        Base() { id = ++made; System.out.println("Base() " + id); describe(); }
        void describe() { System.out.println("base " + id); }
    }
    static class Child extends Base {
        static { System.out.println("static Child"); }
        int extra = 9;
        String label = "kid";
        Child() { super(); System.out.println("Child() " + extra); describe(); }
        @Override
        void describe() { System.out.println("child " + extra + " " + label); }
    }
    public static void main(String[] args) {
        System.out.println("main");
        new Child();
        new Base();
        new Child();
        System.out.println(Base.made);
    }
}
