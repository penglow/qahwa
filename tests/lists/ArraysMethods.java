import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

/** The common methods of `Arrays` and `Objects`. */
class ArraysMethods {
    public static void main(String[] args) {
        int[] a = {5, 3, 9, -1, 3};
        System.out.println(Arrays.toString(a) + " " + Arrays.hashCode(a));
        int[] b = Arrays.copyOf(a, 7), c = Arrays.copyOfRange(a, 1, 3);
        Arrays.sort(a);
        System.out.println(Arrays.toString(a) + Arrays.toString(b) + Arrays.toString(c) + Arrays.binarySearch(a, 5) + Arrays.binarySearch(a, 4));
        Arrays.fill(b, 1);
        Arrays.fill(b, 2, 4, 0);
        System.out.println(Arrays.toString(b) + Arrays.equals(a, a.clone()) + Arrays.equals(a, b));
        String[] s = {"pear", "fig", "apple"};
        Arrays.sort(s);
        System.out.println(Arrays.toString(s) + Arrays.asList(s) + Arrays.copyOf(s, 2).length);
        Arrays.sort(s, new Comparator<String>() { public int compare(String x, String y) { return x.length() - y.length(); } });
        System.out.println(String.join(",", s) + " " + Arrays.toString((int[]) null) + " " + Arrays.toString(new double[] {1, 2.5}) + Arrays.toString(new char[] {'a'}) + Arrays.toString(new boolean[2]) + Arrays.toString(new long[] {4}));
        int[][] grid = {{1, 2}, {3}};
        System.out.println(Arrays.deepToString(grid) + Arrays.deepEquals(grid, new int[][] {{1, 2}, {3}}) + Arrays.deepHashCode(grid));
        List<String> view = Arrays.asList(s);
        view.set(0, "changed");
        System.out.println(s[0] + view.size() + view.contains("pear"));
        Integer[] boxed = {3, 1, 2};
        Arrays.sort(boxed, java.util.Collections.reverseOrder());
        System.out.println(Arrays.toString(boxed));
        double[] d = {0.5, -0.0, 0.0, Double.NaN, -3};
        Arrays.sort(d);
        System.out.println(Arrays.toString(d));
        int[] part = {9, 8, 7, 6, 5};
        Arrays.sort(part, 1, 4);
        System.out.println(Arrays.toString(part));
        System.out.println(Objects.equals(null, null) + " " + Objects.equals("a", null) + " " + Objects.hash(1, "a", null) + " " + Objects.hashCode(null) + " " + Objects.toString(null) + " " + Objects.toString(null, "none") + " " + Objects.requireNonNull("r") + Objects.isNull(s) + Objects.nonNull(s) + Objects.requireNonNullElse(null, "else"));
    }
}
