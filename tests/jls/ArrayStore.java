/** JLS 10.5, 15.5.210, 15.6.200, 15.26.1: array store checks. */
class ArrayStore {
    // jls: 15.26.1-400-F.1-B.3
    static void incompatibleRuntimeClass() {
        Object[] a = new String[1];
        try {
            a[0] = new Object();
            System.out.println("stored");
        } catch (ArrayStoreException e) {
            System.out.println("object " + e.getClass().getSimpleName() + " first=" + a[0]);
        }
    }

    // jls: 10.5-110
    static void componentTypeMismatch() {
        Object[] a = new String[1];
        try {
            a[0] = Integer.valueOf(1);
            System.out.println("stored " + a[0]);
        } catch (ArrayStoreException e) {
            System.out.println("integer " + e.getClass().getSimpleName() + " first=" + a[0]);
        }
    }

    // jls: 15.5-210-C
    static void assignmentActualTypeMismatch() {
        Object[] a = new String[1];
        try {
            a[0] = new StringBuilder("x");
            System.out.println("stored " + a[0]);
        } catch (ArrayStoreException e) {
            System.out.println("builder " + e.getClass().getSimpleName() + " first=" + a[0]);
        }
    }

    // jls: 15.6-200-J
    static void referenceArrayStoreThrows() {
        Object[] a = new Integer[1];
        try {
            a[0] = "text";
            System.out.println("stored " + a[0]);
        } catch (ArrayStoreException e) {
            System.out.println("string " + e.getClass().getSimpleName() + " first=" + a[0]);
        }
    }

    public static void main(String[] args) {
        incompatibleRuntimeClass();
        componentTypeMismatch();
        assignmentActualTypeMismatch();
        referenceArrayStoreThrows();
    }
}
