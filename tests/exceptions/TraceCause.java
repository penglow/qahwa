/** JLS 11.3: an uncaught exception with two levels of causes and shared frames shown as "... n more". */
class TraceCause {
    static void root(int n) {
        if (n == 0) throw new IllegalStateException("root cause");
        root(n - 1);
    }
    static void middle() {
        try {
            root(3);
        } catch (RuntimeException e) {
            throw new IllegalArgumentException("middle", e);
        }
    }
    static void top() {
        try {
            middle();
        } catch (RuntimeException e) {
            throw new RuntimeException("top", e);
        }
    }
    public static void main(String[] args) {
        System.out.println("before");
        top();
    }
}
