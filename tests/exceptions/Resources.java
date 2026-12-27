/** JLS 14.20.3: try-with-resources, order of open and close, existing variables and fields. */
class Resources {
    static class Res implements AutoCloseable {
        final String name;
        Res(String name) {
            this.name = name;
            System.out.println("open " + name);
        }
        public void close() {
            System.out.println("close " + name);
        }
    }
    final Res field = new Res("field");
    static Res make(String n) {
        System.out.println("make " + n);
        return new Res(n);
    }
    static void one() {
        try (Res a = new Res("a")) {
            System.out.println("one body");
        }
        System.out.println("one end");
    }
    static void several() {
        try (Res a = new Res("a"); Res b = new Res("b"); Res c = new Res("c")) {
            System.out.println("several body a=" + a.name + " c=" + c.name);
        }
        System.out.println("several end");
    }
    static void withNull() {
        try (Res a = new Res("a"); Res b = null; Res c = new Res("c")) {
            System.out.println("null body " + (b == null) + " " + c.name);
        }
        System.out.println("null end");
    }
    static void nullOnly() {
        try (Res a = null) {
            System.out.println("nullOnly body");
        }
        System.out.println("nullOnly end");
    }
    void effective() {
        Res local = new Res("local");
        final Res fixed = new Res("fixed");
        Res second = new Res("second");
        try (local; this.field; fixed; second) {
            System.out.println("effective body " + local.name + " " + field.name);
        }
        System.out.println("effective end");
    }
    static void orderOfEval() {
        try (Res a = make("m1"); Res b = make("m2")) {
            System.out.println("order body");
        }
    }
    static void withCatchFinally(int k) {
        try (Res a = new Res("cf" + k)) {
            System.out.println("cf body " + k);
            if (k == 1) throw new IllegalStateException("body fail");
        } catch (RuntimeException e) {
            System.out.println("catch " + k + " " + e.getMessage());
        } finally {
            System.out.println("finally " + k);
        }
    }
    static void withCatchOnly() {
        try (Res a = new Res("co")) {
            System.out.println("co body");
            if (a != null) throw new IllegalArgumentException("co fail");
        } catch (IllegalArgumentException e) {
            System.out.println("co catch " + e.getMessage());
        }
    }
    public static void main(String[] args) {
        one();
        several();
        withNull();
        nullOnly();
        new Resources().effective();
        orderOfEval();
        withCatchFinally(0);
        withCatchFinally(1);
        withCatchOnly();
        try (Res a = new Res("outer")) {
            try (Res b = new Res("inner")) {
                System.out.println("nested body");
            }
            System.out.println("between nested");
        }
        System.out.println("main end");
    }
}
