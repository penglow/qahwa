/** JLS 15.26.1, 15.26.2: simple and compound assignment to fields and variables. */
class FieldAssignments {
    static class Box {
        int v = 10;
    }

    static Box boxBoom() {
        System.out.print("object ");
        throw new IllegalStateException("object");
    }

    static int rhsSide() {
        System.out.print("rhs ");
        return 3;
    }

    static int rhsBoomInt() {
        System.out.print("rhs ");
        throw new IllegalArgumentException("rhs");
    }

    // jls: 15.26.1-300-A#2
    static void fieldLhsAbrupt() {
        try {
            boxBoom().v = rhsSide();
        } catch (IllegalStateException e) {
            System.out.println("caught " + e.getMessage());
        }
    }

    // jls: 15.26.1-300-B#2
    static void fieldRhsAbrupt() {
        Box b = new Box();
        try {
            b.v = rhsBoomInt();
        } catch (IllegalArgumentException e) {
            System.out.println("caught " + e.getMessage() + " v=" + b.v);
        }
    }

    // jls: 15.26.1-300-C
    static void fieldNullObject() {
        Box b = null;
        try {
            b.v = 5;
        } catch (NullPointerException e) {
            System.out.println("null " + e.getClass().getSimpleName());
        }
    }

    // jls: 15.26.1-500-B#2
    static void variableRhsAbrupt() {
        int x = 3;
        try {
            x = rhsBoomInt();
        } catch (IllegalArgumentException e) {
            System.out.println("caught " + e.getMessage() + " x=" + x);
        }
    }

    // jls: 15.26.2-300-A#2
    static void compoundLhsAbrupt() {
        try {
            boxBoom().v += rhsSide();
        } catch (IllegalStateException e) {
            System.out.println("caught " + e.getMessage());
        }
    }

    // jls: 15.26.2-300-B#2
    static void compoundRhsAbrupt() {
        Box b = new Box();
        try {
            b.v += rhsBoomInt();
        } catch (IllegalArgumentException e) {
            System.out.println("caught " + e.getMessage() + " v=" + b.v);
        }
    }

    // jls: 15.26.2-300-C#2
    static void compoundOperationAbrupt() {
        Box b = new Box();
        int zero = 0;
        try {
            b.v /= zero;
        } catch (ArithmeticException e) {
            System.out.println("caught " + e.getClass().getSimpleName() + " v=" + b.v);
        }
    }

    public static void main(String[] args) {
        fieldLhsAbrupt();
        fieldRhsAbrupt();
        fieldNullObject();
        variableRhsAbrupt();
        compoundLhsAbrupt();
        compoundRhsAbrupt();
        compoundOperationAbrupt();
    }
}
