public class SynchronizedFlow {
    static int loops() {
        int total = 0;
        for (int i = 0; i < 5; i++) {
            synchronized (SynchronizedFlow.class) {
                if (i == 1) continue;
                if (i == 3) break;
                total += i;
            }
        }
        return total;
    }
    static int ret() {
        synchronized (SynchronizedFlow.class) {
            return 7;
        }
    }
    static int assign() {
        int x;
        synchronized (SynchronizedFlow.class) {
            x = 3;
        }
        return x;
    }
    static int tryFinally() {
        int x = 0;
        try {
            synchronized (SynchronizedFlow.class) {
                x = 1;
                return x;
            }
        } finally {
            System.out.println("finally " + x);
        }
    }
    static int labeled() {
        int x = 0;
        outer: for (int i = 0; i < 3; i++) {
            synchronized (SynchronizedFlow.class) {
                for (int j = 0; j < 3; j++) {
                    x++;
                    if (j == 1) continue outer;
                    if (i == 2) break outer;
                }
            }
        }
        return x;
    }
    public static void main(String[] args) {
        System.out.println(loops());
        System.out.println(ret());
        System.out.println(assign());
        System.out.println(tryFinally());
        System.out.println(labeled());
        int x = 0;
        synchronized (SynchronizedFlow.class) {
            while (true) {
                x++;
                if (x == 2) break;
            }
        }
        System.out.println(x);
    }
}
