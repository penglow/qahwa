/** Stack trace of an exception thrown inside two nested lambdas. */
class TraceLambda {
    interface Step { void run(); }
    static void invoke(Step step) {
        step.run();
    }
    public static void main(String[] args) {
        Step inner = () -> {
            System.out.println("inside inner");
            throw new IllegalStateException("deep failure");
        };
        Step outer = () -> {
            System.out.println("inside outer");
            inner.run();
        };
        invoke(outer);
    }
}
