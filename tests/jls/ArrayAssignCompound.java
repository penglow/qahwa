/** JLS 15.26.2-400: compound assignment to an array component. */
class ArrayAssignCompound {
    static int[] arrayBoom() {
        System.out.print("array ");
        throw new IllegalStateException("array");
    }

    static int indexBoom() {
        System.out.print("index ");
        throw new IllegalStateException("index");
    }

    static int indexSide() {
        System.out.print("index ");
        return 0;
    }

    static int rhsSide() {
        System.out.print("rhs ");
        return 9;
    }

    static int rhsBoom() {
        System.out.print("rhs ");
        throw new IllegalArgumentException("rhs");
    }

    // jls: 15.26.2-400-A#2
    static void arrayReferenceAbrupt() {
        try {
            arrayBoom()[indexSide()] += rhsSide();
        } catch (IllegalStateException e) {
            System.out.println("caught " + e.getMessage());
        }
    }

    // jls: 15.26.2-400-B#2
    static void indexExpressionAbrupt() {
        int[] a = {10, 20};
        try {
            a[indexBoom()] += rhsSide();
        } catch (IllegalStateException e) {
            System.out.println("caught " + e.getMessage() + " values=" + a[0] + "," + a[1]);
        }
    }

    // jls: 15.26.2-400-C
    static void nullArrayReference() {
        int[] a = null;
        try {
            a[0] += 1;
        } catch (NullPointerException e) {
            System.out.println("null " + e.getClass().getSimpleName());
        }
    }

    // jls: 15.26.2-400-D#2
    static void indexOutsideRange() {
        int[] a = {10, 20};
        try {
            a[2] += 5;
        } catch (ArrayIndexOutOfBoundsException e) {
            System.out.println("above " + e.getClass().getSimpleName());
        }
        try {
            a[-1] += 5;
        } catch (ArrayIndexOutOfBoundsException e) {
            System.out.println("below " + e.getClass().getSimpleName());
        }
        System.out.println("values=" + a[0] + "," + a[1]);
    }

    // jls: 15.26.2-400-E#3
    static void rightHandAbrupt() {
        int[] a = {10};
        try {
            a[0] += rhsBoom();
        } catch (IllegalArgumentException e) {
            System.out.println("caught " + e.getMessage() + " a[0]=" + a[0]);
        }
    }

    // jls: 15.26.2-400-F-A.2
    static void integerDivisionByZero() {
        int[] a = {10};
        int zero = 0;
        try {
            a[0] /= zero;
        } catch (ArithmeticException e) {
            System.out.println("caught " + e.getClass().getSimpleName() + " a[0]=" + a[0]);
        }
    }

    public static void main(String[] args) {
        arrayReferenceAbrupt();
        indexExpressionAbrupt();
        nullArrayReference();
        indexOutsideRange();
        rightHandAbrupt();
        integerDivisionByZero();
    }
}
