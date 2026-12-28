class ReferenceObjects {
    interface Num { int num(int a, int b); }
    static class M { int s(int a, int... b) { return a; } int t(int a, int b) { return a; } }
    static M m = new M();
    static M mm() { return m; }
    static int zero = 0;
    static void a() { int v =
        ((Num) new M()::t).num((-1 / zero), 40); }
    static void b() { int v =
        ((Num) new M()::s).num((-1 / zero), 40); }
    static void c() { int v =
        ((Num) m::t).num((-1 / zero), 40); }
    static void d() { int v =
        ((Num) m::s).num((-1 / zero), 40); }
    static void e() { int v =
        ((Num) mm()::t).num((-1 / zero), 40); }
    static void f() { int v =
        ((Num) mm()::s).num((-1 / zero), 40); }
    static void g() { M l = m; int v =
        ((Num) l::t).num((-1 / zero), 40); }
    static void h() { M l = m; int v =
        ((Num) l::s).num((-1 / zero), 40); }
    static void i() { int v =
        ((Num) Math::max).num((-1 / zero), 40); }
    static void j() { int v =
        ((Num) (x, y) -> x).num((-1 / zero), 40); }
    static void k() { m = null; int v =
        ((Num) m::s).num((-1 / zero), 40); }
    static void l() { m = null; int v =
        ((Num) m::t).num((-1 / zero), 40); }
    static void n() { M o = new M(); int v = zero + (zero > 1 ? 1 :
        ((Num) o::s).num((-1 / zero), 40)); }
    public static void main(String[] args) {
        Runnable[] all = {ReferenceObjects::a, ReferenceObjects::b, ReferenceObjects::c, ReferenceObjects::d, ReferenceObjects::e, ReferenceObjects::f, ReferenceObjects::g, ReferenceObjects::h, ReferenceObjects::i, ReferenceObjects::j, ReferenceObjects::k, ReferenceObjects::l, ReferenceObjects::n};
        for (Runnable r : all) try { r.run(); } catch (RuntimeException e) { System.out.println(e.getStackTrace()[0] + " " + e.getMessage()); }
    }
}
