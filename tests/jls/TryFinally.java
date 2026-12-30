/** JLS 14.20.2: try-catch-finally and abrupt completion of finally after a catch. */
class TryFinally {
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

    public static void main(String[] args) {
        normalTryFinallyAbrupt();
        catchNormalFinallyAbrupt();
        catchAbruptRunsFinally();
        catchAbruptFinallyNormal();
        catchAbruptFinallyAbrupt();
    }
}
