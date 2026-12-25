/** JLS 15.12.4.5: methods called through an erased signature. */
class Bridges {
    interface Sink<T> { void take(T t); default void twice(T t) { take(t); take(t); } }
    interface Source<T> { T give(); }
    static class Words implements Sink<String>, Source<String>, Comparable<Words> {
        String all = "";
        public void take(String s) { all += s.length() + s; }
        public String give() { return all; }
        public int compareTo(Words o) { return all.compareTo(o.all); }
    }
    static class Loud extends Words {
        @Override public void take(String s) { super.take(s + "!"); }
        @Override public String give() { return super.give() + "?"; }
    }
    static abstract class Op<A, R> { abstract R apply(A a); R twice(A a) { apply(a); return apply(a); } }
    static class Length extends Op<String, Integer> { int n; Integer apply(String s) { n++; return s.length() * n; } }
    static class Same<X> extends Op<X, X> { X apply(X x) { return x; } }
    static class Shout extends Same<String> { String apply(String s) { return s + "!!"; } }
    static <T> void send(Sink<? super T> s, T t) { s.twice(t); }
    static <T extends Comparable<T>> int cmp(T a, T b) { return a.compareTo(b); }
    static class Parent { Object make() { return "parent"; } void eat(Object o) { System.out.println("any " + o); } }
    static class Child extends Parent { String make() { return "child"; } void eat(String s) { System.out.println("string " + s); } }
    interface Both<T> extends Sink<T>, Source<T> { }
    static class Num implements Both<Integer> {
        int n;
        public void take(Integer i) { n += i; }
        public Integer give() { return n; }
    }

    public static void main(String[] args) {
        Words w = new Words(), l = new Loud();
        send(w, "ab");
        send(l, "c");
        System.out.println(w.give() + " " + l.give() + " " + ((Source<?>) l).give() + " " + cmp(w, l));
        Op<String, Integer> op = new Length();
        System.out.println(op.twice("abc") + op.apply("d"));
        Op<String, String> same = new Shout();
        System.out.println(same.twice("s") + new Same<Integer>().twice(4));
        Parent p = new Child();
        System.out.println(p.make());
        p.eat("x");
        new Child().eat("x");
        new Child().eat((Object) "x");
        Both<Integer> b = new Num();
        b.twice(21);
        int n = b.give();
        System.out.println(n);
        Source<? extends Number> s = new Num();
        System.out.println(s.give().doubleValue());
    }
}
