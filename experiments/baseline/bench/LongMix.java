// 64-bit arithmetic, shifts and remainders.
public class LongMix {
    public static void main(String[] args) {
        long state = 42;
        long sum = 0;
        for (int i = 1; i <= 50_000_000; i++) {
            state = state * 6364136223846793005L + 1442695040888963407L;
            long x = state ^ (state >>> 33);
            sum += (x << 7) ^ (x >> 3);
            if ((i & 3) == 0) sum ^= x % i;
        }
        System.out.println(sum);
    }
}
