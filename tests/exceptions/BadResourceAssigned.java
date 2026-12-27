/** JLS 14.20.3: a resource declared in try-with-resources is implicitly final. */
class BadResourceAssigned {
    static class Res implements AutoCloseable {
        public void close() { }
    }
    public static void main(String[] args) {
        try (Res r = new Res()) {
            r = null;
        }
    }
}
