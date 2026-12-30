/** JLS 12.6-310: an uncaught exception thrown during finalization is ignored. */
class FinalizeIgnored {
    static volatile boolean done;

    static class Obj {
        protected void finalize() throws Throwable {
            System.out.println("finalize called");
            done = true;
            throw new RuntimeException("ignored during finalization");
        }
    }

    // jls: 12.6-310
    public static void main(String[] args) throws Exception {
        Obj o = new Obj();
        o = null;
        for (int i = 0; i < 200 && !done; i++) {
            System.gc();
            System.runFinalization();
            Thread.sleep(5);
        }
        System.out.println("done=" + done);
    }
}
