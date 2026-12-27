/** JLS 14.20.3: an uncaught exception from the body with suppressed exceptions from close. */
class ResourceTrace {
    static class Res implements AutoCloseable {
        final String name;
        Res(String name) { this.name = name; }
        public void close() {
            throw new IllegalStateException("close " + name);
        }
    }
    static void body() {
        throw new IllegalArgumentException("body");
    }
    public static void main(String[] args) {
        System.out.println("start");
        try (Res a = new Res("a"); Res b = new Res("b")) {
            body();
        }
    }
}
