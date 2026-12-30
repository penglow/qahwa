/** JLS 15.11.1, 15.6.200: field access evaluation and null receivers. */
class FieldsAccess {
    static class Holder {
        static int sx = 5;
        int x = 7;
    }

    static Holder getHolder() { throw new IllegalStateException("primary"); }

    // jls: 15.11.1-200-A-A#2
    static void staticFieldPrimaryAbrupt() {
        try {
            int v = getHolder().sx;
            System.out.println(v);
        } catch (IllegalStateException e) {
            System.out.println("static field " + e.getMessage());
        }
    }

    // jls: 15.11.1-200-B-A#2
    static void instanceFieldPrimaryAbrupt() {
        try {
            int v = getHolder().x;
            System.out.println(v);
        } catch (IllegalStateException e) {
            System.out.println("instance field " + e.getMessage());
        }
    }

    // jls: 15.11.1-200-B-B
    static void instanceFieldNullPrimary() {
        Holder h = null;
        try {
            int v = h.x;
            System.out.println(v);
        } catch (NullPointerException e) {
            System.out.println("null primary " + e.getClass().getSimpleName());
        }
    }

    // jls: 15.6-200-E
    static void fieldAccessNullReference() {
        Holder h = null;
        try {
            int v = h.x;
            System.out.println(v);
        } catch (NullPointerException e) {
            System.out.println("field null " + e.getClass().getSimpleName());
        }
    }

    public static void main(String[] args) {
        staticFieldPrimaryAbrupt();
        instanceFieldPrimaryAbrupt();
        instanceFieldNullPrimary();
        fieldAccessNullReference();
    }
}
