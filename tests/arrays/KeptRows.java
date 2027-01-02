import java.util.Arrays;

// Rows `a[i]` in loops that do not change them, and loops that do, with every way to fail.
public class KeptRows {
    static int[][] shared = {{1, 2, 3}, {4, 5, 6}};
    static int calls;

    static int say(String s, int v) {
        System.out.println("  " + s);
        return v;
    }
    static void swap(int[][] a) {
        int[] t = a[0];
        a[0] = a[1];
        a[1] = t;
    }
    static void report(String name, Runnable r) {
        try {
            r.run();
            System.out.println(name + ": no failure");
        } catch (RuntimeException e) {
            StackTraceElement at = e.getStackTrace()[0];
            System.out.println(name + ": " + e + " at " + at.getMethodName() + ":" + at.getLineNumber());
        }
    }
    static int sum(int[][] a, int i, int n) {
        int s = 0;
        for (int j = 0; j < n; j++)
            s += a[i][j];
        return s;
    }
    static void fill(long[][] a, int i, int n) {
        for (int j = 0; j < n; j++) {
            System.out.print(j + " ");
            a[i - 1][j] = a[i][j] + 1;
        }
    }
    static void order(int[][] a, int i) {
        for (int j = 0; j < 2; j++)
            a[i][say("index", j)] = say("value", 7);
    }
    static void orderOfSum(int[][] a, int i) {
        for (int j = 0; j < 2; j++)
            a[i][j] += say("more", 7);
    }
    static void quiet(int[][] a, int i, int[] to, int k) {
        for (int j = 0; j < 2; j++)
            a[i][j / k] = to[j] = 5 / (k - 1);
    }
    static int steps(short[][] a, int i) {
        int s = 0;
        for (int j = 0; j < a[i].length; j++) {
            s = s * 3 + a[i][j]++;
            s += --a[i][j] + (a[i][j] *= 2) + (a[i][j] = (short) (a[i][j] + 70000));
        }
        return s;
    }

    public static void main(String[] args) {
        int[][] a = {{1, 2, 3}, {4, 5, 6, 7}, null, {}};
        System.out.println(sum(a, 0, 3) + " " + sum(a, 1, 4) + " " + sum(a, 2, 0) + " " + sum(a, 9, 0) + " " + sum(null, 0, -1));
        report("null row", () -> sum(a, 2, 1));
        report("no row", () -> sum(a, 4, 1));
        report("negative row", () -> sum(a, -1, 1));
        report("no rows", () -> sum(null, 0, 1));
        report("short row", () -> sum(a, 0, 4));
        report("empty row", () -> sum(a, 3, 1));
        long[][] b = {{1, 2, 3}, {4, 5}, null};
        report("store", () -> fill(b, 1, 2));
        report("store, short", () -> fill(b, 1, 3));
        report("store, from null", () -> fill(b, 2, 1));
        report("store, no row", () -> fill(b, 0, 1));
        System.out.println(Arrays.deepToString(b));
        report("order", () -> order(a, 0));
        report("order, null row", () -> order(a, 2));
        report("order, no row", () -> order(a, 4));
        report("order, empty", () -> order(a, 3));
        report("sum, null row", () -> orderOfSum(a, 2));
        report("sum, no row", () -> orderOfSum(a, 4));
        int[] to = {0, 0};
        report("divide, null row", () -> quiet(a, 2, to, 2));
        System.out.println(Arrays.toString(to));
        report("divide by 0 after null row", () -> quiet(a, 2, to, 1));
        report("divide by 0 before null row", () -> quiet(a, 2, to, 0));
        System.out.println(steps(new short[][] {{1, -2, 30000}, {9}}, 0));

        // Loops that change the row, its place or the arrays.
        int s = 0, i = 0;
        for (int j = 0; j < 3; j++) {
            s = s * 10 + shared[i][j];
            i ^= 1;
        }
        int[][] c = shared, d = c;
        for (int j = 0; j < 3; j++) {
            s = s * 10 + c[0][j];
            d[0] = new int[] {7, 8, 9};
        }
        for (int j = 0; j < 3; j++) {
            s = s * 10 + c[0][j] % 10;
            swap(d);
        }
        Runnable r = () -> c[1] = new int[] {calls++, calls, calls};
        for (int j = 0; j < 3; j++) {
            s = s * 10 + c[1][j];
            r.run();
        }
        int[][] e = c;
        for (int j = 0; j < 3; j++) {
            s = s * 10 + e[1][j];
            e = new int[][] {{}, {6, 6, 6}};
        }
        Object[] all = c;
        for (int j = 0; j < 3; j++) {
            s += c[1][j];
            all[1] = new int[] {j, j, j};
        }
        System.out.println(s);
        int[][][] deep = {{{1, 2}, {3, 4}}, {{5, 6}, {7, 8}}};
        int t = 0;
        for (int x = 0; x < 2; x++)
            for (int y = 0; y < 2; y++)
                for (int z = 0; z < 2; z++) {
                    if (z == 1 && y == 0) continue;
                    t = t * 9 + deep[x][y][z] + deep[1][y][z];
                }
        String[][] names = {{"a", "b"}, {"c", "d"}};
        for (int j = 0; j < 2; j++) t += names[1][j].charAt(0) + names[0][j].length();
        for (Object o : new Object[] {new int[][] {{1}}, new int[][] {{2}}})
            if (o instanceof int[][] m) for (int j = 0; j < 1; j++) t = t * 2 + m[0][j];
        System.out.println(t);

        // The row comes back after a failure.
        for (int j = 0; j < 3; j++) {
            try {
                for (int k = 0; k < 2; k++) s += a[j + 1][k];
            } catch (RuntimeException x) {
                System.out.println(j + " " + x.getMessage());
                a[j + 1] = new int[] {100, 200};
                if (s < 1 << 30) j--;
                s |= 1 << 30;
            }
        }
        System.out.println(s);
        double[][] grid = new double[3][4];
        for (int x = 0; x < 3; x++) for (int y = 0; y < 4; y++) grid[x][y] = x == 0 ? y : grid[x - 1][y] * 2 + x;
        System.out.println(Arrays.deepToString(grid));
        for (int j = 0; j < 2; j++) a[2][j] = a[5][j];
    }
}
