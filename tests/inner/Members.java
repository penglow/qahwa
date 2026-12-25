/** JLS 8.1.3, 15.8.4, 15.9: inner member classes, `Outer.this`, `outer.new Inner()`. */
class Members {
    int n = 1;
    String name;
    Members(String name) { this.name = name; }
    class In {
        int n = 2;
        static final int K = 9;
        static int made;
        In() { made++; }
        class Deep {
            int n = 3;
            String all() { return name + n + In.this.n + Members.this.n + K; }
            void bump() { Members.this.n++; In.this.n += 10; name += "."; }
        }
        Deep deep() { return new Deep(); }
        Members outer() { return Members.this; }
        String call() { return hello() + Members.this.hello(); }
        String hello() { return "in "; }
    }
    static class Side { class Right { int v = 5; } Right r = new Right(); }
    String hello() { return "out " + name; }
    In make() { return new In(); }
    In other() { return this.new In(); }
    class More extends In { String hello() { return "more "; } int sum() { return n + super.n + Members.this.n; } }

    public static void main(String[] args) {
        Members a = new Members("a"), b = new Members("b");
        In x = a.make(), y = b.new In();
        Members.In.Deep d = x.deep(), e = y.new Deep();
        d.bump();
        d.bump();
        e.bump();
        System.out.println(d.all() + " " + e.all() + " " + a.n + b.n + " " + (x.outer() == a) + " " + In.made);
        System.out.println(x.call() + " " + a.new More().call() + " " + b.new More().sum() + " " + a.other().n);
        System.out.println(new Members("c").new In().new Deep().all() + new Side().r.v + new Side().new Right().v);
        System.out.println(In.K + " " + d.getClass().getName() + " " + d.getClass().getSimpleName());
    }
}
