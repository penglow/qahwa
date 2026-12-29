import java.util.stream.*;

/** A forEach consumer throws part way through and the exception ends the program. */
class UncaughtForEach {
    static int limit() {
        int n = 0;
        for (int i = 1; i <= 6; i++) n++;
        return n;
    }

    static int square(int x) {
        return x * x;
    }

    public static void main(String[] args) {
        int limit = limit();
        System.out.println("limit " + limit);
        System.out.println("square " + square(5));
        int total = 0;
        for (int i = 1; i <= limit; i++) total += i;
        System.out.println("plain sum " + total);
        System.out.println("stream sum " + IntStream.rangeClosed(1, limit).sum());
        System.out.println("start");
        int[] seen = {0};
        IntStream.rangeClosed(1, limit)
                .forEach(x -> {
                    if (x == 4) throw new IllegalStateException("stop at " + x);
                    seen[0]++;
                    System.out.println("item " + x);
                });
        System.out.println("seen " + seen[0]);
        System.out.println("done");
    }
}
