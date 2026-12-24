// `+` with every type, from left to right (JLS 15.18.1).
class Joining {
    static String nothing;
    static class P { public String toString() { return "P!"; } }
    static class N { public String toString() { return null; } }

    public static void main(String[] args) {
        int i = -5; long l = 1L << 40; char c = 'c'; boolean z = true; float f = 1.1f; double d = 1e21; byte b = -1; short s = 7;
        System.out.println("" + i + l + c + z + f + d + b + s);
        System.out.println(1 + 2 + "x" + 1 + 2);
        System.out.println('a' + 'b' + "x" + 'a' + 'b');
        System.out.println("null: " + null + nothing + new P() + new N());
        System.out.println(c + 1 + "" + (char) (c + 1));
        String t = "t";
        t += 1;
        t += 'c';
        t += 2.0;
        t += null;
        t += new P();
        System.out.println(t);
        Object o = "o";
        o += "p";
        System.out.println(o);
        char[] x = { 'h', 'i' };
        System.out.println(x);
        System.out.println(-0.0 + "" + 0f / 0 + 1 / 0.0);
    }
}
