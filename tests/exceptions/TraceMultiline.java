/** JLS 11.3: an uncaught exception whose message has line ends. */
class TraceMultiline {
    public static void main(String[] args) {
        IllegalStateException e = new IllegalStateException("first line\nsecond line\nthird line");
        e.addSuppressed(new IllegalArgumentException("supp line1\r\nsupp line2"));
        System.out.println("before");
        throw e;
    }
}
