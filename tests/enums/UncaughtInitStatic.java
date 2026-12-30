// A static field initializer throws during enum initialization.
class UncaughtInitStatic {
    enum Broken {
        X;
        static int value = compute();
        static int compute() {
            throw new IllegalArgumentException("bad static");
        }
    }
    public static void main(String[] args) {
        System.out.println("before reading value");
        System.out.println(Broken.value);
    }
}
