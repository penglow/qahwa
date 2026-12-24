// Nested loops over double[][].
public class MatrixMultiply {
    static double[][] fill(int n, int seed) {
        double[][] m = new double[n][n];
        for (int i = 0; i < n; i++)
            for (int j = 0; j < n; j++) m[i][j] = ((i * 31 + j * 17 + seed) % 100) / 8.0;
        return m;
    }

    static double[][] multiply(double[][] a, double[][] b) {
        int n = a.length;
        double[][] c = new double[n][n];
        for (int i = 0; i < n; i++)
            for (int j = 0; j < n; j++) {
                double sum = 0;
                for (int k = 0; k < n; k++) sum += a[i][k] * b[k][j];
                c[i][j] = sum;
            }
        return c;
    }

    public static void main(String[] args) {
        int n = 260;
        double[][] c = multiply(fill(n, 1), fill(n, 2));
        c = multiply(c, fill(n, 3));
        double trace = 0;
        for (int i = 0; i < n; i++) trace += c[i][n - 1 - i];
        System.out.println((long) trace);
    }
}
