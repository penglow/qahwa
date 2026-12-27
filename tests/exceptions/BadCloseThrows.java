/** JLS 14.20.3: close() may throw a checked exception that the try-with-resources must handle. */
class BadCloseThrows {
    static class Res implements AutoCloseable {
        public void close() throws Exception { }
    }
    public static void main(String[] args) {
        try (Res r = new Res()) {
            System.out.println(r);
        }
    }
}
