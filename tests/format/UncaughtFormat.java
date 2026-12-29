// String.format throws an exception that main does not catch.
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
        // The next call is wrong and is not inside a try block.
        String text = String.format("value %d", "not a number");
        System.out.println(text);
        System.out.println("after");
    }
}
