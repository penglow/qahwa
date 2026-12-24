// Uses: 2D jagged arrays, in-place rotation
public class MatrixRotate {
    static void rotate(int[][] m) {
        int n = m.length;
        for (int i = 0; i < n; i++)
            for (int j = i + 1; j < n; j++) {
                int t = m[i][j]; m[i][j] = m[j][i]; m[j][i] = t;
            }
        for (int[] row : m)
            for (int a = 0, b = n - 1; a < b; a++, b--) {
                int t = row[a]; row[a] = row[b]; row[b] = t;
            }
    }
    static void print(int[][] m) {
        for (int[] r : m) {
            for (int v : r) System.out.print(String.format("%4d", v));
            System.out.println();
        }
    }
    public static void main(String[] args) {
        int[][] m = new int[4][4];
        for (int i = 0; i < 16; i++) m[i / 4][i % 4] = i + 1;
        rotate(m);
        print(m);
        int[][] tri = new int[8][];
        for (int i = 0; i < tri.length; i++) {
            tri[i] = new int[i + 1];
            tri[i][0] = tri[i][i] = 1;
            for (int j = 1; j < i; j++) tri[i][j] = tri[i - 1][j - 1] + tri[i - 1][j];
        }
        print(tri);
    }
}
