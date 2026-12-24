// Longer than one instruction could fill, and filled from a pattern.
class LargeInitializer {
    static final int[] PRIMES = { 2, 3, 5, 7, 11, 13, 17, 19, 23, 29, 31, 37, 41, 43, 47, 53, 59, 61, 67, 71, 73, 79, 83, 89, 97, 101, 103, 107, 109, 113 };

    public static void main(String[] args) {
        long h = 0;
        for (int p : PRIMES) h = h * 31 + p;
        System.out.println(h);
        boolean[] composite = new boolean[100_000];
        int count = 0;
        for (int i = 2; i < composite.length; i++) {
            if (composite[i]) continue;
            count++;
            for (long j = (long) i * i; j < composite.length; j += i) composite[(int) j] = true;
        }
        System.out.println(count);
    }
}
