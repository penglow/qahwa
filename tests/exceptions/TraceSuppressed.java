/** JLS 11.3: an uncaught exception with suppressed exceptions that have causes of their own. */
class TraceSuppressed {
    static class Res implements AutoCloseable {
        final String name;
        Res(String name) { this.name = name; }
        public void close() {
            IllegalStateException e = new IllegalStateException("close-" + name);
            e.initCause(new IllegalArgumentException("cause-" + name));
            throw e;
        }
    }
    static void body() {
        RuntimeException e = new RuntimeException("body");
        IllegalStateException manual = new IllegalStateException("manual");
        manual.initCause(new UnsupportedOperationException("manual-cause"));
        e.addSuppressed(manual);
        throw e;
    }
    public static void main(String[] args) {
        System.out.println("start");
        try (Res a = new Res("a"); Res b = new Res("b")) {
            body();
        }
    }
}
