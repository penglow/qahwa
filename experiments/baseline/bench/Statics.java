// Static fields that change in every step, and calls of small methods.
public class Statics {
    static int seed = 7;
    static int hits;

    static int next() {
        seed = seed * 1103515245 + 12345;
        return seed >>> 16;
    }

    static boolean inside(int x, int y) {
        return x * x + y * y < 32768 * 32768;
    }

    public static void main(String[] args) {
        for (int i = 0; i < 20_000_000; i++) {
            if (inside(next() & 32767, next() & 32767)) hits++;
        }
        System.out.println(hits);
    }
}
