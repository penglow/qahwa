/** JLS 15.26.1-400: simple assignment to an array component. */
class ArrayAssignSimple {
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

    // jls: 15.26.1-400-A#2
    static void arrayReferenceAbrupt() {
        try {
            arrayBoom()[indexSide()] = rhsSide();
        } catch (IllegalStateException e) {
            System.out.println("caught " + e.getMessage());
        }
    }

    // jls: 15.26.1-400-B#2
    static void indexExpressionAbrupt() {
        int[] a = {1, 2};
        try {
            a[indexBoom()] = rhsSide();
        } catch (IllegalStateException e) {
            System.out.println("caught " + e.getMessage() + " values=" + a[0] + "," + a[1]);
        }
    }

    // jls: 15.26.1-400-C#2
    static void rightHandAbrupt() {
        int[] a = {1, 2};
        try {
            a[0] = rhsBoom();
        } catch (IllegalArgumentException e) {
            System.out.println("caught " + e.getMessage() + " a[0]=" + a[0]);
        }
    }

    // jls: 15.26.1-400-D
    static void nullArrayReference() {
        int[] a = null;
        try {
            a[0] = 5;
        } catch (NullPointerException e) {
            System.out.println("null " + e.getClass().getSimpleName());
        }
    }

    // jls: 15.26.1-400-E#2
    static void indexOutsideRange() {
        int[] a = {1, 2};
        try {
            a[-1] = 9;
        } catch (ArrayIndexOutOfBoundsException e) {
            System.out.println("below " + e.getClass().getSimpleName());
        }
        try {
            a[2] = 9;
        } catch (ArrayIndexOutOfBoundsException e) {
            System.out.println("above " + e.getClass().getSimpleName());
        }
        System.out.println("values=" + a[0] + "," + a[1]);
    }

    public static void main(String[] args) {
        arrayReferenceAbrupt();
        indexExpressionAbrupt();
        rightHandAbrupt();
        nullArrayReference();
        indexOutsideRange();
    }
}
