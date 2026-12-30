public class SynchronizedMethods {
    int n;
    synchronized void bump(int d) {
        n += d;
    }
    static synchronized int twice(int x) {
        return x * 2;
    }
    synchronized int get() {
        return n;
    }
    public static void main(String[] args) {
        SynchronizedMethods s = new SynchronizedMethods();
        s.bump(3);
        s.bump(4);
        System.out.println(s.get());
        System.out.println(twice(7));
        System.out.println(s.n);
        synchronized (s) {
            System.out.println("done");
        }
    }
}
