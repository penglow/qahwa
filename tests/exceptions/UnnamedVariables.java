/** JLS 14.4: local variables, resources and parameters of `catch` without a name. */
class UnnamedVariables {
    static class Door implements AutoCloseable {
        final String name;
        Door(String name) { this.name = name; System.out.println("open " + name); }
        public void close() { System.out.println("close " + name); }
    }
    static int count;
    static int next(String s) { System.out.println(s); return ++count; }
    public static void main(String[] args) {
        int _ = next("a");
        int _ = next("b"), _ = next("c"), d = next("d");
        var _ = "text";
        long _ = 1;
        Object _ = new int[] {1};
        for (int _ : new int[] {1, 2}) next("loop");
        for (int i = 0, _ = next("init"); i < 2; i++) System.out.println(i);
        try (Door _ = new Door("one"); var _ = new Door("two"); Door three = new Door("three")) {
            System.out.println(three.name);
            throw new IllegalStateException("in");
        } catch (IllegalStateException | NullPointerException _) {
            System.out.println("caught");
        }
        try {
            int _ = 1 / (d - 4);
        } catch (final RuntimeException _) {
            int _ = next("again");
        }
        Runnable r = () -> { int _ = next("lambda"); { int _ = next("inner"); } };
        r.run();
        String none = null;
        int _ = none.length();
    }
}
