/** JLS 6.4, 8.1.2: a type parameter hides classes of the same name; statics belong to the class, not to a type. */
class StaticsAndNames {
    static class String2 { }
    static class Count<T> { static int n; T t; Count() { n++; } static <T> T make(T t) { return t; } <T> T other(T t) { return t; } }
    static class Hide<String2> { String2 v; }
    static class Outer<T> { static class In<T> { T t; } In<Integer> in = new In<>(); T t; }
    static <Integer> Integer odd(Integer i) { return i; }
    public static void main(String[] args) {
        new Count<String>();
        new Count<Long>();
        System.out.println(Count.n + Count.make("x") + new Count<Long>().other('y') + Count.n);
        Hide<Integer> h = new Hide<>();
        h.v = 6;
        Outer<String> o = new Outer<>();
        o.in.t = 7;
        o.t = "t";
        Outer.In<Character> c = new Outer.In<>();
        c.t = 'c';
        System.out.println(h.v + o.in.t + o.t + c.t + odd("s"));
        System.out.println(new Count<Integer>().getClass() == new Count<String>().getClass());
    }
}
