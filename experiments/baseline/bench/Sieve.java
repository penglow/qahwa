// Integer loops over a boolean array.
public class Sieve {
    static int sieve(boolean[] composite) {
        int n = composite.length;
        for (int i = 0; i < n; i++) composite[i] = false;
        int count = 0;
        for (int i = 2; i < n; i++) {
            if (composite[i]) continue;
            count++;
            for (long j = (long) i * i; j < n; j += i) composite[(int) j] = true;
        }
        return count;
    }

    public static void main(String[] args) {
        boolean[] composite = new boolean[1_000_000];
        int sum = 0;
        for (int round = 0; round < 12; round++) sum += sieve(composite) + round;
        System.out.println(sum);
    }
}
