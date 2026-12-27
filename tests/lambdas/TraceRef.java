import java.util.function.*;

/** Stack traces of bound, unbound, constructor, varargs and array constructor references. */
class TraceRef {
    static int fail(String label) {
        throw new IllegalStateException(label);
    }
    static void varargs(String... xs) {
        fail("varargs " + xs.length);
    }
    static void print(String label, RuntimeException e) {
        System.out.println("[" + label + "]");
        for (StackTraceElement f : e.getStackTrace()) {
            System.out.println(f.getClassName() + "." + f.getMethodName() + ":" + f.getLineNumber());
        }
    }
    static class Target {
        Target() { }
        Target(String s) { fail("ctor " + s); }
        String method(String s) { return "" + fail("method " + s); }
    }
    static class BadCtor {
        BadCtor() { fail("bad ctor"); }
    }
    interface Many { void go(String... xs); }
    static int boom(int x) {
        throw new IllegalStateException("uncaught from ref " + x);
    }

    public static void main(String[] args) {
        Target target = new Target();
        Function<String, String> bound = target::method;
        BiFunction<Target, String, String> unbound = Target::method;
        Function<String, Target> ctor = Target::new;
        Supplier<BadCtor> badCtor = BadCtor::new;
        Many many = TraceRef::varargs;
        IntFunction<int[]> arrayCtor = int[]::new;
        try {
            bound.apply("b");
        } catch (RuntimeException e) {
            print("bound", e);
        }
        try {
            unbound.apply(target, "u");
        } catch (RuntimeException e) {
            print("unbound", e);
        }
        try {
            ctor.apply("c");
        } catch (RuntimeException e) {
            print("ctor", e);
        }
        try {
            badCtor.get();
        } catch (RuntimeException e) {
            print("bad ctor", e);
        }
        try {
            many.go("v1", "v2");
        } catch (RuntimeException e) {
            print("varargs", e);
        }
        try {
            arrayCtor.apply(-1);
        } catch (RuntimeException e) {
            print("array ctor", e);
        }
        System.out.println("before uncaught");
        IntUnaryOperator finalRef = TraceRef::boom;
        finalRef.applyAsInt(7);
    }
}
