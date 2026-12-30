// JLS 14.20.3: a resource of an intersection type that is AutoCloseable.
class TryResources {
    interface A extends AutoCloseable { String a(); void close(); }
    interface B { String b(); }
    static class R1 implements A, B {
        public String a() { return "r1a"; } public String b() { return "r1b"; }
        public void close() { System.out.println("close1"); }
    }
    static class R2 implements A, B {
        public String a() { return "r2a"; } public String b() { return "r2b"; }
        public void close() { System.out.println("close2"); }
    }
    public static void main(String[] args) {
        boolean f = args.length == 0;
        var x = f ? new R1() : new R2();
        try (x) {
            System.out.println(x.a() + x.b());
        }
        try (var y = f ? new R1() : new R2()) {
            System.out.println(y.a() + y.b());
        }
    }
}
