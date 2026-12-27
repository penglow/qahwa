/** JLS 14.20.1: the parameter of a multi-catch is implicitly final and cannot be assigned. */
class BadAssignMultiCatch {
    public static void main(String[] args) {
        try {
            throw new java.io.IOException("x");
        } catch (java.io.IOException | RuntimeException e) {
            e = new RuntimeException("other");
        }
    }
}
