class PrivateVsDefaultRules {
    interface I {
        default String m() { return "default"; }
        default String n() { return "default"; }
        default String p(int x) { return "default"; }
    }
    static class Base {
        private String m() { return "base"; }
        private Object n() { return "base"; }
        private String p(String x) { return "base"; }
    }
    static class Mid extends Base {
        private String m() { return "mid"; }
    }
    static class Sub extends Mid implements I { }
    public static void main(String[] args) {
        System.out.println(new Sub().m());
        System.out.println(new Sub().n());
        System.out.println(new Sub().p(1));
    }
}
