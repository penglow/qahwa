/** JLS 8.8.7: what an inner class may use before `super(...)`. */
class BeforeSuper {
    int f = 3;
    static class Base { final int v; Base(int v) { this.v = v; } Base(Object o) { v = o.hashCode(); } }
    class In extends Base {
        final int w;
        In(int p) {
            int q = p + f;
            w = q;
            class Help { int twice() { return q * 2; } }
            super(new Help().twice() + BeforeSuper.this.f);
        }
        In() { super(new Object() { public int hashCode() { return f; } }); w = 0; }
        In(String s) { this(s.length() + f); }
    }
    public static void main(String[] args) {
        BeforeSuper b = new BeforeSuper();
        In i = b.new In(4);
        System.out.println(i.v + " " + i.w + " " + b.new In().v + " " + b.new In("ab").v);
    }
}
