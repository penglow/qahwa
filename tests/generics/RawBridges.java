interface I0<T, R> { default R m1(T t) { return (R) "I0"; } }
interface I2<E> extends I0<String, E> { default E m1(String s) { return (E) "I2"; } }
interface I4<E> extends I0<String, E> { }
class C0<U> implements I2 { public String m1(String s) { return "C0" + (s == null); } }
class C1<U> implements I2<U> { public U m1(String s) { return (U) "C1"; } }
class C2 extends C0<String> { public String m1(String s) { return "C2"; } }
class C3 implements I2 { }
class C4 implements I4 { public String m1(String s) { return "C4"; } }
class C5 extends C3 { public Object m1(String s) { return "C5"; } }
class C6 extends C3 { public Object m1(Object s) { return "C6"; } }
abstract class A0<T> { abstract Object m(T t); }
abstract class A1<E> extends A0<String> { Object m(String s) { return "A1"; } }
class A2 extends A1 { Object m(String s) { return "A2" + s.length(); } }
class A3 extends A1 { }
class A4 extends A2 { Object m(String s) { return "A4" + s.length(); } }
public class RawBridges {
    public static void main(String[] a) {
        Object[] all = {new C0(), new C1(), new C2(), new C3(), new C4(), new C5(), new C6()};
        for (Object o : all) { System.out.println(((I0) o).m1("ok")); if (o instanceof I2) System.out.println(((I2) o).m1("ok")); }
        A0 x = new A2(); System.out.println(x.m("abc"));
        A0 y = new A3(); System.out.println(y.m("abc"));
        A0 z = new A4(); System.out.println(z.m("abc"));
        System.out.println(((A1) z).m("abc"));
    }
}
