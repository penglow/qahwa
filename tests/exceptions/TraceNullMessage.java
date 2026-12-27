/** JLS 11.3: an uncaught exception with a null message prints without a colon. */
class TraceNullMessage {
    static void fail() {
        throw new RuntimeException();
    }
    public static void main(String[] args) {
        System.out.println("before");
        fail();
    }
}
