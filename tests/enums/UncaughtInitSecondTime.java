// Initialization fails once; the second use throws NoClassDefFoundError.
class UncaughtInitSecondTime {
    enum Broken {
        X(1);
        Broken(int n) {
            throw new IllegalStateException("boom");
        }
    }
    public static void main(String[] args) {
        try {
            System.out.println(Broken.X);
        } catch (Throwable t) {
            System.out.println("first: " + t.getClass().getName() + " msg=" + t.getMessage());
        }
        System.out.println("asking again");
        System.out.println(Broken.X);
    }
}
