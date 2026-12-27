/** JLS 11.3: an uncaught exception whose class overrides printStackTrace(). */
class TraceOwnPrint {
    static class Loud extends RuntimeException {
        Loud(String m) { super(m); }
        public void printStackTrace() {
            System.out.println("Loud printed to stdout: " + getMessage());
        }
    }
    public static void main(String[] args) {
        Loud e = new Loud("boom");
        e.printStackTrace();
        System.out.println("before throw");
        throw e;
    }
}
