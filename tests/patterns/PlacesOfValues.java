// The same where the value that is tested is computed first.
class PlacesOfValues {
  static Integer[] nn(){return null;}
  static void t(int k, Runnable r){ try { r.run(); System.out.println(k+" ok"); } catch (Throwable e) { while (e.getCause()!=null) e=e.getCause(); System.out.println(k+" "+e.getMessage()); } }
  static Object id(Object a, Object b){return a;}
  static void a(Object o){ if (nn()[0]++ instanceof Object s) { } }
  static void b(Object o){ boolean b = nn()[0]++ instanceof Object s; }
  static void c(Object o){ if (id(o instanceof String u, nn()[0]++) instanceof Object s) { } }
  static void d(Object o){ if (id(id(o, 1) instanceof String u && u != null, nn()[0]++) instanceof Object s) { } }
  static void e(Object o){ if (nn()[0]++ instanceof Integer) { } }
  static void f(Object o){ f2(nn()[0]++ instanceof Object s, 2); }
  static void f2(Object o, Object p){ }
  static void g(Object o){ f2(id(o,o) instanceof Object s, nn()[0]++); }
  static void h(Object o){ f2((Object) nn()[0]++ instanceof Object s && s != null, nn()[0]++); }
  static void i(Object o){ if (o instanceof String u && nn()[0]++ instanceof Object s) { } }
  static void j(Object o){ if (((nn()[0]++) instanceof Object s) || o == null) { } }
  public static void main(String[] args) {
    t(1,()->a("a"));t(2,()->b("a"));t(3,()->c("a"));t(4,()->d("a"));t(5,()->e("a"));t(6,()->f("a"));t(7,()->g("a"));t(8,()->h("a"));t(9,()->i("a"));t(10,()->j("a"));
  }
}
