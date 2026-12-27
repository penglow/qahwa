/** JLS 14.18: throw null and throwing a null variable throw NullPointerException. */
class ThrowNull {
    static class Holder { static RuntimeException r; }

    static RuntimeException empty() { return null; }
    static void throwIt(boolean direct) {
        if (direct) {
            throw null;
        }
        RuntimeException r = null;
        throw r;
    }
    static void throwField() {
        Holder.r = null;
        throw Holder.r;
    }
    public static void main(String[] args) {
        try {
            throw null;
        } catch (NullPointerException e) {
            System.out.println("literal: " + e.getClass().getName() + " " + e.getMessage());
        }
        RuntimeException v = null;
        try {
            throw v;
        } catch (NullPointerException e) {
            System.out.println("variable: " + e.getMessage());
        }
        try {
            throw empty();
        } catch (NullPointerException e) {
            System.out.println("call: " + e.getMessage());
        }
        try {
            throwIt(true);
        } catch (NullPointerException e) {
            System.out.println("direct: " + e.getMessage());
        }
        try {
            throwIt(false);
        } catch (NullPointerException e) {
            System.out.println("indirect: " + e.getMessage());
        }
        try {
            throwField();
        } catch (NullPointerException e) {
            System.out.println("field: " + e.getMessage());
        }
        try {
            RuntimeException a = null;
            throw (args.length == 0) ? a : new RuntimeException("x");
        } catch (NullPointerException e) {
            System.out.println("ternary: " + e.getMessage());
        }
        System.out.println("end");
    }
}
