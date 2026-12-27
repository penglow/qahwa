package qahwa;

// What Java prints when an exception reaches the end of the program.
class Uncaught {
    static void report(Throwable t) {
        System.err.print("Exception in thread \"main\" ");
        t.printStackTrace(System.err);
    }
}
