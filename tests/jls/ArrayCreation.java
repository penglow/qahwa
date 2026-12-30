/** JLS 10.6, 15.6.200, 15.10.2: array creation and array initializers. */
class ArrayCreation {
    static int dimSide(String label, int value) {
        System.out.print(label + " ");
        return value;
    }

    static int dimBoom() {
        System.out.print("b ");
        throw new IllegalStateException("dimension");
    }

    static int initSide(String label, int value) {
        System.out.print(label + " ");
        return value;
    }

    static int initBoom() {
        System.out.print("boom ");
        throw new IllegalStateException("initializer");
    }

    // jls: 15.6-200-B
    static void negativeSizeThrows() {
        try {
            int[] a = new int[-1];
            System.out.println(a.length);
        } catch (NegativeArraySizeException e) {
            System.out.println("int " + e.getClass().getSimpleName());
        }
        try {
            int[][] a = new int[2][-3];
            System.out.println(a.length);
        } catch (NegativeArraySizeException e) {
            System.out.println("dimension " + e.getClass().getSimpleName());
        }
    }

    // jls: 15.10.2-100-B-A#2
    static void dimensionEvaluationAbrupt() {
        try {
            int[][][] a = new int[dimSide("a", 1)][dimBoom()][dimSide("c", 1)];
            System.out.println(a.length);
        } catch (IllegalStateException e) {
            System.out.println("caught " + e.getMessage());
        }
    }

    // jls: 15.10.2-100-B-B#2
    static void anyNegativeDimensionThrows() {
        try {
            long[] a = new long[-2];
            System.out.println(a.length);
        } catch (NegativeArraySizeException e) {
            System.out.println("first " + e.getClass().getSimpleName());
        }
        try {
            long[][] a = new long[3][-1];
            System.out.println(a.length);
        } catch (NegativeArraySizeException e) {
            System.out.println("second " + e.getClass().getSimpleName());
        }
    }

    // jls: 15.10.2-100-B-C#2
    static void arrayAllocationOutOfMemory() {
        try {
            long[] a = new long[Integer.MAX_VALUE];
            System.out.println(a.length);
        } catch (OutOfMemoryError e) {
            System.out.println("allocation " + e.getClass().getSimpleName());
        }
    }

    // jls: 15.10.2-200#1
    static void arrayCreationInsufficientMemory() {
        try {
            long[] a = new long[Integer.MAX_VALUE];
            System.out.println(a.length);
        } catch (OutOfMemoryError e) {
            System.out.println("creation " + e.getClass().getSimpleName());
        }
    }

    // jls: 15.10.2-200#3
    static void initializerEvaluationOutOfMemory() {
        try {
            long[][] a = { new long[Integer.MAX_VALUE] };
            System.out.println(a.length);
        } catch (OutOfMemoryError e) {
            System.out.println("initializer " + e.getClass().getSimpleName());
        }
    }

    // jls: 10.6-310#3
    static void initializerExpressionAbrupt() {
        try {
            int[] a = { initSide("one", 1), initBoom(), initSide("three", 3) };
            System.out.println("length " + a.length);
        } catch (IllegalStateException e) {
            System.out.println("caught " + e.getMessage());
        }
    }

    public static void main(String[] args) {
        negativeSizeThrows();
        dimensionEvaluationAbrupt();
        anyNegativeDimensionThrows();
        arrayAllocationOutOfMemory();
        arrayCreationInsufficientMemory();
        initializerEvaluationOutOfMemory();
        initializerExpressionAbrupt();
    }
}
