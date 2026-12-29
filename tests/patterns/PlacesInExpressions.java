// The numbers that null messages give to variables without a name, next to variables of patterns.
class PlacesInExpressions {
  static class C { Integer a; Integer[] z; int p; }
  static C c(){return new C();}
  static Integer[] nn(){return null;}
  static boolean no(){return false;}
  static void f(Object a, Object b){}
  static void t(int k, Runnable r){ try { r.run(); System.out.println(k+" ok"); } catch (Throwable e) { while (e.getCause()!=null) e=e.getCause(); System.out.println(k+" "+e.getMessage()); } }
  static void a(Object o){ f((o instanceof String s ? 1 : 0) + nn()[0]++, 1); }
  static void b(Object o){ f(o instanceof String s, nn()[0]++); }
  static void c(Object o){ f(!(o instanceof String s) == nn()[0]++ > 0, 1); }
  static void d(Object o){ f(no() | o instanceof String s | nn()[0]++ > 0, 1); }
  static void e(Object o){ f(no() ? o instanceof String s ? 1 : 0 : nn()[0]++, 1); }
  static void g(Object o){ f(no() || (o instanceof String s ? 1 : 0) > 3 || nn()[0]++ > 0, 1); }
  static void h(Object o){ f(o instanceof String s && s.length() > 3 || nn()[0]++ > 0, 1); }
  static void i(Object o){ f(no() && o instanceof String s ? 1 : nn()[0]++, 1); }
  static void j(Object o){ f(o instanceof String s ? 1 : 0, nn()[0]++); }
  static void k(Object o){ boolean b = (o instanceof String s) == nn()[0]++ > 0; }
  static void l(Object o){ f((o instanceof String s ? 1 : 0) > nn()[0]++ ? 1 : 0, 1); }
  static void m(Object o){ if ((o instanceof String s ? 1 : 0) > nn()[0]++) return; }
  static void p(Object o){ f(no() || !(o instanceof String s ? no() : no()) && nn()[0]++ > 0, 1); }
  static Object q(Object o){ return o instanceof String s && o instanceof String u && nn()[0]++ > 0; }
  static Object r(Object o){ return (o instanceof String s ? o instanceof String u ? 1 : 0 : 0) + nn()[0]++; }
  static Object s(Object o){ return o instanceof String s ? o instanceof String u ? nn()[0]++ : 0 : 0; }
  static Object u(Object o){ return (o instanceof String s ? 1 : 0) + (o instanceof String u ? nn()[0]++ : 0); }
  static Object v(Object o){ return no() ? 1 : (o instanceof String s ? 1 : 0) + nn()[0]++; }
  static Object w(Object o){ return no() ? 1 : f2(o instanceof String s, nn()[0]++); }
  static Object f2(Object a, Object b){return a;}
  static Object x(Object o){ return no() || f2(o instanceof String s, nn()[0]++) == null; }
  static Object y(Object o){ return new Object[] { o instanceof String s, nn()[0]++ }; }
  static Object z(Object o){ return (Object) (o instanceof String s && no() ? "" : nn()[0]++); }
  static void aa(Object o){ throw (o instanceof String s ? nn()[0]++ : 0) > 0 ? null : new RuntimeException(); }
  static void bb(Object o){ throw f2(o instanceof String s, nn()[0]++) == null ? null : new RuntimeException(); }
  static void cc(Object o){ int q = switch (1) { default -> { yield (o instanceof String s ? 1 : 0) + nn()[0]++; } }; }
  static void dd(Object o){ while ((o instanceof String s ? 1 : 0) > nn()[0]++) return; }
  static void ee(Object o){ switch ((o instanceof String s ? 1 : 0) + nn()[0]++) { default: } }
  static void ff(Object o){ for (int i = (o instanceof String s ? 1 : 0) + nn()[0]++; ; ) { } }
  static void gg(Object o){ for (Object k : new Object[(o instanceof String s ? 1 : 0) + nn()[0]++]) { } }
  static void hh(Object o){ switch (o instanceof String s ? nn()[0]++ : 0) { default: } }
  static void ii(Object o){ for (Object k : new Object[o instanceof String s ? nn()[0]++ : 0]) { } }
  static void jj(Object o){ do { } while ((o instanceof String s ? 1 : 0) > nn()[0]++); }
  static void kk(Object o){ for (;;c().a += o instanceof String s ? 1 : 0) { } }
  static void ll(Object o){ if (f2(o instanceof String s, 1) == nn()[0]++) return; }
  static void mm(Object o){ if (no() || f2(o instanceof String s, 1) == nn()[0]++) return; }
  static void nna(Object o){ for (Object k : new Object[nn()[0]++]) { } }
  static void nnb(Object o){ for (Object k : java.util.List.of(nn()[0]++)) { } }
  static void nnc(Object o){ int[] v = null; for (int k : v) { } }
  static void nnd(Object o){ for (int k : new int[][]{null}[0]) { } }
  static void nne(Object o){ for (Object k : (Iterable<Object>) null) { } }
  public static void main(String[] args) {
    t(1,()->a("a"));t(2,()->b("a"));t(3,()->c("a"));t(4,()->d("a"));t(5,()->e("a"));t(7,()->g("a"));t(8,()->h("abcd"));t(9,()->i("a"));t(10,()->j("a"));t(11,()->k("a"));t(12,()->l("a"));t(13,()->m("a"));t(14,()->p("a"));t(15,()->q("a"));t(16,()->r("a"));t(17,()->s("a"));t(18,()->u("a"));t(19,()->v("a"));t(20,()->w("a"));t(21,()->x("a"));t(22,()->y("a"));t(23,()->z("a"));t(24,()->aa("a"));t(25,()->bb("a"));t(26,()->cc("a"));t(27,()->dd("a"));t(28,()->ee("a"));t(29,()->ff("a"));t(30,()->gg("a"));t(31,()->hh("a"));t(32,()->ii("a"));t(33,()->jj("a"));t(34,()->kk("a"));t(35,()->ll("a"));t(37,()->nna(1));t(38,()->nnb(1));t(39,()->nnc(1));t(40,()->nnd(1));t(41,()->nne(1));t(36,()->mm("a"));
  }
}
