// Uses: compile error: missing return
public class BadMissingReturn {
    static int sign(int x) {
        if (x > 0) return 1;
        else if (x < 0) return -1;
    }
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
        System.out.println(sign(3));
    }
}
