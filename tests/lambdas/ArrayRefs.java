import java.util.function.*;

/** JLS 15.13.1: array constructor references and array clone references. */
class ArrayRefs {
    public static void main(String[] args) {
        IntFunction<int[]> ints = int[]::new;
        int[] a = ints.apply(3);
        a[1] = 7;
        System.out.println(a.length + " " + a[0] + " " + a[1]);
        IntFunction<String[]> strs = String[]::new;
        System.out.println(strs.apply(2).length + " " + strs.apply(0).length);
        Function<Integer, String[][]> grid = String[][]::new;
        String[][] g = grid.apply(2);
        System.out.println(g.length + " " + (g[0] == null));
        Function<Integer, int[][]> grid2 = int[][]::new;
        int[][] m = grid2.apply(3);
        System.out.println(m.length + " " + (m[1] == null));
        BiFunction<Integer, Integer, int[][]> matrix = (r, c) -> new int[r][c];
        System.out.println(matrix.apply(2, 3)[1].length);
        Function<Integer, int[]> boxed = int[]::new;
        System.out.println(boxed.apply(4).length);
        IntFunction<long[]> longs = long[]::new;
        System.out.println(longs.apply(2).length);
        IntFunction<Object[]> objs = Object[]::new;
        System.out.println(objs.apply(1).length);
        Function<int[], int[]> cloneInts = int[]::clone;
        int[] src = {1, 2, 3};
        int[] copy = cloneInts.apply(src);
        copy[0] = 99;
        System.out.println(src[0] + " " + copy[0] + " " + copy.length);
        Function<String[], String[]> cloneStrs = String[]::clone;
        String[] ss = {"a", "b"};
        String[] sc = cloneStrs.apply(ss);
        sc[1] = "z";
        System.out.println(ss[1] + " " + sc[1]);
        Function<String[][], String[][]> cloneGrid = String[][]::clone;
        String[][] gg = {{"x"}};
        String[][] gc = cloneGrid.apply(gg);
        gc[0][0] = "changed";
        System.out.println(gg[0][0] + " " + gc[0][0] + " " + (gg[0] == gc[0]));
        Function<String[], Object[]> cloneToObj = String[]::clone;
        System.out.println(cloneToObj.apply(ss).length);
        IntFunction<Object> arrObj = n -> new int[n];
        System.out.println(arrObj.apply(2).getClass().getSimpleName());
        try {
            int[] bad = ints.apply(-1);
            System.out.println("unexpected " + bad.length);
        } catch (NegativeArraySizeException e) {
            System.out.println("neg int " + e.getClass().getSimpleName());
        }
        try {
            String[][] bad = grid.apply(-2);
            System.out.println("unexpected " + bad.length);
        } catch (NegativeArraySizeException e) {
            System.out.println("neg grid");
        }
        try {
            int[] bad = boxed.apply(-3);
            System.out.println("unexpected " + bad.length);
        } catch (NegativeArraySizeException e) {
            System.out.println("neg boxed");
        }
        try {
            int[] bad = ((IntFunction<int[]>) n -> new int[n]).apply(-1);
            System.out.println("unexpected " + bad.length);
        } catch (NegativeArraySizeException e) {
            System.out.println("neg lambda");
        }
        try {
            cloneInts.apply(null);
        } catch (NullPointerException e) {
            System.out.println("npe clone");
        }
        try {
            matrix.apply(2, -1);
        } catch (NegativeArraySizeException e) {
            System.out.println("neg second dim");
        }
    }
}
