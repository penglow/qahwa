/** JLS 14.20.2: try-finally without a matching catch and other abrupt completion. */
class TryFinallyOther {
    static int returnFromTryFinally() {
        try {
            return 1;
        } finally {
            System.out.println("finally ran");
        }
    }

    static int returnOverriddenByFinallyThrow() {
        try {
            return 1;
        } finally {
            throw new IllegalStateException("S overrides return");
        }
    }

    // jls: 14.20.2-100-B-B-A
    static void noCatchFinallyNormal() {
        try {
            try {
                throw new IllegalArgumentException("V");
            } catch (IllegalStateException e) {
                System.out.println("should not catch");
            } finally {
                System.out.println("finally");
            }
        } catch (IllegalArgumentException e) {
            System.out.println("outside " + e.getMessage());
        }
    }

    // jls: 14.20.2-100-B-B-B
    static void noCatchFinallyAbrupt() {
        try {
            try {
                throw new IllegalArgumentException("V");
            } catch (IllegalStateException e) {
                System.out.println("should not catch");
            } finally {
                System.out.println("finally throws S");
                throw new IllegalStateException("S");
            }
        } catch (RuntimeException e) {
            System.out.println("outside " + e.getMessage());
        }
    }

    // jls: 14.20.2-100-C
    static void otherAbruptRunsFinally() {
        System.out.println("other " + returnFromTryFinally());
    }

    // jls: 14.20.2-100-C-A
    static void otherAbruptFinallyNormal() {
        System.out.println("return preserved " + returnFromTryFinally());
    }

    // jls: 14.20.2-100-C-B
    static void otherAbruptFinallyAbrupt() {
        try {
            returnOverriddenByFinallyThrow();
        } catch (IllegalStateException e) {
            System.out.println("caught " + e.getMessage());
        }
    }

    public static void main(String[] args) {
        noCatchFinallyNormal();
        noCatchFinallyAbrupt();
        otherAbruptRunsFinally();
        otherAbruptFinallyNormal();
        otherAbruptFinallyAbrupt();
    }
}
