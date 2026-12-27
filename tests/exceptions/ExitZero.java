/** System.exit(0) inside nested calls inside try-with-resources: close and finally do not run. */
class ExitZero {
    static class Res implements AutoCloseable {
        public void close() { System.out.println("close must not print"); }
    }
    static void c() {
        System.out.println("in c");
        System.exit(0);
        System.out.println("after exit");
    }
    static void b() {
        System.out.println("in b");
        c();
        System.out.println("after c");
    }
    public static void main(String[] args) {
        System.out.println("start");
        try (Res r = new Res()) {
            System.out.println("in try");
            b();
            System.out.println("after b");
        } finally {
            System.out.println("finally must not print");
        }
        System.out.println("main end");
    }
}
