import java.util.*;
public class Inner {
  static class Base { Base() { show(); } void show() {} }
  int f = 1;
  class In extends Base { int g = 2; void show() { System.out.println("in " + g + " " + Inner.this.f); } }
  static <T> void raw(List<T> l) {}
  static void who(Object o) { Class<?> c = o.getClass(); System.out.println(c.getName() + "|" + c.getSimpleName() + "|" + c.isAnonymousClass()); }
  public static void main(String[] a) {
    int k = 7; String s = "x";
    class Loc extends Base { void show() { System.out.println("loc " + k + s); } class Deep {} }
    new Loc(); Inner n = new Inner(); n.new In();
    who(new Loc()); who(new Object() {}); who(n.new In()); who(new Loc().new Deep());
    Runnable r = new Runnable() { int c = k; public void run() { class Loc {} who(new Loc()); System.out.println(c + s + this.getClass().getName()); } }; r.run();
    var an = new Object() { int hidden = 3; int twice() { return hidden * 2; } }; System.out.println(an.twice());
    Inner nu = null;
    Object o = new ArrayList<String>() {{ add("init"); }}; System.out.println(o); who(o);
    for (Comparator<String> c : List.of(Comparator.<String>naturalOrder())) System.out.println(c.compare("a","b"));
    System.out.println(nu.new In());
  } }
