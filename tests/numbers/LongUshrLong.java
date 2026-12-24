class LongUshrLong {
    static {
        System.out.println(LongUshrLong.f);
    }

    static final long f = -4764L >>> 23L;

    public static void main(String[] a) {
        System.out.println(f);
        long x = -4764L;
        long n = 23L;
        System.out.println(x >>> n);
    }
}
