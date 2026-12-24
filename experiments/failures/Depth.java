public class Depth {
    static int d;

    static void f() {
        d++;
        f();
    }

    public static void main(String[] args) {
        for (int i = 0; i < 3; i++) {
            d = 0;
            try {
                f();
            } catch (StackOverflowError e) {
                System.out.println("depth " + d + ", trace frames " + e.getStackTrace().length);
            }
        }
    }
}
