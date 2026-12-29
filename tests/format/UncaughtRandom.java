import java.util.Random;

// Random.nextInt with zero as the bound throws an exception that main does not catch.
class UncaughtRandom {
    static Random make() {
        return new Random(9);
    }

    static int roll(Random random) {
        return random.nextInt(100);
    }

    public static void main(String[] args) {
        Random random = make();
        System.out.println("start");
        System.out.println(roll(random));
        System.out.println("next roll");
        // Zero is not a valid bound, and the exception is not caught.
        System.out.println(random.nextInt(0));
        System.out.println("after");
    }
}
