/** JLS 11.3: printStackTrace to System.out and to stderr in the middle of a program. */
class PrintTrace {
    static void fail() {
        throw new IllegalStateException("from fail");
    }
    static void caughtInCall() {
        try {
            fail();
        } catch (RuntimeException e) {
            e.printStackTrace();
            System.out.println("after stderr trace in call");
        }
    }
    static void caughtToOut() {
        try {
            fail();
        } catch (RuntimeException e) {
            e.printStackTrace(System.out);
            System.out.println("after stdout trace in call");
        }
    }
    public static void main(String[] args) {
        Exception e = new Exception("made in main");
        System.out.println("first");
        e.printStackTrace(System.out);
        System.out.println("second");
        e.printStackTrace();
        System.out.println("third");
        caughtToOut();
        caughtInCall();
        Exception empty = new Exception("no frames");
        empty.setStackTrace(new StackTraceElement[0]);
        empty.printStackTrace(System.out);
        System.out.println("done");
    }
}
