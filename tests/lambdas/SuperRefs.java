import java.util.function.*;

/** JLS 15.13.1: qualified super and interface super method references. */
class SuperRefs {
    interface I {
        default String m() { return "I.m"; }
        default String n() { return "I.n"; }
    }
    static class Base {
        String m() { return "Base.m"; }
        @Override public String toString() { return "Base!"; }
    }
    static class Sub extends Base implements I {
        @Override public String m() { return "Sub.m"; }
        @Override public String toString() { return "Sub!"; }
        Supplier<String> superRef() { return super::m; }
        Supplier<String> ifaceRef() { return I.super::m; }
        Supplier<String> thisRef() { return this::m; }
        Supplier<String> superToString() { return super::toString; }
        Function<String, String> ifaceN() { return s -> I.super.n() + s; }
        class Inner {
            Supplier<String> outerSuper() { return Sub.super::m; }
            Supplier<String> outerThis() { return Sub.this::m; }
            Supplier<String> outerToString() { return Sub.this::toString; }
        }
    }
    static class OnlyIface implements I {
        Supplier<String> ref() { return I.super::n; }
        Supplier<String> other() { return I.super::m; }
    }
    public static void main(String[] args) {
        Sub s = new Sub();
        System.out.println(s.superRef().get() + " " + s.ifaceRef().get() + " " + s.thisRef().get());
        System.out.println(s.superToString().get() + " " + s.ifaceN().apply("+"));
        Sub.Inner in = s.new Inner();
        System.out.println(in.outerSuper().get() + " " + in.outerThis().get() + " "
                + in.outerToString().get());
        OnlyIface oi = new OnlyIface();
        System.out.println(oi.ref().get() + " " + oi.other().get());
    }
}
