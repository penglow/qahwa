import java.util.*;
import java.util.stream.*;

/** Primes up to a limit with IntStream filters and reductions. */
class Primes {
    static boolean isPrime(int n) {
        if (n < 2) return false;
        for (int d = 2; d * d <= n; d++) {
            if (n % d == 0) return false;
        }
        return true;
    }

    public static void main(String[] args) {
        int[] primes = IntStream.rangeClosed(2, 50).filter(Primes::isPrime).toArray();
        System.out.println("primes " + Arrays.toString(primes));
        long count = IntStream.rangeClosed(2, 50).filter(Primes::isPrime).count();
        int sum = IntStream.rangeClosed(2, 50).filter(Primes::isPrime).sum();
        OptionalInt largest = IntStream.rangeClosed(2, 50).filter(Primes::isPrime).max();
        System.out.println("count " + count + " sum " + sum + " largest " + largest);
        System.out.println("average " + IntStream.rangeClosed(2, 50).filter(Primes::isPrime).average());
        System.out.println("stats " + IntStream.rangeClosed(2, 50).filter(Primes::isPrime).summaryStatistics());
        List<Integer> boxed = IntStream.rangeClosed(2, 20).filter(Primes::isPrime).boxed().collect(Collectors.toList());
        System.out.println("boxed " + boxed);

        int[] small = IntStream.range(0, 2).filter(Primes::isPrime).toArray();
        System.out.println("below two " + Arrays.toString(small) + " count " + small.length);
        int[] one = IntStream.of(2).filter(Primes::isPrime).toArray();
        System.out.println("one " + Arrays.toString(one));

        List<String> twins = IntStream.rangeClosed(2, 50)
                .filter(Primes::isPrime)
                .filter(p -> isPrime(p + 2))
                .mapToObj(p -> p + "-" + (p + 2))
                .collect(Collectors.toList());
        System.out.println("twins " + twins);

        int[] firstTen = IntStream.iterate(2, x -> x + 1).filter(Primes::isPrime).limit(10).toArray();
        System.out.println("first ten " + Arrays.toString(firstTen));
        int primesBelowThirty = IntStream.range(2, 30).filter(Primes::isPrime).reduce(0, (a, b) -> a + 1);
        System.out.println("count with reduce " + primesBelowThirty);
        System.out.println("none even prime " + IntStream.of(4, 6, 8).noneMatch(Primes::isPrime));
        System.out.println("any even prime " + IntStream.of(4, 2, 8).anyMatch(Primes::isPrime));
        long evenPrimes = IntStream.rangeClosed(2, 100).filter(Primes::isPrime).filter(p -> p % 2 == 0).count();
        System.out.println("even primes " + evenPrimes);
    }
}
