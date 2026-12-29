import java.util.Random;

// A dice simulation with a fixed seed.
class StudentDice {
    public static void main(String[] args) {
        Random random = new Random(2026);
        int[] counts = new int[13];
        System.out.println("Roll  Die1 Die2 Sum");
        for (int roll = 1; roll <= 20; roll++) {
            int a = 1 + random.nextInt(6);
            int b = 1 + random.nextInt(6);
            int sum = a + b;
            counts[sum]++;
            System.out.printf("%4d %5d %4d %4d%n", roll, a, b, sum);
        }
        System.out.println("Sum  Count");
        int total = 0;
        for (int sum = 2; sum <= 12; sum++) {
            if (counts[sum] > 0) {
                System.out.printf("%3d %6d%n", sum, counts[sum]);
            }
            total += counts[sum];
        }
        System.out.println("Total rolls: " + total);
    }
}
