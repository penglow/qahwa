class BoundOrder {
    interface I<T> { }
    interface J<T> { }
    static class V implements I<V>, J<V> { }
    static class P { <T extends I<T> & J<T>> void f(T t) { System.out.println("P"); } }
    static class Q extends P { <T extends J<T> & I<T>> void f(T t) { System.out.println("Q"); } }
    public static void main(String[] args) {
        P p = new Q();
        p.f(new V());
        new Q().f(new V());
        ((P) new Q()).<V>f(null);
    }
}
