package java.lang;

public final class Math {
    private Math() { }
    public static final double E = 2.718281828459045;
    public static final double PI = 3.141592653589793;
    public static final double TAU = 6.283185307179586;
    public static double abs(double a) {
        return Mem.abs(a);
    }
    public static float abs(float a) {
        return Mem.abs(a);
    }
    public static int abs(int a) {
        return a < 0 ? -a : a;
    }
    public static long abs(long a) {
        return a < 0 ? -a : a;
    }
    public static int absExact(int a) {
        if (a == Integer.MIN_VALUE) Fail.arithmetic("Overflow to represent absolute value of Integer.MIN_VALUE");
        return abs(a);
    }
    public static long absExact(long a) {
        if (a == Long.MIN_VALUE) Fail.arithmetic("Overflow to represent absolute value of Long.MIN_VALUE");
        return abs(a);
    }
    public static double acos(double a) {
        return Sun.acos(a);
    }
    public static int addExact(int a, int b) {
        return toIntExact((long) a + b);
    }
    public static long addExact(long a, long b) {
        long r = a + b;
        if (((a ^ r) & (b ^ r)) < 0) Fail.arithmetic("long overflow");
        return r;
    }
    public static double asin(double a) {
        return Sun.asin(a);
    }
    public static double atan(double a) {
        return Sun.atan(a);
    }
    public static double atan2(double a, double b) {
        return Sun.atan2(a, b);
    }
    public static double cbrt(double a) {
        return Sun.cbrt(a);
    }
    public static double ceil(double a) {
        return Mem.ceil(a);
    }
    public static int ceilDiv(int a, int b) {
        int q = a / b;
        return (a ^ b) >= 0 && q * b != a ? q + 1 : q;
    }
    public static long ceilDiv(long a, int b) {
        return ceilDiv(a, (long) b);
    }
    public static long ceilDiv(long a, long b) {
        long q = a / b;
        return (a ^ b) >= 0 && q * b != a ? q + 1 : q;
    }
    public static int ceilMod(int a, int b) {
        return a - ceilDiv(a, b) * b;
    }
    public static int ceilMod(long a, int b) {
        return (int) ceilMod(a, (long) b);
    }
    public static long ceilMod(long a, long b) {
        return a - ceilDiv(a, b) * b;
    }
    public static double clamp(double a, double b, double c) {
        if (!(b < c)) limits(b, c);
        return min(c, max(a, b));
    }
    public static float clamp(float a, float b, float c) {
        if (!(b < c)) limits(b, c);
        return min(c, max(a, b));
    }
    public static int clamp(long a, int b, int c) {
        return (int) clamp(a, (long) b, (long) c);
    }
    public static long clamp(long a, long b, long c) {
        if (b > c) Fail.argument(b + " > " + c);
        return a < b ? b : a > c ? c : a;
    }
    public static double copySign(double a, double b) {
        return Mem.real(Mem.bits(a) & Long.MAX_VALUE | Mem.bits(b) & Long.MIN_VALUE);
    }
    public static float copySign(float a, float b) {
        return Mem.real(Mem.bits(a) & Integer.MAX_VALUE | Mem.bits(b) & Integer.MIN_VALUE);
    }
    public static double cos(double a) {
        return Sun.cos(a);
    }
    public static double cosh(double a) {
        return Sun.cosh(a);
    }
    public static int decrementExact(int a) {
        return toIntExact((long) a - 1);
    }
    public static long decrementExact(long a) {
        return subtractExact(a, 1L);
    }
    public static int divideExact(int a, int b) {
        if (a == Integer.MIN_VALUE && b == -1) Fail.arithmetic("integer overflow");
        return a / b;
    }
    public static long divideExact(long a, long b) {
        if (a == Long.MIN_VALUE && b == -1) Fail.arithmetic("long overflow");
        return a / b;
    }
    public static double exp(double a) {
        return Sun.exp(a);
    }
    public static double expm1(double a) {
        return Sun.expm1(a);
    }
    public static double floor(double a) {
        return Mem.floor(a);
    }
    public static int floorDiv(int a, int b) {
        int q = a / b;
        return (a ^ b) < 0 && q * b != a ? q - 1 : q;
    }
    public static long floorDiv(long a, int b) {
        return floorDiv(a, (long) b);
    }
    public static long floorDiv(long a, long b) {
        long q = a / b;
        return (a ^ b) < 0 && q * b != a ? q - 1 : q;
    }
    public static int floorMod(int a, int b) {
        int r = a % b;
        return (r ^ b) < 0 && r != 0 ? r + b : r;
    }
    public static int floorMod(long a, int b) {
        return (int) floorMod(a, (long) b);
    }
    public static long floorMod(long a, long b) {
        long r = a % b;
        return (r ^ b) < 0 && r != 0 ? r + b : r;
    }
    public static double fma(double a, double b, double c) {
        return Real.fma(a, b, c);
    }
    public static float fma(float a, float b, float c) {
        return Real.fma(a, b, c);
    }
    public static int getExponent(double a) {
        return ((int) (Mem.bits(a) >>> 52) & 0x7FF) - 1023;
    }
    public static int getExponent(float a) {
        return (Mem.bits(a) >>> 23 & 0xFF) - 127;
    }
    public static double hypot(double a, double b) {
        return Sun.hypot(a, b);
    }
    public static int incrementExact(int a) {
        return toIntExact((long) a + 1);
    }
    public static long incrementExact(long a) {
        return addExact(a, 1L);
    }
    public static double log(double a) {
        return Sun.log(a);
    }
    public static double log10(double a) {
        return Sun.log10(a);
    }
    public static double log1p(double a) {
        return Sun.log1p(a);
    }
    public static double max(double a, double b) {
        return Mem.max(a, b);
    }
    public static float max(float a, float b) {
        return Mem.max(a, b);
    }
    public static int max(int a, int b) {
        return a > b ? a : b;
    }
    public static long max(long a, long b) {
        return a > b ? a : b;
    }
    public static double min(double a, double b) {
        return Mem.min(a, b);
    }
    public static float min(float a, float b) {
        return Mem.min(a, b);
    }
    public static int min(int a, int b) {
        return a < b ? a : b;
    }
    public static long min(long a, long b) {
        return a < b ? a : b;
    }
    public static int multiplyExact(int a, int b) {
        return toIntExact((long) a * b);
    }
    public static long multiplyExact(long a, int b) {
        return multiplyExact(a, (long) b);
    }
    public static long multiplyExact(long a, long b) {
        long r = a * b;
        if (multiplyHigh(a, b) != r >> 63) Fail.arithmetic("long overflow");
        return r;
    }
    public static long multiplyFull(int a, int b) {
        return (long) a * b;
    }
    public static long multiplyHigh(long a, long b) {
        return Numbers.upper(a, b) - (a >> 63 & b) - (b >> 63 & a);
    }
    public static int negateExact(int a) {
        return toIntExact(-(long) a);
    }
    public static long negateExact(long a) {
        return subtractExact(0L, a);
    }
    public static double nextDown(double a) {
        return -nextUp(-a);
    }
    public static float nextDown(float a) {
        return -nextUp(-a);
    }
    public static double nextUp(double a) {
        return a < 1.0 / 0.0 ? Mem.real(Mem.bits(a + 0.0) + (a >= 0 ? 1 : -1)) : a;
    }
    public static float nextUp(float a) {
        return a < 1f / 0f ? Mem.real(Mem.bits(a + 0f) + (a >= 0 ? 1 : -1)) : a;
    }
    public static double pow(double a, double b) {
        return Sun.pow(a, b);
    }
    public static double random() {
        return Collections.shared().nextDouble();
    }
    public static double rint(double a) {
        return Mem.nearest(a);
    }
    public static long round(double a) {
        double r = Mem.floor(a);
        return (long) (a - r >= 0.5 ? r + 1 : r);
    }
    public static int round(float a) {
        return (int) Mem.floor(a + 0.5);
    }
    public static double scalb(double a, int b) {
        return Real.scale(a, b);
    }
    public static float scalb(float a, int b) {
        return (float) Real.scale(a, b < -400 ? -400 : b > 400 ? 400 : b);
    }
    public static double signum(double a) {
        return a > 0 ? 1 : a < 0 ? -1 : a;
    }
    public static float signum(float a) {
        return a > 0 ? 1 : a < 0 ? -1 : a;
    }
    public static double sin(double a) {
        return Sun.sin(a);
    }
    public static double sinh(double a) {
        return Sun.sinh(a);
    }
    public static double sqrt(double a) {
        return Mem.sqrt(a);
    }
    public static int subtractExact(int a, int b) {
        return toIntExact((long) a - b);
    }
    public static long subtractExact(long a, long b) {
        long r = a - b;
        if (((a ^ b) & (a ^ r)) < 0) Fail.arithmetic("long overflow");
        return r;
    }
    public static double tan(double a) {
        return Sun.tan(a);
    }
    public static double tanh(double a) {
        return Sun.tanh(a);
    }
    public static double toDegrees(double a) {
        return a * 57.29577951308232;
    }
    public static int toIntExact(long a) {
        if (a != (int) a) Fail.arithmetic("integer overflow");
        return (int) a;
    }
    public static double toRadians(double a) {
        return a * 0.017453292519943295;
    }
    public static double ulp(double a) {
        a = abs(a);
        return a <= Double.MAX_VALUE ? a == Double.MAX_VALUE ? a - nextDown(a) : nextUp(a) - a : a;
    }
    public static float ulp(float a) {
        a = abs(a);
        return a <= 3.4028235E38f ? a == 3.4028235E38f ? a - nextDown(a) : nextUp(a) - a : a;
    }

    static void limits(double low, double high) {
        // -0.0 is below 0.0 here.
        if (low != low) Fail.argument("min is NaN");
        if (high != high) Fail.argument("max is NaN");
        if (Double.compare(low, high) > 0) Fail.argument(low + " > " + high);
    }

    static void limits(float low, float high) {
        if (low != low) Fail.argument("min is NaN");
        if (high != high) Fail.argument("max is NaN");
        if (Double.compare(low, high) > 0) Fail.argument(low + " > " + high);
    }
}
