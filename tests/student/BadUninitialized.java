// Uses: compile error: variable might not be initialized
public class BadUninitialized {
    static int sumOfDigits(int n) {
        int total = 0;
        while (n > 0) {
            total += n % 10;
            n /= 10;
        }
        return total;
    }

    static boolean isPrime(int n) {
        if (n < 2) return false;
        for (int d = 2; d * d <= n; d++) {
            if (n % d == 0) return false;
        }
        return true;
    }

    public static void main(String[] args) {
        int best;
        if (args.length > 0) best = 1;
        System.out.println(best);
    }
}
