/** JLS 14.20.3, 14.20.3.1-500: basic try-with-resources for multiple resources. */
class ResourcesMany {
    static class Res implements AutoCloseable {
        final String name;
        final boolean failClose;
        Res(String name, boolean failClose) {
            this.name = name;
            this.failClose = failClose;
            System.out.println("open " + name);
        }
        @Override public void close() {
            System.out.println("close " + name);
            if (failClose) throw new IllegalStateException("close " + name);
        }
    }

    static Res failInit(String name) {
        throw new IllegalArgumentException("init " + name);
    }

    static void show(String label, RuntimeException e) {
        StringBuilder s = new StringBuilder(label + ": " + e.getMessage());
        for (Throwable t : e.getSuppressed()) s.append(" | ").append(t.getMessage());
        System.out.println(s);
    }

    // jls: 14.20.3-300#2
    static void initFailureClosesEarlier() {
        try {
            try (Res a = new Res("A", false); Res b = failInit("B")) {
                System.out.println("body should not run");
            }
        } catch (RuntimeException e) {
            show("caught", e);
        }
    }

    // jls: 14.20.3.1-500-A-A
    static void initAbruptClosingsNormal() {
        try {
            try (Res a = new Res("A", false); Res b = new Res("B", false); Res c = failInit("C")) {
                System.out.println("body should not run");
            }
        } catch (RuntimeException e) {
            show("caught", e);
        }
    }

    // jls: 14.20.3.1-500-A-B
    static void initAbruptClosingsThrow() {
        try {
            try (Res a = new Res("A", true); Res b = new Res("B", true); Res c = failInit("C")) {
                System.out.println("body should not run");
            }
        } catch (RuntimeException e) {
            show("caught", e);
        }
    }

    // jls: 14.20.3.1-500-B-A
    static void tryAbruptClosingsNormal() {
        try {
            try (Res a = new Res("A", false); Res b = new Res("B", false)) {
                System.out.println("body");
                if (true) throw new IllegalArgumentException("V");
            }
        } catch (RuntimeException e) {
            show("caught", e);
        }
    }

    // jls: 14.20.3.1-500-B-B
    static void tryAbruptClosingsThrow() {
        try {
            try (Res a = new Res("A", true); Res b = new Res("B", true)) {
                if (true) throw new IllegalArgumentException("V");
            }
        } catch (RuntimeException e) {
            show("caught", e);
        }
    }

    // jls: 14.20.3.1-500-C-A
    static void normalOneCloseThrows() {
        try {
            try (Res a = new Res("A", false); Res b = new Res("B", true)) {
                System.out.println("body");
            }
        } catch (RuntimeException e) {
            show("caught", e);
        }
    }

    // jls: 14.20.3.1-500-C-B
    static void normalSeveralClosesThrow() {
        try {
            try (Res a = new Res("A", true); Res b = new Res("B", true); Res c = new Res("C", true)) {
                System.out.println("body");
            }
        } catch (RuntimeException e) {
            show("caught", e);
        }
    }

    public static void main(String[] args) {
        initFailureClosesEarlier();
        initAbruptClosingsNormal();
        initAbruptClosingsThrow();
        tryAbruptClosingsNormal();
        tryAbruptClosingsThrow();
        normalOneCloseThrows();
        normalSeveralClosesThrow();
    }
}
