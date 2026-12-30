/** JLS 14.18, 15.6.210, 15.6.220: throw statements and abrupt exit from methods and constructors. */
class ThrowRuntime {
    static class ThrowingCtor {
        ThrowingCtor() { throw new IllegalStateException("ctor"); }
    }

    static RuntimeException failingExpression() { throw new IllegalStateException("from expr"); }

    static void methodThrower() { throw new IllegalStateException("method"); }

    static void methodDivider() { int zero = 0; int x = 1 / zero; System.out.println(x); }

    // jls: 14.18-100#1
    static void throwStatementThrows() {
        try {
            throw new IllegalStateException("direct");
        } catch (IllegalStateException e) {
            System.out.println("caught " + e.getMessage());
        }
    }

    // jls: 14.18-400-A
    static void throwExpressionAbrupt() {
        try {
            throw failingExpression();
        } catch (RuntimeException e) {
            System.out.println(e.getClass().getSimpleName() + " " + e.getMessage());
        }
    }

    // jls: 14.18-400-B
    static void throwNonNullValue() {
        RuntimeException value = new RuntimeException("value");
        try {
            throw value;
        } catch (RuntimeException e) {
            System.out.println("same=" + (e == value));
        }
    }

    // jls: 14.18-400-C#1
    static void throwNullCreatesNpe() {
        try {
            throw null;
        } catch (NullPointerException e) {
            System.out.println("caught " + e.getClass().getSimpleName());
        }
    }

    // jls: 14.18-400-C#2
    static void throwNullCompletesAbruptly() {
        boolean after = false;
        boolean caught = false;
        boolean flag = true;
        try {
            if (flag) throw null;
            after = true;
        } catch (NullPointerException e) {
            caught = true;
        }
        System.out.println("caught=" + caught + " after=" + after);
    }

    // jls: 14.18-510
    static void throwLeavesMethodAndLambda() {
        try { methodThrower(); } catch (RuntimeException e) { System.out.println("method: " + e.getMessage()); }
        Runnable r = () -> { throw new IllegalArgumentException("lambda"); };
        try { r.run(); } catch (RuntimeException e) { System.out.println("lambda: " + e.getMessage()); }
    }

    // jls: 14.18-520
    static void throwLeavesConstructor() {
        ThrowingCtor c = null;
        try { c = new ThrowingCtor(); } catch (RuntimeException e) {
            System.out.println("ctor: " + e.getMessage() + " null=" + (c == null));
        }
    }

    // jls: 15.6-210
    static void invocationCompletesAbruptly() {
        try { methodThrower(); } catch (RuntimeException e) { System.out.println("throw: " + e.getMessage()); }
        try { methodDivider(); } catch (ArithmeticException e) { System.out.println("div: " + e.getClass().getSimpleName()); }
    }

    // jls: 15.6-220
    static void creationCompletesAbruptly() {
        try { new ThrowingCtor(); } catch (RuntimeException e) { System.out.println("ctor: " + e.getMessage()); }
    }

    public static void main(String[] args) {
        throwStatementThrows();
        throwExpressionAbrupt();
        throwNonNullValue();
        throwNullCreatesNpe();
        throwNullCompletesAbruptly();
        throwLeavesMethodAndLambda();
        throwLeavesConstructor();
        invocationCompletesAbruptly();
        creationCompletesAbruptly();
    }
}
