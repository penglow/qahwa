/** A type parameter with another first bound: the method that `javac` adds has to check the result. */
class ResultBridge {
    interface I0 { }
    interface I2 extends I0 { }
    static class V implements I2 { public String toString() { return "V"; } }
    static class C0<U extends I0> { U u; U m7() { return u; } }
    static class C1<U extends Object & I2> extends C0<U> { U m7() { return (U) null; } }
    static class C2<U extends Object & I2> extends C0<U> { U m7() { return (U) (Object) "s"; } }
    static class K0<U extends V> { U u; U m7() { return u; } }
    static class K1<U extends V & I2> extends K0<U> { U m7() { return (U) null; } }
    public static void main(String[] args) {
        System.out.println(new C1<V>().m7());
        C0<V> c = new C1<V>();
        System.out.println(c.m7());
        System.out.println(new K1<V>().m7());
        C0<V> wrong = new C2<V>();
        Object o = wrong.m7();
    }
}
