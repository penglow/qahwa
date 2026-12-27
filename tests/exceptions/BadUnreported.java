/** JLS 8.4.6, 11.2.1: a checked exception thrown but neither caught nor declared. */
class BadUnreported {
    static void run() {
        throw new java.io.IOException("missing");
    }
    public static void main(String[] args) {
        run();
    }
}
