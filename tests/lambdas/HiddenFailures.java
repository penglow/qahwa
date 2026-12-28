import java.util.function.*;
import java.util.*;
public class HiddenFailures {
  static class Box<T> { T v; Box(T v){this.v=v;} T get(){return v;} void set(T x){v=x;} }
  interface ToLong { long f(); }
  interface UseInt { void f(Integer i); }
  interface S { String f(); }
  interface G<T> { T f(); }
  static void take(int i) { System.out.println("take " + i); }
  static void takeS(String s) { System.out.println("takeS " + s); }
  static <T> T[] arr(T... x) { return x; }
  static <T extends Number> int sum(T... x) { return x.length; }
  static int nul() { return 1; }
  static Integer nulI() { return null; }
  static void t(Runnable r) {
    try { r.run(); System.out.println("ok"); } catch (Throwable t) { System.out.println(t); for (StackTraceElement e : t.getStackTrace()) System.out.println("   " + e); }
  }
  @SuppressWarnings({"unchecked","rawtypes"})
  public static void main(String[] a) {
    Box<String> b = new Box(5);
    G<String> g = b::get;
    t(() -> { Object o = ((G) g).f(); System.out.println(o); });
    S s = b::get;
    t(() -> { Object o = s.f(); });
    UseInt u = HiddenFailures::take;
    t(() -> u.f(null));
    ToLong l = HiddenFailures::nulI;
    t(() -> l.f());
    Consumer<String> c = HiddenFailures::takeS;
    t(() -> ((Consumer) c).accept(7));
    Function<String,String[]> f = HiddenFailures::arr;
    t(() -> { Object q0 = f.apply("x"); System.out.println(q0.getClass().getName()); });
    Function<String,Object> f2 = HiddenFailures::arr;
    t(() -> System.out.println(f2.apply("x").getClass().getName()));
    BiFunction<Integer,Integer,Object> f3 = HiddenFailures::arr;
    t(() -> System.out.println(f3.apply(1,2).getClass().getName()));
    Function<String,Integer> len = String::length;
    t(() -> len.apply(null));
    Box<String> nb = null;
    t(() -> { G<String> q = nb::get; });
    Function<Integer,int[]> mk = int[]::new;
    t(() -> mk.apply(-1));
    t(() -> mk.apply(null));
    IntFunction<int[][]> mk2 = int[][]::new;
    t(() -> mk2.apply(-2));
    Function<String,Integer> lx = x -> x.length();
    t(() -> ((Function) lx).apply(3));
    t(() -> lx.apply(null));
    Object cap = a.length > 5 ? "" : null; int[] arr = null; String s2 = null; long q = 3;
    t(() -> { long z = q; String w = null; w.length(); });
    t(() -> { arr[0] = 1; });
    t(() -> { int k = s2.length(); });
    Function<int[],Integer> p = x -> { int[] y = x; return y[0] + (int) q; };
    t(() -> p.apply(null));
    IntBinaryOperator div = (x, y) -> x / y;
    t(() -> div.applyAsInt(1, 0));
    Supplier<Integer> un = () -> { Integer z = null; int k = z; return k; };
    t(un::get);
    Function<Integer,Integer> inc = x -> x + 1;
    t(() -> inc.apply(null));
  }
}
