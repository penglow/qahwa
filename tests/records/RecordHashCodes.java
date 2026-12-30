// The hash of a record as a fold over its component hashes, for every kind of component (JLS 8.10.3).
class RecordHashCodes {
    record Empty() { }

    record One(int a) { }

    record Two(int a, int b) { }

    record Five(int a, int b, int c, int d, int e) { }

    record Prims(boolean z, byte b, short s, char c, int i, long l, float f, double d) { }

    record Refs(String s, Integer box, Object o, long[] la, Prims inner, Empty empty) { }

    static int fold(int... values) {
        int h = 0;
        for (int v : values) {
            h = 31 * h + v;
        }
        return h;
    }

    static int hash(Prims p) {
        return fold(Boolean.hashCode(p.z()), Byte.hashCode(p.b()), Short.hashCode(p.s()), Character.hashCode(p.c()),
                Integer.hashCode(p.i()), Long.hashCode(p.l()), Float.hashCode(p.f()), Double.hashCode(p.d()));
    }

    static int hash(Refs r) {
        int h = 0;
        h = 31 * h + (r.s() == null ? 0 : r.s().hashCode());
        h = 31 * h + (r.box() == null ? 0 : r.box().hashCode());
        h = 31 * h + (r.o() == null ? 0 : r.o().hashCode());
        h = 31 * h + (r.la() == null ? 0 : r.la().hashCode());
        h = 31 * h + (r.inner() == null ? 0 : r.inner().hashCode());
        h = 31 * h + (r.empty() == null ? 0 : r.empty().hashCode());
        return h;
    }

    public static void main(String[] args) {
        System.out.println("empty " + new Empty().hashCode());
        System.out.println("one " + new One(0).hashCode() + " " + new One(5).hashCode() + " " + new One(-1).hashCode());
        System.out.println("two " + new Two(1, 2).hashCode() + " " + new Two(0, 0).hashCode() + " " + new Two(-1, 1).hashCode());
        System.out.println("five " + new Five(1, 2, 3, 4, 5).hashCode() + " " + new Five(0, 0, 0, 0, 0).hashCode());
        System.out.println("fold " + fold(1, 2, 3, 4, 5) + " " + fold(5));
        Prims p1 = new Prims(true, (byte) -5, (short) 300, 'x', 123456789, 0x123456789ABCDEFL, 1.5f, -2.25);
        Prims p2 = new Prims(false, (byte) 127, (short) -32768, Character.MAX_VALUE, Integer.MIN_VALUE,
                Long.MIN_VALUE, Float.NEGATIVE_INFINITY, Double.POSITIVE_INFINITY);
        Prims p3 = new Prims(true, Byte.MIN_VALUE, Short.MAX_VALUE, (char) 0, Integer.MAX_VALUE, -1L, -0.0f, -0.0);
        System.out.println("prims " + p1.hashCode() + " expected " + hash(p1) + " same " + (p1.hashCode() == hash(p1)));
        System.out.println("prims " + p2.hashCode() + " expected " + hash(p2) + " same " + (p2.hashCode() == hash(p2)));
        System.out.println("prims " + p3.hashCode() + " expected " + hash(p3) + " same " + (p3.hashCode() == hash(p3)));
        float[] fs = { 0.0f, -0.0f, Float.NaN, Float.intBitsToFloat(0x7fc00001), Float.MIN_VALUE, Float.MAX_VALUE };
        for (float f : fs) {
            Prims p = new Prims(false, (byte) 0, (short) 0, 'a', 0, 0L, f, 0.5);
            System.out.println("float " + f + " hash " + p.hashCode() + " ok " + (p.hashCode() == hash(p)));
        }
        double[] ds = { 0.0, -0.0, Double.NaN, Double.longBitsToDouble(0x7ff8000000000001L), Double.MIN_VALUE, Double.MAX_VALUE };
        for (double d : ds) {
            Prims p = new Prims(false, (byte) 0, (short) 0, 'a', 0, 0L, 1.0f, d);
            System.out.println("double " + d + " hash " + p.hashCode() + " ok " + (p.hashCode() == hash(p)));
        }
        String[] strings = { null, "", "a", "hello", "a longer string" };
        Integer[] boxes = { null, 0, 1, -1, Integer.MAX_VALUE, 1000 };
        Object[] objects = { null, "text", Integer.valueOf(9), Double.valueOf(1.5), new Empty(), new One(4) };
        long[] la = { 1, 2, 3 };
        Refs r1 = new Refs("hi", 42, null, la, p1, new Empty());
        Refs r2 = new Refs("hi", 42, null, la, p1, new Empty());
        Refs r3 = new Refs(null, null, null, null, null, null);
        System.out.println("refs " + r1.hashCode() + " expected " + hash(r1) + " same " + (r1.hashCode() == hash(r1)));
        System.out.println("refs equal " + (r1.hashCode() == r2.hashCode()));
        System.out.println("refs3 " + r3.hashCode() + " expected " + hash(r3) + " same " + (r3.hashCode() == hash(r3)));
        for (String s : strings) {
            Refs r = new Refs(s, null, null, null, null, null);
            System.out.println("str " + (r.hashCode() == hash(r)) + " " + r.hashCode());
        }
        for (Integer box : boxes) {
            Refs r = new Refs(null, box, null, null, null, null);
            System.out.println("box " + box + " " + (r.hashCode() == hash(r)) + " " + r.hashCode());
        }
        for (Object o : objects) {
            Refs r = new Refs(null, null, o, null, null, null);
            System.out.println("obj " + (r.hashCode() == hash(r)) + " " + r.hashCode());
        }
        int[] a1 = { 1, 2 };
        int[] a2 = { 1, 2 };
        long[] l1 = { 5 };
        long[] l2 = { 5 };
        record Arr(int[] a, long[] l) { }
        Arr arr1 = new Arr(a1, l1);
        Arr arr2 = new Arr(a2, l2);
        Arr arr3 = new Arr(a1, l1);
        System.out.println("array same refs " + (arr1.hashCode() == arr3.hashCode()));
        System.out.println("array formula " + (arr1.hashCode() == 31 * a1.hashCode() + l1.hashCode()));
        System.out.println("array formula 2 " + (arr2.hashCode() == 31 * a2.hashCode() + l2.hashCode()));
    }
}
