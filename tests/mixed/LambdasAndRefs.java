// JLS 15.13, 15.27, 18.*: lambdas and method references with an intersection result or target.
import java.io.*;
import java.util.function.*;
class LambdasAndRefs {
    interface A { String a(); }
    interface B { String b(); }
    interface F { String run(); default String da() { return "da:" + run(); } }
    interface G { default String db() { return "db"; } }
    static class X implements A, B { public String a() { return "xa"; } public String b() { return "xb"; } }
    static class Y implements A, B { public String a() { return "ya"; } public String b() { return "yb"; } }
    static <T> T apply(Supplier<T> s) { return s.get(); }
    static <T extends A & B> T make(Supplier<T> s) { return s.get(); }
    public static void main(String[] args) {
        boolean f = args.length == 0;
        var got = apply(() -> f ? new X() : new Y());
        System.out.println(got.a() + got.b());
        var made = make(() -> f ? new X() : new Y());
        System.out.println(made.a() + made.b());
        var ref = make(f ? X::new : Y::new);
        System.out.println(ref.a() + ref.b());
        var r = (Runnable & Serializable) () -> System.out.println("run");
        r.run();
        var m = (F & G & Serializable) () -> "v";
        System.out.println(m.run() + m.da() + m.db());
        Function<String, Integer> length = String::length;
        System.out.println(length.apply("abc"));
    }
}
