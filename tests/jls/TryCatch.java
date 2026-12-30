/** JLS 14.20, 14.20.1: try-catch statements and their abrupt completion. */
class TryCatch {
    static IllegalArgumentException make(String message) { return new IllegalArgumentException(message); }

    // jls: 14.20-100#2
    static void firstMatchingCatch() {
        try {
            throw new IllegalArgumentException("first");
        } catch (IllegalArgumentException e) {
            System.out.println("first caught " + e.getMessage());
        } catch (RuntimeException e) {
            System.out.println("second should not catch");
        }
        try {
            throw new IllegalStateException("second");
        } catch (IllegalArgumentException e) {
            System.out.println("first should not catch");
        } catch (RuntimeException e) {
            System.out.println("second caught " + e.getMessage());
        }
    }

    // jls: 14.20.1-100-B-A-B
    static void catchBlockAbrupt() {
        try {
            try {
                throw make("V");
            } catch (IllegalArgumentException e) {
                throw new IllegalStateException("from catch " + e.getMessage());
            }
        } catch (RuntimeException e) {
            System.out.println("outside " + e.getClass().getSimpleName() + " " + e.getMessage());
        }
    }

    // jls: 14.20.1-100-B-B
    static void uncaughtByAnyClause() {
        IllegalArgumentException value = make("original");
        try {
            try {
                throw value;
            } catch (IllegalStateException e) {
                System.out.println("wrong catch " + e.getMessage());
            }
        } catch (IllegalArgumentException e) {
            System.out.println("same=" + (e == value) + " " + e.getMessage());
        }
    }

    static int returnFromTry() {
        try {
            return 5;
        } catch (RuntimeException e) {
            return 6;
        }
    }

    // jls: 14.20.1-100-C
    static void tryBlockOtherAbrupt() {
        System.out.println("returned " + returnFromTry());
    }

    public static void main(String[] args) {
        firstMatchingCatch();
        catchBlockAbrupt();
        uncaughtByAnyClause();
        tryBlockOtherAbrupt();
    }
}
