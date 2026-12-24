import java.util.Arrays;

class Initialization {
    static int log(String message, int value) {
        System.out.println(message);
        return value;
    }

    static class Loop { static int value = log("loop initialized", 7); }
    static class Simple { static int value = log("simple initialized", 10); }
    static class Compound { static int value = log("compound initialized", 10); }

    static int sum(int n) {
        int total = 0;
        for (int i = 0; i < n; i++) {
            total += Loop.value;
        }
        return total;
    }

    static class Parent {
        static final int CONSTANT = 11;
        static final int VALUE = log("parent initialized", 12);
    }

    static class Child extends Parent {
        static int own = log("child initialized", 13);
    }

    static class Recursive {
        static int value = Peer.value;
        static int later = 7;
        static Object reference = new Object();
    }

    static class Peer {
        static int value = log("recursive read " + Recursive.later + " "
                + (Recursive.reference == null), 42);
    }

    static class Broken {
        static int value = fail();

        static int fail() {
            System.out.println("broken initializer ran");
            throw new IllegalStateException("boom");
        }
    }

    interface Plain { int MARK = log("plain initialized", 1); }

    interface DefaultRoot extends Plain {
        int MARK = log("default root initialized", 2);
        default void root() {}
    }

    interface Inherited extends DefaultRoot {
        int MARK = log("inheriting interface initialized", 3);
    }

    interface OwnDefault extends Inherited {
        int MARK = log("own default initialized", 4);
        default void own() {}
    }

    interface Direct extends OwnDefault {
        int MARK = log("direct interface initialized", 5);
    }

    static class Implementation implements OwnDefault {
        static int value = log("implementation initialized", 6);
    }

    public static void main(String[] args) {
        System.out.println("zero-trip sum " + sum(0));
        System.out.println("two-trip sum " + sum(2));

        Simple.value = log("simple RHS", 3);
        Compound.value += log("compound RHS", 3);
        System.out.println("assigned values " + Simple.value + " " + Compound.value);

        System.out.println("constants " + Parent.CONSTANT + " " + Child.CONSTANT);
        System.out.println("inherited field " + Child.VALUE);
        System.out.println("child field " + Child.own);

        System.out.println("after recursion " + Recursive.value + " " + Recursive.later
                + " " + (Recursive.reference == null));

        for (int attempt = 1; attempt <= 2; attempt++) {
            try {
                System.out.println("broken value " + Broken.value);
            } catch (ExceptionInInitializerError | NoClassDefFoundError error) {
                System.out.println("attempt " + attempt + " " + error.getClass().getSimpleName()
                        + " cause " + error.getCause().getClass().getSimpleName());
            }
        }

        System.out.println("direct field " + Direct.MARK);
        System.out.println("implementation field " + Implementation.value);
        System.out.println("skipped interface fields " + Inherited.MARK + " " + Plain.MARK);

        checkTrace();
    }

    static RuntimeException makeThrowable() {
        return new RuntimeException("trace");
    }

    static void throwThrowable(RuntimeException error) {
        throw error;
    }

    static void throwAndRethrow(RuntimeException error, StackTraceElement[] created) {
        try {
            throwThrowable(error);
        } catch (RuntimeException caught) {
            if (caught != error || !Arrays.equals(created, caught.getStackTrace())) {
                throw new AssertionError("first throw changed identity or trace");
            }
            throw caught;
        }
    }

    static void checkTrace() {
        RuntimeException error = makeThrowable();
        StackTraceElement[] created = error.getStackTrace();
        try {
            throwAndRethrow(error, created);
            throw new AssertionError("rethrow returned");
        } catch (RuntimeException caught) {
            if (caught != error || !Arrays.equals(created, caught.getStackTrace())) {
                throw new AssertionError("rethrow changed identity or trace");
            }
            System.out.println("trace preserved at first throw and rethrow");
            for (StackTraceElement frame : created) {
                if (frame.getClassName().equals("Initialization")) {
                    System.out.println(frame);
                }
            }
        }
    }
}
