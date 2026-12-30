/** JLS 10.4, 15.6.200, 15.10.4: reading array elements and checks on access. */
class ArrayRead {
    static int[] arrayBoom() {
        System.out.print("array ");
        throw new IllegalStateException("array");
    }

    static int indexBoom() {
        System.out.print("index ");
        throw new IllegalStateException("index");
    }

    // jls: 15.6-200-C
    static void nullArrayThrows() {
        int[] a = null;
        try {
            int x = a[0];
            System.out.println(x);
        } catch (NullPointerException e) {
            System.out.println("null array " + e.getClass().getSimpleName());
        }
    }

    // jls: 15.6-200-D
    static void badIndexThrows() {
        int[] a = {1, 2};
        try {
            System.out.println(a[-1]);
        } catch (ArrayIndexOutOfBoundsException e) {
            System.out.println("negative " + e.getClass().getSimpleName());
        }
        try {
            System.out.println(a[2]);
        } catch (ArrayIndexOutOfBoundsException e) {
            System.out.println("too large " + e.getClass().getSimpleName());
        }
    }

    // jls: 10.4-140
    static void allArrayAccessesChecked() {
        int[] a = {1, 2};
        try {
            a[2] = 5;
            System.out.println("stored");
        } catch (ArrayIndexOutOfBoundsException e) {
            System.out.println("write " + e.getClass().getSimpleName());
        }
        try {
            System.out.println(a[-1]);
        } catch (ArrayIndexOutOfBoundsException e) {
            System.out.println("read " + e.getClass().getSimpleName());
        }
    }

    // jls: 15.10.4-100-A#2
    static void arrayReferenceAbrupt() {
        try {
            int x = arrayBoom()[indexBoom()];
            System.out.println(x);
        } catch (IllegalStateException e) {
            System.out.println("caught " + e.getMessage());
        }
    }

    // jls: 15.10.4-100-B#2
    static void indexExpressionAbrupt() {
        int[] a = {1, 2};
        try {
            int x = a[indexBoom()];
            System.out.println(x);
        } catch (IllegalStateException e) {
            System.out.println("caught " + e.getMessage());
        }
    }

    // jls: 15.10.4-100-C
    static void nullReferenceRead() {
        int[] a = null;
        try {
            System.out.println(a[0]);
        } catch (NullPointerException e) {
            System.out.println("read null " + e.getClass().getSimpleName());
        }
    }

    // jls: 15.10.4-100-D#2
    static void indexOutsideRange() {
        int[] a = {1, 2};
        try {
            System.out.println(a[-1]);
        } catch (ArrayIndexOutOfBoundsException e) {
            System.out.println("below " + e.getClass().getSimpleName());
        }
        try {
            System.out.println(a[2]);
        } catch (ArrayIndexOutOfBoundsException e) {
            System.out.println("above " + e.getClass().getSimpleName());
        }
    }

    public static void main(String[] args) {
        nullArrayThrows();
        badIndexThrows();
        allArrayAccessesChecked();
        arrayReferenceAbrupt();
        indexExpressionAbrupt();
        nullReferenceRead();
        indexOutsideRange();
    }
}
