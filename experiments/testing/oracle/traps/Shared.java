import java.util.Locale;

class Shared {
    public static void main(String[] args) throws Exception {
        Locale.setDefault(Locale.GERMANY);
        System.out.println(String.format("%.2f", 1.5));
        Thread t = new Thread(() -> System.out.println(Thread.currentThread().getName()));
        t.start();
        t.join();
        String made = new StringBuilder("qah").append("wa").toString();
        System.out.println(made.intern() == made);
    }
}
