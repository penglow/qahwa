import java.util.*;
import java.util.stream.*;

/** Transposing and inspecting a small integer matrix with streams. */
class Transpose {
    static int[][] transpose(int[][] matrix) {
        if (matrix.length == 0) return new int[0][];
        int columns = matrix[0].length;
        return IntStream.range(0, columns)
                .mapToObj(c -> IntStream.range(0, matrix.length).map(r -> matrix[r][c]).toArray())
                .toArray(int[][]::new);
    }

    public static void main(String[] args) {
        int[][] matrix = {{1, 2, 3}, {4, 5, 6}};
        int[][] transposed = transpose(matrix);
        System.out.println("matrix " + Arrays.deepToString(matrix));
        System.out.println("transposed " + Arrays.deepToString(transposed));
        System.out.println("transpose twice " + Arrays.deepToString(transpose(transposed)));
        System.out.println("rows " + matrix.length + " cols " + matrix[0].length + " transposed rows " + transposed.length);
        System.out.println("row sums " + Arrays.stream(matrix).map(row -> Arrays.stream(row).sum()).collect(Collectors.toList()));
        System.out.println("col sums " + Arrays.stream(transposed).map(row -> Arrays.stream(row).sum()).collect(Collectors.toList()));
        System.out.println("flat " + Arrays.stream(matrix).flatMapToInt(Arrays::stream).boxed().collect(Collectors.toList()));
        System.out.println("flat sum " + Arrays.stream(matrix).flatMapToInt(Arrays::stream).sum());
        int[] firstRow = matrix[0];
        System.out.println("first row " + Arrays.toString(firstRow) + " max " + Arrays.stream(firstRow).max());
        int[] firstColumn = Arrays.stream(matrix).mapToInt(row -> row[0]).toArray();
        System.out.println("first col " + Arrays.toString(firstColumn));

        int[][] single = {{7}};
        System.out.println("single " + Arrays.deepToString(transpose(single)));
        int[][] tall = {{1, 2}, {3, 4}, {5, 6}};
        System.out.println("tall transpose " + Arrays.deepToString(transpose(tall)));
        int[][] empty = new int[0][];
        System.out.println("empty " + Arrays.deepToString(transpose(empty)));
        int[][] emptyRow = {{}};
        System.out.println("empty row " + Arrays.deepToString(transpose(emptyRow)));
        System.out.println("grid " + IntStream.range(0, 2)
                .mapToObj(r -> IntStream.range(0, 3).map(c -> r * 3 + c).toArray())
                .map(Arrays::toString)
                .collect(Collectors.joining(" ")));
        int diagonalSum = IntStream.range(0, Math.min(matrix.length, matrix[0].length))
                .map(i -> matrix[i][i])
                .sum();
        System.out.println("diagonal " + diagonalSum);
    }
}
