import java.util.function.*;
import java.util.*;
public class NamesAndMessages {
  interface R { void run(); }
  static class A { int f; void go(){} static int[] none; }
  static void t(R r) {
    try { r.run(); System.out.println("ok"); } catch (Throwable t) { System.out.println(t.getMessage()); for (StackTraceElement e : t.getStackTrace()) if (e.getMethodName().contains("lambda") || e.getMethodName().contains("init")) System.out.println("   " + e.getMethodName()); }
  }
  static final boolean DEBUG = false;
  A fa;
  R fld = () -> { A z = null; z.go(); };
  static R sfld = () -> { A z = null; z.go(); };
  NamesAndMessages() { t(() -> { fa.go(); }); t(fld); }
  NamesAndMessages(int k) { t(() -> { this.fa.go(); }); t(fld); }
  R fld2 = () -> { A z = null; z.go(); };
  void inst(A p) {
    A q = p;
    t(() -> { fa.f = 1; });
    t(() -> { p.go(); });
    t(() -> { q.go(); });
    t(() -> { long l = 1; A z = q; z.go(); });
    t(() -> { t(() -> { q.go(); }); q.go(); });
    class Loc { void m() { q.go(); } }
    t(() -> { new Loc().m(); });
    t(() -> { new Object() { void m() { t(() -> { q.go(); p.go(); }); } }.m(); });
    t(fld2);
    t(sfld);
    for (A e : new A[]{null}) { t(() -> { e.go(); }); t(() -> { A[] es = {e}; es[0].go(); }); }
    BiFunction<Integer, A, Integer> bf = (i, a) -> a.f + i;
    t(() -> bf.apply(null, null));
    t(() -> bf.apply(null, new A()));
    BiFunction<Long, A, Object> bg = (i, a) -> { A c = q; long h = 4; return a.f + (c.f + i); };
    t(() -> bg.apply(null, new A()));
    if (DEBUG) { t(() -> {}); }
    if (false) t(() -> { q.go(); });
    R x = DEBUG ? () -> {} : () -> { q.go(); };
    t(x);
    boolean b = DEBUG && test(() -> {});
    while (true) { t(() -> { q.go(); }); if (p == null) break; }
    try { throw null; } catch (NullPointerException ex) { t(() -> { ex.getCause().getMessage(); }); }
    int sw = switch (1) { case 1 -> { t(() -> { q.go(); }); yield 1; } default -> 2; };
    t(() -> { A z = null; if (z == null) { long g = 1; A y = z; y.go(); } });
  }
  static boolean test(R r) { return true; }
  void inst(int over) { t(() -> { fa.go(); }); }
  static void gen() { t(() -> { sfld = null; sfld.run(); }); t(() -> A.none[0]++); Object o = null; t(() -> o.hashCode()); t(o::hashCode); }
  public static void main(String[] a) { new NamesAndMessages().inst(null); new NamesAndMessages(1).inst(3); gen(); }
}
