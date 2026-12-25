/** JLS 8.4.8, 8.4.2: members inherited through type arguments; same erasure; overloads that differ by erasure. */
class Inherited {
    static class Top<A, B> {
        A a; B b;
        String show(A x) { return "A " + x; }
        String show(B x, int n) { return "B " + x + n; }
        <C> String gen(C c, A x) { return "gen " + c + x; }
    }
    static class Mid<X> extends Top<X, String> { String show(X x) { return "Mid " + super.show(x); } }
    static class Low extends Mid<Integer> {
        @Override String show(Integer i) { return "Low " + super.show(i) + (i + a) + b.length(); }
        @Override <D> String gen(D d, Integer x) { return "low" + super.gen(d, x + 1); }
    }
    interface Has<T> { T get(); }
    interface HasInt extends Has<Integer> { Integer get(); }
    static class Five implements HasInt { public Integer get() { return 5; } }
    static abstract class Partly<T> implements Has<T> { T twice() { get(); return get(); } }
    static class Str extends Partly<String> { int n; public String get() { return "s" + n++; } }
    static int over(Has<?> h) { return 1; }
    static int over(HasInt h) { return 2; }
    static int over(Object h) { return 3; }

    public static void main(String[] args) {
        Low l = new Low();
        l.a = 4;
        l.b = "abc";
        System.out.println(l.show(1) + " " + l.show("s", 2) + " " + l.gen('c', 3));
        Top<Integer, String> t = l;
        System.out.println(t.show(7) + t.gen("g", 8) + t.a++ + l.a);
        Has<Integer> h = new Five();
        int x = h.get() + new Five().get();
        System.out.println(x + new Str().twice() + over(h) + over(new Five()) + over(new Str()) + over("x"));
    }
}
