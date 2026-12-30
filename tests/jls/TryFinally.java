/** JLS 14.20.2: try-catch-finally execution and abrupt completion of finally. */
class TryFinally {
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

    // jls: 14.20.2-100-A-B
    static void normalTryFinallyAbrupt() {
        try {
            try {
                System.out.println("try normal");
            } finally {
                throw new IllegalStateException("finally");
            }
        } catch (IllegalStateException e) {
            System.out.println("caught " + e.getMessage());
        }
        try {
            System.out.println("valid");
        } finally {
            System.out.println("finally normal");
        }
    }

    // jls: 14.20.2-100-B-A-A-B
    static void catchNormalFinallyAbrupt() {
        try {
            try {
                throw new IllegalArgumentException("V");
            } catch (IllegalArgumentException e) {
                System.out.println("catch normal " + e.getMessage());
            } finally {
                throw new IllegalStateException("S");
            }
        } catch (RuntimeException e) {
            System.out.println("outside " + e.getClass().getSimpleName() + " " + e.getMessage());
        }
    }

    // jls: 14.20.2-100-B-A-B#1
    static void catchAbruptRunsFinally() {
        try {
            try {
                throw new IllegalArgumentException("V");
            } catch (IllegalArgumentException e) {
                System.out.println("catch throws R");
                throw new IllegalStateException("R");
            } finally {
                System.out.println("finally after catch");
            }
        } catch (RuntimeException e) {
            System.out.println("outside " + e.getMessage());
        }
    }

    // jls: 14.20.2-100-B-A-B-A
    static void catchAbruptFinallyNormal() {
        try {
            try {
                throw new IllegalArgumentException("V");
            } catch (IllegalArgumentException e) {
                System.out.println("catch throws R");
                throw new IllegalStateException("R");
            } finally {
                System.out.println("finally normal");
            }
        } catch (RuntimeException e) {
            System.out.println("outside " + e.getClass().getSimpleName() + " " + e.getMessage());
        }
    }

    // jls: 14.20.2-100-B-A-B-B
    static void catchAbruptFinallyAbrupt() {
        try {
            try {
                throw new IllegalArgumentException("V");
            } catch (IllegalArgumentException e) {
                System.out.println("catch throws R");
                throw new IllegalStateException("R");
            } finally {
                System.out.println("finally throws S");
                throw new IllegalArgumentException("S");
            }
        } catch (RuntimeException e) {
            System.out.println("outside " + e.getClass().getSimpleName() + " " + e.getMessage());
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
        normalTryFinallyAbrupt();
        catchNormalFinallyAbrupt();
        catchAbruptRunsFinally();
        catchAbruptFinallyNormal();
        catchAbruptFinallyAbrupt();
        noCatchFinallyNormal();
        noCatchFinallyAbrupt();
        otherAbruptRunsFinally();
        otherAbruptFinallyNormal();
        otherAbruptFinallyAbrupt();
    }
}
