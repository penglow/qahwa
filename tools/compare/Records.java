/**
 * Random records through equals, hashCode and toString, for every kind of component. Prints a sum for each method,
 * and a few fixed checks first. Arguments: the seed and the count. Array identity hashes are never printed: a record
 * with an array is checked against the hash formula and its string has the @hex part cut off.
 */
class Records {
    static long state;
    static long[] sums = new long[40];

    static long random() {
        long z = state += 0x9E3779B97F4A7C15L;
        z = (z ^ z >>> 30) * 0xBF58476D1CE4E5B9L;
        z = (z ^ z >>> 27) * 0x94D049BB133111EBL;
        return z ^ z >>> 31;
    }

    static int random(int n) {
        return (int) ((random() >>> 33) % n);
    }

    static void add(int method, long x) {
        sums[method] = sums[method] * 31 + x;
    }

    static void add(int method, boolean x) {
        add(method, x ? 1L : 0L);
    }

    static void add(int method, String s) {
        add(method, s == null ? -1L : ((long) s.length() << 32) ^ s.hashCode());
    }

    static final float[] SPECIAL_F = {
        0.0f, -0.0f, 1.0f, -1.0f, 0.1f, 1e16f, -1e16f, 1e-20f, Float.MIN_VALUE, -Float.MIN_VALUE,
        Float.MIN_NORMAL, -Float.MIN_NORMAL, Float.MAX_VALUE, Float.NEGATIVE_INFINITY, Float.POSITIVE_INFINITY,
        Float.intBitsToFloat(0x7fc00000), Float.intBitsToFloat(0x7fc00001), Float.intBitsToFloat(0xffc00000),
        3.0f, 0.5f, 5e-7f, 123.456f, 0.9999995f
    };

    static final double[] SPECIAL_D = {
        0.0, -0.0, 1.0, -1.0, 0.1, 0.2, 0.3, 1e16, -1e16, 1e-300, Double.MIN_VALUE, -Double.MIN_VALUE,
        Double.MIN_NORMAL, -Double.MIN_NORMAL, Double.MAX_VALUE, -Double.MAX_VALUE, Double.NEGATIVE_INFINITY,
        Double.POSITIVE_INFINITY, Double.longBitsToDouble(0x7ff8000000000000L), Double.longBitsToDouble(0x7ff8000000000001L),
        Double.longBitsToDouble(0xfff8000000000000L), Math.PI, 1e308, -1e308, 3.0, 0.5, 5e-7, -5e-7,
        123.456789, 0.0000005, 0.9999995, 1e20, 1e-20
    };

    static boolean bool() {
        return random(2) == 0;
    }

    static int smallInt() {
        switch (random(8)) {
            case 0: return Integer.MIN_VALUE;
            case 1: return Integer.MAX_VALUE;
            case 2: return 0;
            case 3: return -1;
            case 4: return 1;
            default: return random(2001) - 1000;
        }
    }

    static long smallLong() {
        switch (random(8)) {
            case 0: return Long.MIN_VALUE;
            case 1: return Long.MAX_VALUE;
            case 2: return 0L;
            case 3: return -1L;
            case 4: return 1L;
            case 5: return 1L << random(64);
            default: return random() >> random(64);
        }
    }

    static byte smallByte() {
        switch (random(4)) {
            case 0: return Byte.MIN_VALUE;
            case 1: return Byte.MAX_VALUE;
            default: return (byte) (random(401) - 200);
        }
    }

    static short smallShort() {
        switch (random(4)) {
            case 0: return Short.MIN_VALUE;
            case 1: return Short.MAX_VALUE;
            default: return (short) (random(4001) - 2000);
        }
    }

    static char smallChar() {
        switch (random(6)) {
            case 0: return 0;
            case 1: return Character.MAX_VALUE;
            case 2: return '\n';
            case 3: return 'a';
            default: return (char) random(65536);
        }
    }

    static float real() {
        long r = random();
        switch (random(6)) {
            case 0: return SPECIAL_F[random(SPECIAL_F.length)];
            case 1: return Float.intBitsToFloat((int) r);
            case 2: return (random(2001) - 1000) * 0.1f;
            case 3: return (r % 2000001) / 1000.0f;
            case 4: return r % 21 - 10;
            default: return (random(41) - 20) * 1e15f;
        }
    }

    static double realDouble() {
        long r = random();
        switch (random(6)) {
            case 0: return SPECIAL_D[random(SPECIAL_D.length)];
            case 1: return Double.longBitsToDouble(r);
            case 2: return (random(2001) - 1000) * 0.1;
            case 3: return (r % 2000001) / 1000.0;
            case 4: return r % 21 - 10;
            default: return (random(41) - 20) * 1e15;
        }
    }

    static String string() {
        switch (random(7)) {
            case 0: return null;
            case 1: return "";
            case 2: return "s" + random(100);
            default:
                int n = 1 + random(8);
                char[] c = new char[n];
                for (int i = 0; i < n; i++) c[i] = (char) ('a' + random(26));
                return new String(c);
        }
    }

    static final class Val {
        final int a;
        final String b;

        Val(int a, String b) {
            this.a = a;
            this.b = b;
        }

        public boolean equals(Object o) {
            return o instanceof Val v && a == v.a && (b == null ? v.b == null : b.equals(v.b));
        }

        public int hashCode() {
            return a * 31 + (b == null ? 0 : b.hashCode());
        }

        public String toString() {
            return "V" + a + ((char) 47) + b;
        }
    }

    static final class NullLover {
        public boolean equals(Object o) {
            return o == null || o instanceof NullLover;
        }

        public int hashCode() {
            return 4242;
        }

        public String toString() {
            return "NL";
        }
    }

    record Empty() {}

    record One(int a) {}

    record Two(int a, int b) {}

    record Five(int a, int b, int c, int d, int e) {}

    record Inner(boolean z, byte b, short s, char c, int i, long l, float f, double d) {}

    record Box<T>(T v) {}

    record Plain(boolean z, byte b, short s, char c, int i, long l, float f, double d,
                 String str, Integer ibox, Long lbox, Float fbox, Double dbox, Character cbox,
                 Boolean zbox, Byte bbox, Short sbox, Object obj, Inner inner, Box<Object> box) {}

    record WithArrays(int[] ai, String[] as, int[][] a2, Object[] ao, byte[] by, char[] ch, Inner[] in) {}

    record OneF(float f) {}

    record OneD(double d) {}

    record OneVal(Object o) {}

    record Accessor(int x) {
        public int x() {
            return x + 1;
        }
    }

    static Inner inner() {
        return new Inner(bool(), smallByte(), smallShort(), smallChar(), smallInt(), smallLong(), real(), realDouble());
    }

    static Object object(int depth) {
        switch (random(15)) {
            case 0: return null;
            case 1: return string();
            case 2: return Integer.valueOf(smallInt());
            case 3: return Long.valueOf(smallLong());
            case 4: return Float.valueOf(real());
            case 5: return Double.valueOf(realDouble());
            case 6: return Character.valueOf(smallChar());
            case 7: return Boolean.valueOf(bool());
            case 8: return Byte.valueOf(smallByte());
            case 9: return Short.valueOf(smallShort());
            case 10: return new Val(smallInt(), string());
            case 11: return inner();
            case 12: return new Empty();
            case 13: return new One(smallInt());
            default: return depth > 0 ? new Box<Object>(objectSimple()) : "deep";
        }
    }

    static Object objectSimple() {
        switch (random(6)) {
            case 0: return null;
            case 1: return string();
            case 2: return Integer.valueOf(smallInt());
            case 3: return new Val(smallInt(), string());
            case 4: return inner();
            default: return new One(smallInt());
        }
    }

    static Integer ibox() {
        return random(4) == 0 ? null : Integer.valueOf(smallInt());
    }

    static Long lbox() {
        return random(4) == 0 ? null : Long.valueOf(smallLong());
    }

    static Float fbox() {
        return random(4) == 0 ? null : Float.valueOf(real());
    }

    static Double dbox() {
        return random(4) == 0 ? null : Double.valueOf(realDouble());
    }

    static Character cbox() {
        return random(4) == 0 ? null : Character.valueOf(smallChar());
    }

    static Boolean zbox() {
        return random(4) == 0 ? null : Boolean.valueOf(bool());
    }

    static Byte bbox() {
        return random(4) == 0 ? null : Byte.valueOf(smallByte());
    }

    static Short sbox() {
        return random(4) == 0 ? null : Short.valueOf(smallShort());
    }

    static Plain randomPlain() {
        return new Plain(bool(), smallByte(), smallShort(), smallChar(), smallInt(), smallLong(), real(), realDouble(),
                string(), ibox(), lbox(), fbox(), dbox(), cbox(), zbox(), bbox(), sbox(), object(1), inner(),
                new Box<Object>(objectSimple()));
    }

    static Plain copy(Plain p) {
        return new Plain(p.z(), p.b(), p.s(), p.c(), p.i(), p.l(), p.f(), p.d(), p.str(), p.ibox(), p.lbox(),
                p.fbox(), p.dbox(), p.cbox(), p.zbox(), p.bbox(), p.sbox(), p.obj(), p.inner(), p.box());
    }

    static int[] ints() {
        int[] a = new int[random(5)];
        for (int i = 0; i < a.length; i++) a[i] = smallInt();
        return a;
    }

    static String[] strings() {
        String[] a = new String[random(5)];
        for (int i = 0; i < a.length; i++) a[i] = string();
        return a;
    }

    static int[][] ints2() {
        int[][] a = new int[random(4)][];
        for (int i = 0; i < a.length; i++) a[i] = random(4) == 0 ? null : ints();
        return a;
    }

    static Object[] objects() {
        Object[] a = new Object[random(5)];
        for (int i = 0; i < a.length; i++) a[i] = objectSimple();
        return a;
    }

    static byte[] bytes() {
        byte[] a = new byte[random(5)];
        for (int i = 0; i < a.length; i++) a[i] = smallByte();
        return a;
    }

    static char[] chars() {
        char[] a = new char[random(5)];
        for (int i = 0; i < a.length; i++) a[i] = smallChar();
        return a;
    }

    static Inner[] inners() {
        Inner[] a = new Inner[random(4)];
        for (int i = 0; i < a.length; i++) a[i] = random(5) == 0 ? null : inner();
        return a;
    }

    static int[] copy(int[] a) {
        if (a == null) return null;
        int[] b = new int[a.length];
        for (int i = 0; i < a.length; i++) b[i] = a[i];
        return b;
    }

    static String[] copy(String[] a) {
        if (a == null) return null;
        String[] b = new String[a.length];
        for (int i = 0; i < a.length; i++) b[i] = a[i];
        return b;
    }

    static int[][] copy(int[][] a) {
        if (a == null) return null;
        int[][] b = new int[a.length][];
        for (int i = 0; i < a.length; i++) b[i] = copy(a[i]);
        return b;
    }

    static Object[] copy(Object[] a) {
        if (a == null) return null;
        Object[] b = new Object[a.length];
        for (int i = 0; i < a.length; i++) b[i] = a[i];
        return b;
    }

    static byte[] copy(byte[] a) {
        if (a == null) return null;
        byte[] b = new byte[a.length];
        for (int i = 0; i < a.length; i++) b[i] = a[i];
        return b;
    }

    static char[] copy(char[] a) {
        if (a == null) return null;
        char[] b = new char[a.length];
        for (int i = 0; i < a.length; i++) b[i] = a[i];
        return b;
    }

    static Inner[] copy(Inner[] a) {
        if (a == null) return null;
        Inner[] b = new Inner[a.length];
        for (int i = 0; i < a.length; i++) b[i] = a[i];
        return b;
    }

    static boolean isHex(char c) {
        return c >= '0' && c <= '9' || c >= 'a' && c <= 'f';
    }

    static String mask(String s) {
        StringBuilder out = new StringBuilder();
        int i = 0;
        while (i < s.length()) {
            char c = s.charAt(i++);
            if (c == '@' && i < s.length() && isHex(s.charAt(i))) {
                out.append('@');
                while (i < s.length() && isHex(s.charAt(i))) i++;
            } else {
                out.append(c);
            }
        }
        return out.toString();
    }

    static int hashOf(Object v) {
        return v == null ? 0 : v.hashCode();
    }

    static int expected(Inner r) {
        int h = 0;
        h = 31 * h + Boolean.hashCode(r.z());
        h = 31 * h + Byte.hashCode(r.b());
        h = 31 * h + Short.hashCode(r.s());
        h = 31 * h + Character.hashCode(r.c());
        h = 31 * h + Integer.hashCode(r.i());
        h = 31 * h + Long.hashCode(r.l());
        h = 31 * h + Float.hashCode(r.f());
        h = 31 * h + Double.hashCode(r.d());
        return h;
    }

    static int expected(Plain r) {
        int h = 0;
        h = 31 * h + Boolean.hashCode(r.z());
        h = 31 * h + Byte.hashCode(r.b());
        h = 31 * h + Short.hashCode(r.s());
        h = 31 * h + Character.hashCode(r.c());
        h = 31 * h + Integer.hashCode(r.i());
        h = 31 * h + Long.hashCode(r.l());
        h = 31 * h + Float.hashCode(r.f());
        h = 31 * h + Double.hashCode(r.d());
        h = 31 * h + hashOf(r.str());
        h = 31 * h + hashOf(r.ibox());
        h = 31 * h + hashOf(r.lbox());
        h = 31 * h + hashOf(r.fbox());
        h = 31 * h + hashOf(r.dbox());
        h = 31 * h + hashOf(r.cbox());
        h = 31 * h + hashOf(r.zbox());
        h = 31 * h + hashOf(r.bbox());
        h = 31 * h + hashOf(r.sbox());
        h = 31 * h + hashOf(r.obj());
        h = 31 * h + hashOf(r.inner());
        h = 31 * h + hashOf(r.box());
        return h;
    }

    static int expected(WithArrays r) {
        int h = 0;
        h = 31 * h + hashOf(r.ai());
        h = 31 * h + hashOf(r.as());
        h = 31 * h + hashOf(r.a2());
        h = 31 * h + hashOf(r.ao());
        h = 31 * h + hashOf(r.by());
        h = 31 * h + hashOf(r.ch());
        h = 31 * h + hashOf(r.in());
        return h;
    }

    static void fixed() {
        System.out.println("empty: " + new Empty().hashCode() + " " + new Empty() + " " + new Empty().equals(new Empty()));
        System.out.println("one: " + new One(5).hashCode());
        System.out.println("two: " + new Two(1, 2).hashCode());
        System.out.println("five: " + new Five(1, 2, 3, 4, 5).hashCode());
        System.out.println("bool: " + new Plain(true, (byte) 1, (short) 2, 'c', 4, 5L, 6f, 7.0, "s", 8, 9L, 10f, 11.0,
                'd', false, (byte) 12, (short) 13, null, null, null).hashCode());
        System.out.println("accessor: " + new Accessor(7) + " " + new Accessor(7).hashCode() + " "
                + new Accessor(7).equals(new Accessor(7)) + " " + new Accessor(7).x());
        System.out.println("null equals null: " + new OneVal(new NullLover()).equals(new OneVal(null)) + " "
                + new OneVal(null).equals(new OneVal(new NullLover())));
        System.out.println("float: " + new OneF(Float.NaN).hashCode() + " " + new OneF(-0.0f) + " "
                + new OneF(Float.NaN).equals(new OneF(Float.intBitsToFloat(0x7fc00001)))
                + " " + new OneF(0.0f).equals(new OneF(-0.0f)));
        System.out.println("double: " + new OneD(Double.NaN).hashCode() + " " + new OneD(-0.0) + " "
                + new OneD(Double.NaN).equals(new OneD(Double.longBitsToDouble(0x7ff8000000000001L)))
                + " " + new OneD(0.0).equals(new OneD(-0.0)));
        int[] a = { 1, 2, 3 };
        WithArrays w = new WithArrays(a, null, null, null, null, null, null);
        System.out.println("array hash: " + (w.hashCode() == expected(w)) + " tostring: "
                + mask(w.toString()) + " same: " + w.equals(new WithArrays(a, null, null, null, null, null, null))
                + " clone: " + w.equals(new WithArrays(copy(a), null, null, null, null, null, null)));
    }

    static void basics() {
        int a = smallInt();
        int b = smallInt();
        int c = smallInt();
        int d = smallInt();
        int e = smallInt();
        Empty empty = new Empty();
        One one = new One(a);
        Two two = new Two(a, b);
        Five five = new Five(a, b, c, d, e);
        add(0, empty.hashCode() == 0);
        add(0, one.hashCode() == Integer.hashCode(a));
        add(0, two.hashCode() == 31 * a + b);
        int h = 0;
        for (int v : new int[] { a, b, c, d, e }) h = 31 * h + v;
        add(0, five.hashCode() == h);
        add(1, empty.hashCode());
        add(1, one.hashCode());
        add(1, two.hashCode());
        add(1, five.hashCode());
        add(2, empty.toString());
        add(2, one.toString());
        add(2, two.toString());
        add(2, five.toString());
        add(3, empty.equals(new Empty()));
        add(3, one.equals(new One(a)));
        add(3, one.equals(new One(a + 1)));
        add(3, two.equals(new Two(a, b)));
        add(3, five.equals(new Five(a, b, c, d, e)));
        add(3, five.equals(null));
    }

    static void plain() {
        Plain p = randomPlain();
        Plain c = copy(p);
        Plain q = randomPlain();
        add(4, p.hashCode() == expected(p));
        add(5, p.hashCode());
        add(6, p.toString());
        add(7, p.equals(p));
        add(7, p.equals(c));
        add(7, p.equals(q));
        add(7, p.equals(null));
        add(7, p.equals(new Empty()));
        add(7, p.equals(new One(p.i())));
        add(8, p.inner().hashCode() == expected(p.inner()));
        add(8, p.inner().toString());
        add(8, p.inner().equals(inner()));
        add(9, p.box().hashCode() == hashOf(p.box().v()));
        add(9, p.box().toString());
        if (p.obj() instanceof Val v) {
            add(10, v.equals(new Val(v.a, v.b)));
            add(10, v.hashCode());
            add(10, v.toString());
        }
        if (p.obj() instanceof Inner in) {
            add(11, in.equals(inner()));
            add(11, in.hashCode() == expected(in));
        }
        if (p.obj() != null && p.str() != null) {
            add(12, p.obj().toString());
        }
    }

    static void special() {
        float f = real();
        double d = realDouble();
        add(13, new OneF(f).hashCode() == Float.hashCode(f));
        add(13, new OneF(f).toString());
        add(13, new OneF(f).equals(new OneF(f)));
        add(14, new OneD(d).hashCode() == Double.hashCode(d));
        add(14, new OneD(d).toString());
        add(14, new OneD(d).equals(new OneD(d)));
        Float fb = fbox();
        Double db = dbox();
        add(15, new OneVal(fb).hashCode() == hashOf(fb));
        add(15, new OneVal(db).hashCode() == hashOf(db));
        add(15, new OneVal(fb).toString());
        add(15, new OneVal(db).toString());
        add(15, new OneVal(Float.valueOf(f)).equals(new OneVal(Float.valueOf(f))));
        add(15, new OneVal(Double.valueOf(d)).equals(new OneVal(Double.valueOf(d))));
        Integer ib = ibox();
        Long lb = lbox();
        add(16, new OneVal(ib).equals(new OneVal(ib == null ? null : Integer.valueOf(ib))));
        add(16, new OneVal(lb).equals(new OneVal(lb == null ? null : Long.valueOf(lb))));
        String s = string();
        add(17, new Box<String>(s).equals(new Box<Object>(s)));
        add(17, new Box<String>(s).hashCode() == hashOf(s));
        add(17, new Box<String>(s).toString());
        Object v = object(1);
        add(18, new Box<Object>(v).toString());
        add(18, new Box<Object>(v).equals(new Box<Object>(v)));
    }

    static void arrays() {
        WithArrays w = new WithArrays(ints(), strings(), ints2(), objects(), bytes(), chars(), inners());
        WithArrays share = new WithArrays(w.ai(), w.as(), w.a2(), w.ao(), w.by(), w.ch(), w.in());
        boolean allNull = w.ai() == null && w.as() == null && w.a2() == null && w.ao() == null && w.by() == null
                && w.ch() == null && w.in() == null;
        WithArrays clone = new WithArrays(copy(w.ai()), copy(w.as()), copy(w.a2()), copy(w.ao()), copy(w.by()), copy(w.ch()), copy(w.in()));
        add(19, w.hashCode() == expected(w));
        add(20, mask(w.toString()));
        add(20, mask(w.toString()).equals(mask(clone.toString())));
        add(21, w.equals(w));
        add(21, w.equals(share));
        add(21, w.equals(clone) == allNull);
        add(22, w.equals(null));
        add(22, w.toString().startsWith("WithArrays[ai="));
        add(23, w.ai() != null);
        add(23, w.as() != null);
        add(24, w.toString().contains("@") && mask(w.toString()).contains("@"));
    }

    public static void main(String[] args) {
        state = Long.parseLong(args[0]);
        int count = Integer.parseInt(args[1]);
        fixed();
        for (int i = 1; i <= count; i++) {
            switch (i % 4) {
                case 0: basics(); break;
                case 1: plain(); break;
                case 2: special(); break;
                default: arrays(); break;
            }
            if (i % 50000 == 0 || i == count) {
                System.out.println("after " + i);
                for (int j = 0; j < sums.length; j++) System.out.println(j + " " + sums[j]);
            }
        }
    }
}
