import java.util.Arrays;

public class CrashMatrixSolver {
    record Matrix(int size, int[][] cells) {
        Matrix {
            if (size <= 0) {
                throw new IllegalArgumentException("size must be positive");
            }
            int[][] copy = new int[size][size];
            for (int r = 0; r < size; r++) {
                if (cells[r].length != size) {
                    throw new IllegalArgumentException("not square");
                }
                System.arraycopy(cells[r], 0, copy[r], 0, size);
            }
            cells = copy;
        }

        int at(int r, int c) {
            return cells[r][c];
        }

        String render() {
            StringBuilder sb = new StringBuilder();
            for (int r = 0; r < size; r++) {
                sb.append("  ");
                for (int c = 0; c < size; c++) {
                    if (c > 0) {
                        sb.append(' ');
                    }
                    sb.append(String.format("%4d", cells[r][c]));
                }
                sb.append('\n');
            }
            return sb.toString();
        }
    }

    static class SingularMatrixException extends RuntimeException {
        final int column;

        SingularMatrixException(int column) {
            super("pivot is zero in column " + column);
            this.column = column;
        }
    }

    static String[] solve(Matrix matrix, int[] rhs) {
        int n = matrix.size();
        double[][] a = new double[n][n + 1];
        for (int r = 0; r < n; r++) {
            for (int c = 0; c < n; c++) {
                a[r][c] = matrix.at(r, c);
            }
            a[r][n] = rhs[r];
        }
        for (int col = 0; col < n; col++) {
            int pivotRow = col;
            for (int r = col + 1; r < n; r++) {
                if (Math.abs(a[r][col]) > Math.abs(a[pivotRow][col])) {
                    pivotRow = r;
                }
            }
            System.out.printf("  column %d pivot row %d value %.1f%n", col, pivotRow, a[pivotRow][col]);
            if (Math.abs(a[pivotRow][col]) < 1e-9) {
                throw new SingularMatrixException(col);
            }
            double[] tmp = a[col];
            a[col] = a[pivotRow];
            a[pivotRow] = tmp;
            for (int r = 0; r < n; r++) {
                if (r == col) {
                    continue;
                }
                double factor = a[r][col] / a[col][col];
                for (int c = col; c <= n; c++) {
                    a[r][c] -= factor * a[col][c];
                }
            }
            System.out.println("    after eliminating column " + col + ": row0=" + Arrays.toString(a[0]));
        }
        String[] solution = new String[n];
        for (int r = 0; r < n; r++) {
            solution[r] = String.format("x%d=%.3f", r + 1, a[r][n] / a[r][r]);
        }
        return solution;
    }

    static void printSystem(Matrix matrix, int[] rhs, String title) {
        System.out.println(title);
        System.out.print(matrix.render());
        System.out.println("  rhs " + Arrays.toString(rhs));
    }

    public static void main(String[] args) {
        Matrix first = new Matrix(3, new int[][] {
                {2, 1, 1},
                {1, 3, 2},
                {1, 0, 0}});
        int[] firstRhs = {4, 5, 6};
        printSystem(first, firstRhs, "first system");
        String[] answer = solve(first, firstRhs);
        System.out.println("first answer: " + Arrays.toString(answer));
        Matrix singular = new Matrix(3, new int[][] {
                {1, 2, 3},
                {2, 4, 6},
                {1, 0, 1}});
        int[] secondRhs = {6, 12, 2};
        printSystem(singular, secondRhs, "second system");
        String[] broken = solve(singular, secondRhs);
        System.out.println("second answer: " + Arrays.toString(broken));
    }
}
