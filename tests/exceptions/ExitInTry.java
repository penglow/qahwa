/** JLS 14.20.2, System.exit: exit inside try skips catch and finally. */
class ExitInTry {
    static void leave() {
        try {
            System.out.println("in try");
            System.exit(3);
            System.out.println("after exit in try");
        } catch (Throwable t) {
            System.out.println("caught " + t);
        } finally {
            System.out.println("finally must not print");
        }
        System.out.println("after try");
    }
    public static void main(String[] args) {
        System.out.println("before");
        leave();
        System.out.println("main end");
    }
}
