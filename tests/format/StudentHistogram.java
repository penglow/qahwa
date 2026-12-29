import java.util.Random;

// A histogram of random test scores in ten-point buckets.
class StudentHistogram {
    public static void main(String[] args) {
        Random random = new Random(77);
        int[] buckets = new int[11];
        for (int i = 0; i < 100; i++) {
            int score = random.nextInt(101);
            buckets[score / 10]++;
        }
        System.out.println("Score    Count  Chart");
        System.out.println("---------------------");
        for (int i = 0; i <= 10; i++) {
            int low = i * 10;
            int high = i == 10 ? 100 : low + 9;
            String chart = "";
            for (int j = 0; j < buckets[i]; j++) {
                chart += "*";
            }
            System.out.printf("%3d-%-3d %4d   %s%n", low, high, buckets[i], chart);
        }
    }
}
