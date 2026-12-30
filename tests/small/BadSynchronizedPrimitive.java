public class BadSynchronizedPrimitive {
    public static void main(String[] args) {
        synchronized (1) {
            System.out.println("x");
        }
    }
}
