public class BadSynchronizedNull {
    public static void main(String[] args) {
        synchronized (null) {
            System.out.println("x");
        }
    }
}
