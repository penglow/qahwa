// A constant's constructor throws a RuntimeException during initialization (JLS 12.4.2).
class UncaughtInitConstructor {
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
    }
    public static void main(String[] args) {
        System.out.println("initializing Broken");
        System.out.println(Broken.GOOD);
    }
}
