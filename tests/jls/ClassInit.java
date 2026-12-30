/** JLS 12.4.2, 14.18-530: class initialization failures and their wrapping. */
class ClassInit {
    static class BadError extends Error {
        BadError(String message) { super(message); }
    }

    static class Fails {
        static { if (true) throw new IllegalStateException("root"); }
    }

    static class ErrorFails {
        static { if (true) throw new BadError("err"); }
    }

    static class FailsTwice {
        static { if (true) throw new RuntimeException("once"); }
    }

    static class SuperFails {
        static { if (true) throw new BadError("super"); }
    }

    static class SubFails extends SuperFails {
        static { System.out.println("SubFails init should not run"); }
    }

    static class RuntimeInit {
        static { if (true) throw new IllegalStateException("runtime"); }
    }

    static class ErrorInit {
        static { if (true) throw new BadError("error"); }
    }

    // jls: 12.4.2-300-K#2
    static void nonErrorWrappedInInitializerError() {
        try {
            new Fails();
        } catch (ExceptionInInitializerError e) {
            Throwable cause = e.getCause();
            System.out.println("wrapped " + cause.getClass().getSimpleName() + " " + cause.getMessage());
        }
        try {
            new ErrorFails();
        } catch (BadError e) {
            System.out.println("error direct " + e.getMessage());
        }
    }

    // jls: 12.4.2-300-E#2
    static void erroneousClassRejected() {
        try { new FailsTwice(); } catch (ExceptionInInitializerError e) { System.out.println("first " + e.getClass().getSimpleName()); }
        try { new FailsTwice(); } catch (NoClassDefFoundError e) { System.out.println("second " + e.getClass().getSimpleName()); }
    }

    // jls: 12.4.2-300-G.2
    static void superclassFailurePropagates() {
        try {
            new SubFails();
        } catch (BadError e) {
            System.out.println("propagated " + e.getClass().getSimpleName() + " " + e.getMessage());
        }
        try {
            new SubFails();
        } catch (NoClassDefFoundError e) {
            System.out.println("after failure " + e.getClass().getSimpleName());
        }
    }

    // jls: 14.18-530#2
    static void throwInStaticInitializer() {
        try { new RuntimeInit(); } catch (ExceptionInInitializerError e) {
            System.out.println("runtime " + e.getCause().getMessage());
        }
        try { new ErrorInit(); } catch (BadError e) {
            System.out.println("error " + e.getMessage());
        }
    }

    public static void main(String[] args) {
        nonErrorWrappedInInitializerError();
        erroneousClassRejected();
        superclassFailurePropagates();
        throwInStaticInitializer();
    }
}
