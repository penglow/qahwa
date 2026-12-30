public class RecordManyComponents {
    record Many(
        int c0, int c1, int c2, int c3, int c4, int c5, int c6, int c7,
        long c8, double c9, String c10, boolean c11, byte c12, short c13, char c14, float c15,
        Object c16, Object c17, Object c18, Object c19, int c20, int c21, int c22, int c23
    ) {
        Many {
            if (c0 < 0) throw new IllegalArgumentException("c0");
        }
    }

    public static void main(String[] args) {
        Many m1 = new Many(
            1, 2, 3, 4, 5, 6, 7, 8,
            9L, 10.5, "eleven", true, (byte) 12, (short) 13, 'Z', 15.25f,
            "s16", null, 18, "s19", 20, 21, 22, 23
        );
        Many m2 = new Many(
            1, 2, 3, 4, 5, 6, 7, 8,
            9L, 10.5, "eleven", true, (byte) 12, (short) 13, 'Z', 15.25f,
            "s16", null, 18, "s19", 20, 21, 22, 23
        );
        Many m3 = new Many(
            1, 2, 3, 4, 5, 6, 7, 8,
            9L, 10.5, "eleven", true, (byte) 12, (short) 13, 'Z', 15.25f,
            "s16", null, 18, "s19", 20, 21, 22, 99
        );
        System.out.println("eq12=" + m1.equals(m2));
        System.out.println("eq13=" + m1.equals(m3));
        System.out.println("h1=" + m1.hashCode() + " h2=" + m2.hashCode() + " h3=" + m3.hashCode());
        System.out.println("c14=" + m1.c14() + " c15=" + m1.c15() + " c23=" + m1.c23());
        int sum = switch (m1) {
            case Many(int a0, int a1, var a2, var a3, var a4, var a5, var a6, var a7,
                      long a8, double a9, String a10, boolean a11, byte a12, short a13, char a14, float a15,
                      var a16, var a17, var a18, var a19, int a20, int a21, int a22, int a23)
                -> a0 + a7 + (int) a8 + a10.length() + a14 + a23;
        };
        System.out.println("sum=" + sum);
        try {
            new Many(-1, 0, 0, 0, 0, 0, 0, 0, 0, 0, "", false, (byte) 0, (short) 0, 'a', 0, null, null, null, null, 0, 0, 0, 0);
        } catch (IllegalArgumentException e) {
            System.out.println("bad=" + e.getMessage());
        }
    }
}
