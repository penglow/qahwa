/** JLS 5.1.7: small values are the same object each time; larger ones are not. */
class SharedValues {
    static Integer box(int x) { return x; }

    public static void main(String[] args) {
        for (int i : new int[] {-129, -128, -1, 0, 127, 128}) {
            Integer a = i, b = i;
            System.out.println(i + " " + (a == b) + " " + a.equals(b) + " " + (box(i) == a) + " " + (Integer.valueOf(i) == a));
        }
        for (long i = 126; i < 130; i++) {
            Long a = i, b = i;
            Short c = (short) i, d = (short) i;
            Character e = (char) i, f = (char) i;
            System.out.println(i + " " + (a == b) + " " + (c == d) + " " + (e == f));
        }
        Byte p = -128, q = -128;
        Boolean t = true, u = 1 < 2;
        System.out.println((p == q) + " " + (t == u) + " " + (t == Boolean.TRUE) + " " + (Boolean.FALSE == Boolean.valueOf("x")));
        Double x = 1.0, y = 1.0;
        Float v = 0f, w = 0f;
        System.out.println((x == y) + " " + x.equals(y) + " " + (v == w) + " " + v.equals(w));
        Integer big = 1000;
        Integer same = big;
        System.out.println((big == same) + " " + (big == 1000) + " " + (1000 == big) + " " + (big == 1000L) + " " + (big == 1000.0));
    }
}
