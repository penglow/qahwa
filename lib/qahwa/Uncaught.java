package qahwa;

// What Java prints when an exception reaches the end of the program.
class Uncaught {
    static void report(Throwable t) {
        try {
            System.err.print("Exception in thread \"main\" ");
            t.printStackTrace(System.err);
        } catch (Throwable other) {
            System.err.print("\nException: " + other.getClass().getName() + " thrown from the UncaughtExceptionHandler in thread \"main\"\n");
        }
    }
}
