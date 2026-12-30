import java.util.Arrays;
import java.util.List;
import java.util.function.IntUnaryOperator;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

public class MatrixLab {
    record Matrix(int rows, int cols, int[][] cells) {
        Matrix {
            if (rows <= 0 || cols <= 0) {
                throw new IllegalArgumentException("matrix size must be positive");
            }
            if (cells == null || cells.length != rows) {
                throw new IllegalArgumentException("row count mismatch");
            }
            int[][] copy = new int[rows][cols];
            for (int r = 0; r < rows; r++) {
                if (cells[r] == null || cells[r].length != cols) {
                    throw new IllegalArgumentException("column count mismatch in row " + r);
                }
                System.arraycopy(cells[r], 0, copy[r], 0, cols);
            }
            cells = copy;
        }

        int at(int r, int c) {
            return cells[r][c];
        }

        Matrix multiply(Matrix other) {
            if (cols != other.rows()) {
                throw new IllegalArgumentException("cannot multiply " + rows + "x" + cols + " by "
                        + other.rows() + "x" + other.cols());
            }
            int[][] result = new int[rows][other.cols()];
            for (int r = 0; r < rows; r++) {
                for (int c = 0; c < other.cols(); c++) {
                    int sum = 0;
                    for (int k = 0; k < cols; k++) {
                        sum += cells[r][k] * other.cells[k][c];
                    }
                    result[r][c] = sum;
                }
            }
            return new Matrix(rows, other.cols(), result);
        }

        Matrix transpose() {
            int[][] result = new int[cols][rows];
            for (int r = 0; r < rows; r++) {
                for (int c = 0; c < cols; c++) {
                    result[c][r] = cells[r][c];
                }
            }
            return new Matrix(cols, rows, result);
        }

        Matrix scale(int factor) {
            int[][] result = new int[rows][cols];
            for (int r = 0; r < rows; r++) {
                for (int c = 0; c < cols; c++) {
                    result[r][c] = cells[r][c] * factor;
                }
            }
            return new Matrix(rows, cols, result);
        }

        Matrix map(IntUnaryOperator op) {
            int[][] result = new int[rows][cols];
            for (int r = 0; r < rows; r++) {
                for (int c = 0; c < cols; c++) {
                    result[r][c] = op.applyAsInt(cells[r][c]);
                }
            }
            return new Matrix(rows, cols, result);
        }

        int trace() {
            if (rows != cols) {
                throw new IllegalArgumentException("trace needs a square matrix");
            }
            int sum = 0;
            for (int i = 0; i < rows; i++) {
                sum += cells[i][i];
            }
            return sum;
        }

        int determinant() {
            if (rows != cols) {
                throw new IllegalArgumentException("determinant needs a square matrix");
            }
            if (rows == 1) {
                return cells[0][0];
            }
            if (rows == 2) {
                return cells[0][0] * cells[1][1] - cells[0][1] * cells[1][0];
            }
            int det = 0;
            for (int c = 0; c < cols; c++) {
                int[][] minor = new int[rows - 1][cols - 1];
                for (int r = 1; r < rows; r++) {
                    int mc = 0;
                    for (int k = 0; k < cols; k++) {
                        if (k != c) {
                            minor[r - 1][mc++] = cells[r][k];
                        }
                    }
                }
                int sign = c % 2 == 0 ? 1 : -1;
                det += sign * cells[0][c] * new Matrix(rows - 1, cols - 1, minor).determinant();
            }
            return det;
        }

        String render() {
            StringBuilder sb = new StringBuilder();
            for (int r = 0; r < rows; r++) {
                sb.append("  [");
                for (int c = 0; c < cols; c++) {
                    if (c > 0) {
                        sb.append(' ');
                    }
                    sb.append(String.format("%4d", cells[r][c]));
                }
                sb.append(" ]\n");
            }
            return sb.toString();
        }
    }

    sealed interface Op permits ScaleOp, MultiplyOp, TransposeOp, SquareOp {
    }

    record ScaleOp(int factor) implements Op {
    }

    record MultiplyOp(Matrix other) implements Op {
    }

    record TransposeOp() implements Op {
    }

    record SquareOp() implements Op {
    }

    static Matrix apply(Matrix base, Op op) {
        return switch (op) {
            case ScaleOp(var factor) -> base.scale(factor);
            case MultiplyOp(var other) -> base.multiply(other);
            case TransposeOp t -> base.transpose();
            case SquareOp s -> base.multiply(base);
        };
    }

    static Matrix parse(String text) {
        String[] lines = text.strip().split("\n");
        int rows = lines.length;
        int cols = lines[0].strip().split(" ").length;
        int[][] cells = new int[rows][cols];
        for (int r = 0; r < rows; r++) {
            String[] parts = lines[r].strip().split(" ");
            for (int c = 0; c < cols; c++) {
                cells[r][c] = Integer.parseInt(parts[c]);
            }
        }
        return new Matrix(rows, cols, cells);
    }

    public static void main(String[] args) {
        Matrix a = parse("""
                2 1 0
                -1 3 2
                4 0 5""");
        Matrix b = parse("""
                1 2
                0 1
                3 -1""");
        Matrix square = parse("""
                2 -1 3
                0 4 1
                5 2 -2""");
        System.out.println("matrix types: Matrix, Op");
        System.out.println("A:");
        System.out.print(a.render());
        System.out.println("B:");
        System.out.print(b.render());

        List<Op> ops = List.of(new ScaleOp(3), new MultiplyOp(b), new TransposeOp(), new SquareOp());
        for (Op op : ops) {
            try {
                Matrix result = apply(a, op);
                System.out.println(op.getClass().getSimpleName() + " -> " + result.rows() + "x" + result.cols()
                        + " trace=" + (result.rows() == result.cols() ? result.trace() : "n/a"));
                System.out.print(result.render());
            } catch (IllegalArgumentException e) {
                System.out.println(op.getClass().getSimpleName() + " error: " + e.getMessage());
            }
        }

        System.out.println("square determinant: " + square.determinant());
        try {
            System.out.println("A determinant: " + a.determinant());
        } catch (IllegalArgumentException e) {
            System.out.println("A error: " + e.getMessage());
        }

        System.out.println("row sums: " + IntStream.range(0, a.rows())
                .mapToObj(r -> Arrays.stream(a.cells()[r]).sum())
                .collect(Collectors.toList()));
        System.out.println("column sums: " + IntStream.range(0, a.cols())
                .mapToObj(c -> IntStream.range(0, a.rows()).map(r -> a.cells()[r][c]).sum())
                .collect(Collectors.toList()));
        System.out.println("positive entries: " + IntStream.range(0, a.rows())
                .flatMap(r -> Arrays.stream(a.cells()[r]))
                .filter(v -> v > 0)
                .boxed()
                .collect(Collectors.toList()));

        Matrix doubled = a.map(v -> v * 2);
        Matrix negated = doubled.map(v -> -v);
        System.out.print("negated double:\n" + negated.render());
        var stats = IntStream.range(0, a.rows())
                .flatMap(r -> Arrays.stream(a.cells()[r]))
                .summaryStatistics();
        System.out.println("stats: count=" + stats.getCount() + " sum=" + stats.getSum()
                + " min=" + stats.getMin() + " max=" + stats.getMax());
        try {
            new Matrix(2, 2, new int[][] {{1, 2}, {3}});
        } catch (IllegalArgumentException e) {
            System.out.println("bad matrix: " + e.getMessage());
        }
        System.out.println("transpose twice rows=" + a.transpose().transpose().rows()
                + " cols=" + a.transpose().transpose().cols());
    }
}
