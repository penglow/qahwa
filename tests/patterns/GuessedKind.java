public class GuessedKind {
  static int f(int x){return x;} static int g(Object x){return 1;} static double h(double d){return d;} static int h(String s){return 1;}
  static int k(int x){return x;} static int k(String x){return 7;}
  static <T> T id(T t){return t;}
  int fld=3; static GuessedKind pp = new GuessedKind(); int m(int x){return x;}
  static void p(Object o){System.out.println(o);}
  public static void main(String[] a){
    Object o = "abc", i = 5, c='c';
    Object r;
    r = o instanceof String s ? s.length() : 2.0; p(r);
    r = i instanceof Integer n ? n : 2.0; p(r);
    r = i instanceof Integer n ? n + 1 : 2.0; p(r);
    r = i instanceof Integer n ? -n : 2.0; p(r);
    r = i instanceof Integer n ? (int) n : 2.0; p(r);
    r = i instanceof Integer n ? f(n) : 2.0; p(r);
    r = i instanceof Integer n ? g(n) : 2.0; p(r);
    r = i instanceof Integer n ? k(n) : 2.0; p(r);
    r = i instanceof Integer n ? Math.abs(n) : 2.0; p(r);
    r = o instanceof String s ? s.length() + 1 : 2.0; p(r);
    r = o instanceof String s ? Integer.parseInt("1" + s.length()) : 2.0; p(r);
    r = i instanceof Integer n ? new int[]{n}[0] : 2.0; p(r);
    r = i instanceof Integer n ? new int[9][n].length : 2.0; p(r);
    r = i instanceof Integer n ? new int[9][n] == null : 2.0; p(r instanceof Double ? "d" : r);
    r = i instanceof Integer n ? pp.m(n) : 2.0; p(r);
    r = i instanceof Integer n ? pp.fld : 2.0; p(r);
    r = i instanceof Integer n ? 1 : 2.0; p(r);
    r = i instanceof Integer n ? id(n) : 2.0; p(r);
    r = i instanceof Integer n ? id(1) : 2.0; p(r);
    r = i instanceof Integer n ? a.length : 2.0; p(r);
    r = i instanceof Integer n ? (n) : 2.0; p(r);
    r = i instanceof Integer n ? (n > 1 ? 1 : 2) : 2.0; p(r);
    r = i instanceof Integer n ? (n > 1 ? n : 2) : 2.0; p(r);
    r = i instanceof Integer n ? switch (n) { default -> 4; } : 2.0; p(r);
    r = i instanceof Integer n ? switch (1) { default -> n; } : 2.0; p(r);
    r = !(i instanceof Integer n) ? 2.0 : n; p(r);
    r = i instanceof Integer n ? Integer.valueOf(n) : 2.0; p(r);
    r = i instanceof Integer n ? n.intValue() : 2.0; p(r);
    r = i instanceof Integer n ? Integer.valueOf(n).intValue() : 2.0; p(r);
    r = i instanceof Integer n ? (char) (n + 'a') : 2; p(r);
    r = i instanceof Integer n ? n * 2.5 : 2; p(r);
    r = i instanceof Integer n ? (n = 7) : 2.0; p(r);
    r = i instanceof Integer n ? n++ : 2.0; p(r);
    r = i instanceof Integer n ? (f(1) + n) : 2.0; p(r);
    r = i instanceof Integer n && n > 3 ? n : 2.0; p(r);
    r = i instanceof Integer n ? n == 5 : (Object) 2.0; p(r);
    if (i instanceof Integer n) { r = i == null ? 1.0 : n; p(r); r = i instanceof Integer q ? n : 1.0; p(r); }
    r = i instanceof Integer n ? new int[n] .length: 2.0; p(r);
    r = i instanceof Integer n ? new int[]{1}[n - 5] : 2.0; p(r);
    r = i instanceof Integer n ? pp.new Q(n).z : 2.0; p(r);
    r = i instanceof Integer n ? new Q2(n).z : 2.0; p(r);
    r = i instanceof Integer n ? new Q2(n).w() : 2.0; p(r);
  }
  class Q { int z = 1; Q(int a){} } static class Q2 { int z = 1; Q2(int a){} int w() { return 9;} }
}
