/** JLS 8.8.7.1: `outer.super(...)`, and inner classes of a superclass. */
class OuterSuper {
    final String tag;
    OuterSuper(String tag) { this.tag = tag; }
    class In { final int k; In(int k) { this.k = k; } String tag() { return tag + k; } }
    static class Far extends OuterSuper.In {
        Far(OuterSuper o, int k) { o.super(k); }
        String tag() { return "far " + super.tag(); }
    }
    class Near extends In { Near() { super(3); } }
    static class Sub extends OuterSuper {
        Sub() { super("sub"); }
        In here() { return new In(4); }
        class Mine extends In { Mine() { super(5); } String tag() { return super.tag() + tag; } }
        class Given extends In { Given(OuterSuper o) { o.super(6); } String tag() { return super.tag() + Sub.this.tag; } }
    }
    public static void main(String[] args) {
        OuterSuper a = new OuterSuper("a");
        System.out.println(new Far(a, 1).tag() + " " + a.new Near().tag());
        Sub s = new Sub();
        System.out.println(s.here().tag() + " " + s.new Mine().tag() + " " + s.new Given(a).tag());
        System.out.println(new Far(null, 2).tag());
    }
}
