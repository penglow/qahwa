// String.format throws an exception that main reports with one of its own, which it does not catch.
// (The JDK's own lines inside format are not copied, see "Known problems" in docs/status.md.)
class UncaughtFormat {
    static void printHeader() {
        System.out.println("before");
        System.out.println(String.format("ready: %s", "yes"));
    }

    public static void main(String[] args) {
        printHeader();
        // Correct calls work before the wrong one.
        String good = String.format("count %d", 2);
        System.out.println(good);
        System.out.println("still fine");
        System.out.println(String.format("half: %.1f", 1.5));
        String text;
        try {
            text = String.format("value %d", "not a number");
        } catch (IllegalArgumentException e) {
            throw new IllegalStateException(e.toString());
        }
        System.out.println(text);
        System.out.println("after");
    }
}
