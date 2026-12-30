class BaseS { static String x = null; }
class MidS extends BaseS {
    class Inner {
        void f() { System.out.println(MidS.super.x.length()); }
    }
}
class BaseI { String y = null; }
class MidI extends BaseI {
    class Inner {
        void f() { System.out.println(MidI.super.y.length()); }
    }
}
class BaseA { static String[] z = null; }
class MidA extends BaseA {
    class Inner {
        void f() { System.out.println(MidA.super.z.length); }
    }
}
class BaseU { static String w = null; }
class MidU extends BaseU {
    void f() { System.out.println(super.w.length()); }
}
class SuperAccessor {
    static void show(Runnable r) {
        try { r.run(); } catch (RuntimeException e) { System.out.println(e.getMessage()); }
    }
    public static void main(String[] args) {
        show(() -> new MidS().new Inner().f());
        show(() -> new MidI().new Inner().f());
        show(() -> new MidA().new Inner().f());
        show(() -> new MidU().f());
    }
}
