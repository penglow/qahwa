// The numbers that null messages give to variables without a name, next to variables of patterns.
import java.util.function.*;
class Places {
  static void t(int k, Runnable r){ try { r.run(); System.out.println(k+" ok"); } catch (Throwable e) { while (e.getCause()!=null) e=e.getCause(); System.out.println(k+" "+e.getMessage()); } }
  static Integer[] nn(){return null;}
  static boolean never(){return false;}
  static void a(Object o){ if (!(o instanceof String s) || o instanceof Object x && never()) return; nn()[0]++; }
  static void b(Object o){ if (o instanceof Object x && never() || !(o instanceof String s)) return; long z=0; nn()[0]++; }
  static class F { Object o="x"; int f = o instanceof String s ? nn()[0]++ : 0; }
  static class G { Object o="x"; boolean q = o instanceof String s; int f = nn()[0]++; }
  static class H { static Object o="x"; static int f = o instanceof String s ? nn()[0]++ : 0; }
  static class I { static Object o="x"; static { boolean h = o instanceof String s; nn()[0]++; } }
  static void i(Object o){ int k = switch (o instanceof String s ? 1 : 0) { default -> { int u = o instanceof String v ? 1 : 0; yield nn()[0]++; } }; }
  static void j(Object o){ switch (o instanceof String s ? 1 : 0) { case 1: if (!(o instanceof String v)) break; nn()[0]++; } }
  static void k(Object o){ for (Object q : o instanceof String s ? new Object[1] : null) nn()[0]++; }
  static void l(Object o){ if (o instanceof String s) for (int i=0;;) nn()[0]++; }
  static void m(Object o){ int a = o instanceof String s ? 1 : 0, b = o instanceof String v ? nn()[0]++ : 0; }
  static void n(Object o){ int a; a = o instanceof String s ? 1 : nn()[0]++; int b = nn()[0]++; }
  static void p(Object o){ for (int i = o instanceof String s ? 1 : 0, j = o instanceof String v ? 1:0; ; ) nn()[0]++; }
  static void q(Object o){ for (int i = 0; ; i += o instanceof String s ? 1 : 0) nn()[0]++; }
  static void r(Object o){ for (;;) if (!(o instanceof String s)) return; else { nn()[0]++; } }
  static void v(Object o){ do { if (!(o instanceof String s)) continue; int g=0; nn()[0]++; } while (true); }
  static void w(Object o){ try { if (!(o instanceof String s)) return; } finally { nn()[0]++; } }
  static void x(Object o){ if (!(o instanceof String s)) return; try { never(); } finally { nn()[0]++; } }
  static void y(Object o){ int k=0; if (o instanceof String s && k==0) k=1; else if (!(o instanceof String v)) return; nn()[0]++; }
  static void z(Object o){ lab: if (!(o instanceof String s)) return; nn()[0]++; }
  static void aa(Object o){ while (true) { if (!(o instanceof String s)) break; if (!(o instanceof String v)) break; nn()[0]++; } }
  static void dd(Object o){ int k = switch (1) { default -> o instanceof String v ? nn()[0]++ : 0; }; }
  Object f; Places(Object o){ this(o instanceof String s, o); nn()[0]++; } Places(boolean b, Object o){ boolean c = o instanceof String s; nn()[0]++; }
  static void hh(Object o){ if (!(o instanceof String s)) { throw new Error(); } else if (!(o instanceof String v)) return; nn()[0]++; }
  public static void main(String[] args) {
    t(1,()->a("a"));t(2,()->b("a"));t(5,()->new F());t(6,()->new G());t(7,()->new H());t(8,()->new I());t(9,()->i("a"));t(10,()->j("a"));t(11,()->k("a"));t(12,()->l("a"));t(13,()->m("a"));t(14,()->n("3"));t(15,()->p("a"));t(16,()->q("a"));t(17,()->r("a"));t(19,()->v("a"));t(20,()->w("a"));t(21,()->x("a"));t(22,()->y("a"));t(23,()->z("a"));t(24,()->aa("a"));t(27,()->dd("a"));t(28,()->new Places("a"));t(29,()->new Places(true, "a"));t(30,()->hh("a"));
  }
}
