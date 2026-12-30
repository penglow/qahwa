// A constant's constructor throws a RuntimeException during initialization (JLS 12.4.2).
class UncaughtInitConstructor {
    enum Safe {
        ONE(1),
        TWO(2);

        final int value;

        Safe(int value) {
            this.value = value;
        }

        int doubled() {
            return value * 2;
        }
    }

    enum Broken {
        GOOD(1),
        BAD(2);

        final int n;

        Broken(int n) {
            this.n = n;
            if (n == 2) {
                throw new IllegalStateException("bad constant");
            }
        }

        int square() {
            return n * n;
        }
    }

    public static void main(String[] args) {
        System.out.println("safe values");
        for (Safe s : Safe.values()) {
            System.out.println(s.name() + " " + s.value + " " + s.doubled());
        }
        System.out.println("safe compare " + Safe.ONE.compareTo(Safe.TWO));
        System.out.println("safe lookup " + Safe.valueOf("TWO"));
        System.out.println("safe text " + Safe.ONE + " " + Safe.ONE.ordinal());
        System.out.println("initializing Broken");
        System.out.println(Broken.GOOD.square());
    }
}
