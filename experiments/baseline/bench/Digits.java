// Division and remainder by constants, as in digit sums and in counting modulo a prime.
public class Digits {
    public static void main(String[] args) {
        int sum = 0;
        long ways = 1;
        for (int i = 1; i < 4_000_000; i++) {
            for (int n = i; n > 0; n /= 10) sum += n % 10;
            ways = ways * 31 % 1_000_000_007;
        }
        System.out.println(sum);
        System.out.println(ways);
    }
}
