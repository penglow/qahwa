// Nested loops in static initializers, which have no parameters, after methods that have some.
public class NestAtStart {
    static long mix(int a, long b, double c) {
        long s = 0;
        for (int i = 0; i < a; i++)
            for (int j = 0; j < i; j++) s += b * j + (long) c;
        return s;
    }
    static class First {
        static int[] primes = new int[100];
        static int count;
        static {
            boolean[] off = new boolean[500];
            for (int i = 2; i < off.length; i++) {
                if (off[i]) continue;
                if (count < primes.length) primes[count++] = i;
                for (int j = i + i; j < off.length; j += i) off[j] = true;
            }
        }
    }
    static class Second {
        static final long total;
        static String text = "";
        static {
            long t = NestAtStart.mix(9, 4L, 2.5);
            double half = 0.5;
            int round = 0;
            while (round < 200) {
                for (char c = 'a'; c < 'e'; c++) {
                    t += c;
                    half += t % 3;
                    if (round == 150 && c == 'c') text += c;
                }
                round++;
            }
            total = t + (long) half;
        }
    }
    static int start = 3;
    static {
        int k = 0;
        do {
            for (int i = 0; i < 80; i++) start += i ^ k;
        } while (++k < 70);
    }
    public static void main(String[] args) {
        System.out.println(start + " " + mix(70, 3, 1.5));
        System.out.println(First.count + " " + First.primes[First.count - 1]);
        System.out.println(Second.total + " " + Second.text);
    }
}
