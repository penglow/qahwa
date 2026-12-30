public class RecordPrimitivesAndNaN {
    record All(byte b, short s, char c, int i, long l, float f, double d, boolean z, Object o) {}
    record Floats(float f, double d) {}

    public static void main(String[] args) {
        All a1 = new All((byte) -1, (short) -2, 'A', 3, 4L, 0.0f, 0.0d, true, "x");
        All a2 = new All((byte) -1, (short) -2, 'A', 3, 4L, -0.0f, -0.0d, true, "x");
        System.out.println("eq0=" + a1.equals(a2));
        System.out.println("h1=" + a1.hashCode() + " h2=" + a2.hashCode());
        System.out.println("ts1=" + a1);
        System.out.println("ts2=" + a2);

        float fnan1 = Float.NaN;
        float fnan2 = Float.intBitsToFloat(0x7fc00001);
        double dnan1 = Double.NaN;
        double dnan2 = Double.longBitsToDouble(0x7ff8000000000001L);
        Floats n1 = new Floats(fnan1, dnan1);
        Floats n2 = new Floats(fnan2, dnan2);
        System.out.println("nanEq=" + n1.equals(n2));
        System.out.println("nanHashEq=" + (n1.hashCode() == n2.hashCode()));
        System.out.println("nanHash=" + n1.hashCode() + "," + n2.hashCode());
        System.out.println("nanTs=" + n1);

        Floats inf1 = new Floats(Float.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY);
        Floats inf2 = new Floats(Float.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY);
        System.out.println("infEq=" + inf1.equals(inf2) + " h=" + inf1.hashCode() + " ts=" + inf1);

        All min = new All(Byte.MIN_VALUE, Short.MIN_VALUE, '\u0000', Integer.MIN_VALUE, Long.MIN_VALUE, Float.MIN_VALUE, Double.MIN_VALUE, false, null);
        System.out.println("minH=" + min.hashCode() + " minEq=" + min.equals(min) + " minNull=" + min.equals(null) + " minStr=" + min.equals("x"));
        System.out.println("minTs=" + min.b() + "," + min.s() + "," + (int) min.c() + "," + min.i() + "," + min.l() + "," + min.f() + "," + min.d() + "," + min.z() + "," + min.o());

        All max = new All(Byte.MAX_VALUE, Short.MAX_VALUE, '\uffff', Integer.MAX_VALUE, Long.MAX_VALUE, Float.MAX_VALUE, Double.MAX_VALUE, true, 123);
        System.out.println("maxH=" + max.hashCode() + " maxTs=" + max);
    }
}
