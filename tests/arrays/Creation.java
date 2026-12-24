// Default values, sizes in every dimension, and the order in which sizes are worked out (JLS 15.10).
class Creation {
    static int say(int n) { System.out.println("size " + n); return n; }

    public static void main(String[] args) {
        int[] a = new int[3];
        double[] d = new double[2];
        String[] s = new String[1];
        boolean[] z = new boolean[1];
        char[] c = new char[1];
        System.out.println(a[2] + d[1] + s[0] + z[0] + (int) c[0]);
        int[][] g = new int[say(2)][say(3)];
        System.out.println(g.length + " " + g[1].length + " " + (g[0] == g[1]));
        long[][][] h = new long[2][3][];
        System.out.println(h[1].length + " " + h[1][2]);
        int[] shape[] = { { 1 }, { }, { 2, 3, }, null };
        System.out.println(shape.length + " " + shape[2][1] + " " + shape[1].length + " " + shape[3]);
        byte[] b = { 1, 'a', (byte) 200 };
        System.out.println(b[0] + b[1] + b[2]);
        float[] f = { 1, 'a', 2L };
        System.out.println(f[0] + f[1] + f[2]);
        Object[] o = { "x", new int[] { 4 }, new String[] { "y" } };
        System.out.println(((int[]) o[1])[0] + ((String[]) o[2])[0]);
        System.out.println(new int[] { 5, 6, 7 }[1]);
        Object deep = new int[0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0][0];
        System.out.println(((Object[]) deep).length);
        System.out.println(new int[0][Integer.MAX_VALUE].length + new int[2][0][Integer.MAX_VALUE][1].length);
    }
}
