import java.util.*;

/** Loops inside loops: every way out of them, and the variables around them. */
public class Nests {
    static int calls;
    int field = 3;

    static int find(int[][] grid, int wanted) {
        for (int i = 0; i < grid.length; i++)
            for (int j = 0; j < grid[i].length; j++)
                if (grid[i][j] == wanted) return i * 1000 + j;
        return -1;
    }

    static String text(int n) {
        String last = null;
        for (int i = 0; ; i++) {
            StringBuilder b = new StringBuilder();
            for (int j = 0; j <= i; j++) b.append((char) ('a' + j % 26));
            last = b.toString();
            if (i == n) return last;
        }
    }

    static double number(int n) {
        double sum = 0;
        int i = 0;
        while (true) {
            long part = 1;
            for (int j = 1; j < 5; j++) part *= i + j;
            sum += 1.0 / part;
            if (i++ > n) return sum;
        }
    }

    static long labels(int n) {
        long sum = 0;
        outer:
        for (int i = 0; i < n; i++) {
            for (int j = 0; j < n; j++) {
                if (j > i) continue outer;
                if (i * j > 5000) break outer;
                if ((i ^ j) % 7 == 0) continue;
                sum += i * j;
            }
            sum -= 1000000;
        }
        return sum;
    }

    static int around(int n) {
        int count = 0;
        block:
        {
            for (int i = n; i >= 0; i -= 3) {
                for (int j = i; j > 0; j /= 2) {
                    count++;
                    if (count == 777) break block;
                }
            }
            count = -count;
        }
        return count;
    }

    static int moves(int n) {
        int steps = 0;
        for (int i = 0; i < n; i++) {
            for (int j = 0; j < 3; j++) steps++;
            if (i % 5 == 4 && steps < 2000) i -= 3;
            if (i % 11 == 0) n--;
        }
        return steps * 1000 + n;
    }

    static int edges() {
        int rounds = 0;
        for (int i = Integer.MAX_VALUE - 90; i < Integer.MAX_VALUE; i++)
            for (int j = 0; j < 2; j++) rounds += j;
        for (int i = Integer.MIN_VALUE + 90; i > Integer.MIN_VALUE; i--)
            for (int j = 0; j < 2; j++) rounds += j;
        for (int i = Integer.MAX_VALUE - 90; i > 0; i++)
            for (int j = 0; j < 2; j++) rounds += j;
        int from = -5, to = -70;
        for (int i = from; i >= to; i--)
            for (int j = 0; j < 2; j++) rounds += j;
        for (int i = 5; i < to; i++)
            for (int j = 0; j < 2; j++) rounds += 1000;
        return rounds;
    }

    static int changingLimit(String s) {
        int n = 0;
        String t = s;
        for (int i = 0; i < t.length(); i++) {
            for (int j = 0; j < 2; j++) n++;
            if (i % 2 == 0 && t.length() > 70) t = t.substring(2);
        }
        int[] a = new int[100];
        for (int i = 0; i < a.length; i++) {
            for (int j = 0; j < 2; j++) a[i] += j;
            if (i == 80) a = new int[90];
        }
        return n * 1000 + a.length + a[89];
    }

    static int order(int n) {
        int seen = 0, i = 0;
        while (i++ < n) {
            int j = 0;
            do {
                if (j == 3) continue;
                seen += i;
            } while (++j < 5);
        }
        do {
            for (int k = 0; k < 2; k++) seen ^= i + k;
            if (i % 3 == 0) continue;
            seen++;
        } while (i-- > 0);
        return seen * 31 + i;
    }

    static String guarded(int n) {
        String log = "";
        int i = 0, last = -1;
        try {
            for (i = 0; i < n; i++) {
                for (int j = 0; j < 4; j++) {
                    last = i * 10 + j;
                    if (i == 97) throw new IllegalStateException("at " + last);
                }
            }
        } catch (IllegalStateException e) {
            log += e.getMessage() + " " + i + " " + last;
        } finally {
            log += " finally " + i;
        }
        return log;
    }

    static int finallyInside(int n) {
        int count = 0;
        for (int i = 0; i < n; i++) {
            for (int j = 0; j < 3; j++) {
                try {
                    if (j == 1) continue;
                    if (i == 90 && j == 2) return count;
                    if (i % 10 == 9) break;
                    if (i % 7 == 6) throw new RuntimeException();
                } catch (RuntimeException e) {
                    count += 100;
                } finally {
                    count++;
                }
            }
        }
        return -count;
    }

    static int yields(int k, int n) {
        int twice = switch (k) {
            case 1 -> {
                for (int i = 0; i < n; i++)
                    for (int j = 0; j < n; j++)
                        if (i * j == 420) yield i * 100 + j;
                yield -1;
            }
            case 2 -> {
                int sum = 0;
                for (int i = 0; i < n; i++)
                    for (int j : new int[] {1, 2, 3}) sum += i * j;
                yield sum;
            }
            default -> k;
        };
        return twice * 2;
    }

    Nests(int n) {
        for (int i = 0; i < n; i++) {
            for (int j = 0; j < 2; j++) field += i;
            if (field > 5000) return;
        }
        field = -1;
    }

    static int deep(int depth) {
        int sum = 0;
        for (int i = 0; i < 90; i++)
            for (int j = 0; j < 2; j++)
                if (i == 70 && j == 1 && depth > 0) sum += deep(depth - 1);
                else sum++;
        return sum;
    }

    static int endless(int x) {
        for (int i = 0; i < 100 + x; i++)
            for (int j = 0; j < 2; j++) x += endless(x);
        return x;
    }

    static int reused(Object o, int n) {
        int sum = 0;
        {
            String s = o.toString();
            sum += s.length();
        }
        String t = null;
        int[] b = null;
        {
            int[] a = new int[n];
            a[0] = 2;
            sum += a[0];
        }
        int[] c = null;
        for (int i = 0; i < n; i++) {
            for (int j = 0; j < 2; j++) {
                if (t != null) sum += t.length();
                if (c != null) sum += c[i % c.length];
                if (b != null) sum += b.length;
            }
            if (i == 75) t = "abc";
            if (i == 80) c = new int[] {1, 2};
            if (i == 85) b = new int[4];
        }
        return sum;
    }

    static long lambdas(int n) {
        long[] total = {0};
        Runnable r = () -> {
            for (int i = 0; i < n; i++)
                for (int j = 0; j < n; j++) {
                    if (j == 50) return;
                    total[0] += i + j;
                }
        };
        r.run();
        for (int i = 0; i < n; i++) {
            int own = i;
            java.util.function.IntUnaryOperator f = x -> x * own;
            for (int j = 0; j < 3; j++) total[0] += f.applyAsInt(j);
        }
        return total[0];
    }

    static int limits(int n) {
        final int size = n + 1;
        int[] a = new int[size], b = new int[n + 2], c = new int[n];
        Integer boxed = 1000;
        int sum = 0;
        for (int i = 0; i <= n; i++) {
            a[i] = i;
            b[i + 1] = a[i] * 2;
            for (int j = i; j < n; j++) c[j] += boxed;
        }
        for (int i = 0; i < size; i++) sum += a[i];
        for (int i = 1; i <= n + 1; i++) sum += b[i];
        for (int i = 0; i < n; i++) sum += c[i];
        try {
            for (int i = 0; i <= n; i++) c[i]++;
        } catch (ArrayIndexOutOfBoundsException e) {
            System.out.println(e.getMessage());
        }
        return sum;
    }

    static int collections(int n) {
        List<List<Integer>> all = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            List<Integer> row = new ArrayList<>();
            for (int j = 0; j < i % 5; j++) row.add(i * j);
            all.add(row);
        }
        int sum = 0;
        for (List<Integer> row : all)
            for (int x : row) {
                if (x == 300) return sum;
                sum += x;
            }
        return -sum;
    }

    public static void main(String[] args) {
        int[][] grid = new int[120][];
        for (int i = 0; i < grid.length; i++) {
            grid[i] = new int[i];
            for (int j = 0; j < i; j++) grid[i][j] = i * j;
        }
        System.out.println(find(grid, 99 * 98) + " " + find(grid, 2) + " " + find(grid, -5));
        System.out.println(text(70) + " " + number(99) + " " + labels(90) + " " + labels(300));
        System.out.println(around(100) + " " + around(10000) + " " + moves(200) + " " + edges());
        System.out.println(changingLimit("x".repeat(150)) + " " + order(80) + " " + order(0));
        System.out.println(guarded(90) + " | " + guarded(200));
        System.out.println(finallyInside(50) + " " + finallyInside(200));
        System.out.println(yields(1, 90) + " " + yields(1, 5) + " " + yields(2, 90) + " " + yields(7, 1));
        System.out.println(new Nests(200).field + " " + new Nests(66).field);
        System.out.println(deep(5) + " " + reused("four", 99) + " " + lambdas(99) + " " + limits(100) + " " + collections(200) + " " + collections(50));
        try {
            System.out.println(endless(0));
        } catch (StackOverflowError e) {
            System.out.println("full");
        }
    }
}
