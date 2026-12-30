/** JLS 14.18-100#3: a throw with no enclosing try ends the thread. */
class UncaughtThrow {
    static void fail() {
        throw new IllegalArgumentException("ends thread");
    }

    // jls: 14.18-100#3
    public static void main(String[] args) {
        System.out.println("start");
        fail();
    }
}
