// Each element type cuts a stored value to its size, and `+=` casts (JLS 15.26.2).
class ElementTypes {
    public static void main(String[] args) {
        byte[] b = new byte[2]; short[] s = new short[2]; char[] c = new char[2]; long[] l = new long[2]; float[] f = new float[2];
        boolean[] z = new boolean[2];
        for (int i = 0; i < 300; i += 7) { b[1] += i; s[1] += i * 1000; c[1] += i * 999; l[1] += i * 1e10; f[1] += i / 3.0; z[1] ^= i % 3 == 0; }
        System.out.println(b[1]);
        System.out.println(s[1]);
        System.out.println((int) c[1]);
        System.out.println(l[1]);
        System.out.println(f[1]);
        System.out.println(z[1]);
        b[0] = -1; c[0] = (char) b[0]; s[0] = (short) c[0];
        System.out.println((int) c[0] + " " + s[0] + " " + (b[0] >>> 28) + " " + (b[0]-- + --b[0]));
        c[0] = 'x'; c[0]++;
        System.out.println(c[0]);
        System.out.println(c[0] + 1);
    }
}
