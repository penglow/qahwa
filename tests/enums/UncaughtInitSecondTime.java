// Initialization fails once; the second use throws NoClassDefFoundError.
class UncaughtInitSecondTime {
    enum Safe {
        ONE,
        TWO;

        String text() {
            return "safe:" + name() + ":" + ordinal();
        }
    }

    enum Broken {
        X(1);

        Broken(int n) {
            if (n > 0) {
                throw new IllegalStateException("boom");
            }
        }
    }

    static void showSafe() {
        for (Safe s : Safe.values()) {
            System.out.println(s.text());
        }
        System.out.println("safe valueOf " + Safe.valueOf("TWO"));
        System.out.println("safe count " + Safe.values().length);
    }

    public static void main(String[] args) {
        showSafe();
        try {
            System.out.println(Broken.X);
        } catch (Throwable t) {
            System.out.println("first: " + t.getClass().getName() + " msg=" + t.getMessage());
        }
        System.out.println("asking again");
        System.out.println(Broken.X);
    }
}
