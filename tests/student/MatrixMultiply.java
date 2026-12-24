// Uses: 2D arrays, long arithmetic, printf
import java.util.*;
public class MatrixMultiply {
    static long[][] mul(long[][] a, long[][] b) {
        int n = a.length;
        long[][] c = new long[n][n];
        for (int i = 0; i < n; i++)
            for (int j = 0; j < n; j++)
                for (int k = 0; k < n; k++)
                    c[i][j] += a[i][k] * b[k][j];
        return c;
    }
    public static void main(String[] args) {
        long[][] m = {{1, 1, 0}, {1, 0, 1}, {1, 0, 0}};
        long[][] r = m;
        for (int i = 0; i < 20; i++) r = mul(r, m);
        for (long[] row : r) {
            for (long v : row) System.out.printf("%10d", v);
            System.out.println();
        }
        System.out.println(Arrays.deepToString(m));
        int big = 100000;
        System.out.println(big * big);
        System.out.println((long) big * big);
    }
}
