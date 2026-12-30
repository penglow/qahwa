// A static field initializer throws during enum initialization.
class UncaughtInitStatic {
    enum Safe {
        ALPHA,
        BETA;

        static int count() {
            return values().length;
        }

        String lower() {
            return name().toLowerCase();
        }
    }

    enum Broken {
        X;

        static int value = compute();
        static int other = 5;

        static int compute() {
            throw new IllegalArgumentException("bad static");
        }

        String label() {
            return name() + "=" + value;
        }
    }

    static void showSafe() {
        System.out.println("safe count " + Safe.count());
        for (Safe s : Safe.values()) {
            System.out.println("safe " + s.name() + " " + s.lower() + " " + s.ordinal());
        }
        System.out.println("safe lookup " + Safe.valueOf("BETA"));
        System.out.println("safe compare " + Safe.ALPHA.compareTo(Safe.BETA));
    }

    public static void main(String[] args) {
        showSafe();
        System.out.println("ready to touch Broken");
        System.out.println("before reading value");
        System.out.println(Broken.value);
    }
}
