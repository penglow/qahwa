/** A multi-line lambda and multi-line call chains in a stack trace. */
class TraceOverLines {
    interface Fn { int f(int x); }
    static class Chain {
        final int v;
        Chain(int v) { this.v = v; }
        Chain step(int x) { return new Chain(v + x); }
        int boom() { throw new IllegalStateException("boom " + v); }
    }
    static Fn make(int k) {
        return x -> {
            int a = x + k;
            int b = a * 2;
            return new Chain(b)
                .step(1)
                .step(2)
                .boom();
        };
    }
    public static void main(String[] args) {
        Fn ok = x -> {
            int a = x + 1;
            int b = a * 2;
            return b;
        };
        System.out.println(ok.f(3));
        int total = new Chain(10)
            .step(1)
            .step(2)
            .v;
        System.out.println(total);
        System.out.println(
            new Chain(
                make(2).f(5))
                .step(1)
                .v);
    }
}
