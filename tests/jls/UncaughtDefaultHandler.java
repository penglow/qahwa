/** JLS 11.3.300-B#2: an uncaught exception is printed by the default handler. */
class UncaughtDefaultHandler {
    // jls: 11.3-300-B#2
    public static void main(String[] args) {
        System.out.println("before");
        throw new IllegalStateException("uncaught default");
    }
}
