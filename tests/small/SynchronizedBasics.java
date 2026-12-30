public class SynchronizedBasics {
    static final Object LOCK = new Object();
    int field;
    static int sf;
    public static void main(String[] args) {
        Object o = new Object();
        synchronized (o) { System.out.println("one"); }
        synchronized (LOCK) { synchronized (LOCK) { System.out.println("nested"); } }
        synchronized (SynchronizedBasics.class) { System.out.println("class"); }
        synchronized ("text") { System.out.println("text"); }
        int[] arr = {1, 2};
        synchronized (arr) { System.out.println(arr.length); }
        SynchronizedBasics b = new SynchronizedBasics();
        synchronized (b) { b.field = 5; sf = 2; System.out.println(b.field + sf); }
        synchronized (o) { try { throw new RuntimeException("x"); } catch (RuntimeException e) { System.out.println(e.getMessage()); } }
        System.out.println("done");
    }
}
