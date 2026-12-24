// `for` over an array works out the array once and gives each element to a new variable (JLS 14.14.2).
class ForEach {
    static int[] make() { System.out.println("make"); return new int[] { 1, 2, 3, 4, 5 }; }

    public static void main(String[] args) {
        int sum = 0;
        for (int x : make()) { if (x == 2) continue; if (x == 5) break; sum += x; x = 100; }
        System.out.println(sum);
        int[] a = { 1, 2, 3 };
        for (int x : a) { a = new int[] { 9, 9, 9 }; a[1] = 7; System.out.println(x); }
        for (long x : new int[] { 1, 2 }) System.out.println(x / 2.0);
        String s = "";
        for (String[] row : new String[][] { { "a", "b" }, { }, { "c" } }) for (final String x : row) s += x;
        System.out.println(s);
        for (char c : new char[] { 'x', 'y' }) System.out.print(c);
        for (var v : new double[] { 0.5 }) System.out.println(v);
    }
}
