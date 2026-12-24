// A loop whose length depends on the data, with a branch in each step.
public class Collatz {
    public static void main(String[] args) {
        int best = 0;
        int longest = 0;
        for (int start = 1; start < 600_000; start++) {
            long n = start;
            int steps = 0;
            while (n != 1) {
                n = n % 2 == 0 ? n / 2 : 3 * n + 1;
                steps++;
            }
            if (steps > longest) {
                longest = steps;
                best = start;
            }
        }
        System.out.println(best);
        System.out.println(longest);
    }
}
