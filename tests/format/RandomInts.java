import java.util.Random;

// Random integers with fixed seeds, setSeed, and the errors for bad bounds.
class RandomInts {
    public static void main(String[] args) {
        Random a = new Random(12345L);
        for (int i = 0; i < 6; i++) System.out.println("nextInt() " + a.nextInt());
        Random b = new Random(42);
        for (int i = 0; i < 8; i++) System.out.println("nextInt(100) " + b.nextInt(100));
        Random c = new Random(7);
        for (int i = 0; i < 8; i++) System.out.println("nextInt(10, 20) " + c.nextInt(10, 20));
        Random d = new Random(99);
        for (int i = 0; i < 5; i++) System.out.println("nextLong() " + d.nextLong());

        Random e = new Random(2024);
        int first = e.nextInt();
        e.setSeed(2024);
        System.out.println("setSeed repeats: " + (first == e.nextInt()));

        Random x = new Random(5);
        Random y = new Random(5);
        boolean same = true;
        for (int i = 0; i < 20; i++) if (x.nextInt(1000) != y.nextInt(1000)) same = false;
        System.out.println("same seed same numbers: " + same);

        Random r = new Random(1);
        int[] bounds = {0, -1, Integer.MIN_VALUE};
        for (int i = 0; i < bounds.length; i++) {
            try {
                r.nextInt(bounds[i]);
            } catch (IllegalArgumentException error) {
                System.out.println("nextInt(" + bounds[i] + ") -> " + error);
            }
        }
        int[][] ranges = {{5, 5}, {6, 5}, {-5, -10}, {10, 9}};
        for (int i = 0; i < ranges.length; i++) {
            int origin = ranges[i][0];
            int bound = ranges[i][1];
            try {
                r.nextInt(origin, bound);
            } catch (IllegalArgumentException error) {
                System.out.println("nextInt(" + origin + ", " + bound + ") -> " + error);
            }
        }
        System.out.println("nextInt(1) always zero: " + (r.nextInt(1) == 0));
    }
}
