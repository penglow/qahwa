import java.util.function.*;
public class ReferenceNumbers {
    static <T extends Number> T n(int x) { return (T) (Object) (x == 0 ? Integer.valueOf(7) : x == 1 ? (Object) Double.valueOf(3.5) : Byte.valueOf((byte) 2)); }
    static <T> T o(int x) { return (T) (x == 0 ? Integer.valueOf(7) : x == 1 ? Double.valueOf(3.5) : x == 2 ? (Object) 'c' : Boolean.TRUE); }
    static <T extends Comparable<T>> T c(int x) { return (T) (Object) (x == 0 ? Integer.valueOf(7) : x == 2 ? (Object) 'c' : Double.valueOf(3.5)); }
    interface I<T> { int f(T t); } interface L<T> { long f(T t); } interface D<T> { double f(T t); } interface C<T> { char f(T t); } interface B<T> { boolean f(T t); } interface S<T> { short f(T t); }
    static void go(String n, Supplier<Object> s) { try { System.out.println(n + " " + s.get()); } catch (RuntimeException e) { System.out.println(n + " " + e.getMessage()); } }
    public static void main(String[] a) {
        I<Integer> in = ReferenceNumbers::n; L<Integer> ln = ReferenceNumbers::n; D<Integer> dn = ReferenceNumbers::n; S<Integer> sn = ReferenceNumbers::n;
        I<Integer> io = ReferenceNumbers::o; L<Integer> lo = ReferenceNumbers::o; D<Integer> d0 = ReferenceNumbers::o; C<Integer> co = ReferenceNumbers::o; B<Integer> bo = ReferenceNumbers::o; S<Integer> so = ReferenceNumbers::o;
        I<Integer> ic = ReferenceNumbers::c; L<Integer> lc = ReferenceNumbers::c; C<Integer> cc = ReferenceNumbers::c;
        for (int i = 0; i < 4; i++) { int k = i;
            go("in" + i, () -> in.f(k)); go("ln" + i, () -> ln.f(k)); go("dn" + i, () -> dn.f(k)); go("sn" + i, () -> sn.f(k));
            go("io" + i, () -> io.f(k)); go("lo" + i, () -> lo.f(k)); go("do" + i, () -> d0.f(k)); go("co" + i, () -> co.f(k)); go("bo" + i, () -> bo.f(k)); go("so" + i, () -> so.f(k));
            go("ic" + i, () -> ic.f(k)); go("lc" + i, () -> lc.f(k)); go("cc" + i, () -> cc.f(k));
        }
    }
}
