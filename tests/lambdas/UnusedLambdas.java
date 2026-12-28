class UnusedLambdas {
    static void id(Runnable... r) { for (Runnable x : r) if (x != null) x.run(); }
    static void t() { StackTraceElement[] s = new Throwable().getStackTrace(); System.out.println(s[1]); }
    static void a() { if (false) { class A { } id(() -> { }); } id(() -> t()); }
    static void b() { if (false) { id(() -> { }); } id(() -> t()); }
    static void c() { if (false) { id(() -> { new Object() { }; }); id(() -> { }); } id(() -> t()); }
    static void d() { if (false) { if (false) { id(() -> { }); } class A { } } id(() -> t()); }
    static void e() { if (true) { id(() -> t()); } else { id(() -> { }); class A { } } id(() -> t()); }
    static void f() { boolean b = true || new Object() { boolean m() { id(() -> { }); return true; } }.m(); id(() -> t()); }
    static void g() { Runnable z = true ? null : () -> { new Object() { }; }; id(() -> t()); }
    static void h() { Runnable z = true ? null : () -> { }; id(() -> t()); }
    public static void main(String[] args) { a(); b(); c(); d(); e(); f(); g(); h(); }
}
