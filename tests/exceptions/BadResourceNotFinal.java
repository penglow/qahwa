/** JLS 14.20.3: a field used as a resource must be final or effectively final. */
class BadResourceNotFinal {
    static class Res implements AutoCloseable {
        public void close() { }
    }
    Res field = new Res();
    public static void main(String[] args) {
        BadResourceNotFinal o = new BadResourceNotFinal();
        try (o.field) {
            System.out.println("body");
        }
    }
}
