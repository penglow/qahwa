import java.util.Locale;

/**
 * Random `String.format` calls with all conversions, flags, widths, precisions, indexes and argument types.
 * About 80% of the formats are correct and 20% have one mistake. Every line shows the format and its result.
 * `tools/compare/run` changes SEED. Long formats keep `%f` numbers small, so no line is very long.
 */
class Formats {
    static final long SEED = 1;
    static final int COUNT = 100000;
    static long state = SEED * 0x9E3779B97F4A7C15L;

    static long next() {
        long z = state += 0x9E3779B97F4A7C15L;
        z = (z ^ z >>> 30) * 0xBF58476D1CE4E5B9L;
        z = (z ^ z >>> 27) * 0x94D049BB133111EBL;
        return z ^ z >>> 31;
    }

    static int pick(int n) {
        return (int) ((next() >>> 33) % n);
    }

    static final String CONVS = "dxXofeEgGaAsScCbBhHn%";
    static final String[] BETWEEN = {" ", " | ", ", ", "=", ":", " - ", "abc ", " / ", "; ", " + "};
    static final String[] EDGE = {"", " ", "[", "(", "x=", "out: ", "pre-", "]"};
    static final double[] HALVES = {0.5, 1.5, 2.5, 0.125, 0.375, 1.005, 1.0005, 9.995, 99999.95, 0.25, 0.75, 12.5, 1.25, 1024.5, 0.05, 0.35};
    static final double[] FIXED_DOUBLES = {Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY, 0.0, -0.0, 0.1, 1e-5, 1e5, 999999.5, 1e18, 4.9e-324, 1e-300, 1e300};
    static final float[] FIXED_FLOATS = {Float.NaN, Float.POSITIVE_INFINITY, Float.NEGATIVE_INFINITY, 0.0f, -0.0f, 0.1f, 1.1f, 2.0005f, Float.MIN_VALUE, 1e30f, 1e-30f};
    static final byte[] BYTES = {(byte) -128, (byte) 127, 0, 1, -1, 42};
    static final short[] SHORTS = {(short) -32768, (short) 32767, 0, 1, -1, -300};
    static final int[] INTS = {Integer.MIN_VALUE, Integer.MAX_VALUE, 0, 1, -1, 1234567, -1234567, 1 << 30, -(1 << 30)};
    static final long[] LONGS = {Long.MIN_VALUE, Long.MAX_VALUE, 0L, 1L, -1L, 1L << 40, -(1L << 40), 1234567890123456789L, -987654321098765432L, 1000000000000000000L};
    static final char[] CHARS = {'a', 'Z', '0', ' ', 'ß', 'é', '€', '中', '金', '~', '?', '!', '#', '&', '+', '-'};
    static final int[] CODES = {65, 97, 233, 8364, 20013, 128512};
    static final String[] STRINGS = {"hello", "", "a b c", "line1\nline2", "café", "€", "😀", "中文", "The quick brown fox", "x", "12345", "tab\there", "ß", "%.2f", "abc-def", "UPPER", "  spaces  "};
    static final long[] LPOW = new long[19];
    static final double[] DPOW = new double[301];

    static final Object[] args = new Object[16];
    static int argc;
    static int ordinary;
    static int lastArg;

    static class Spec {
        String index = "";
        String flags = "";
        long width = -1;
        int precision = -1;
        char conv;
        int arg;

        String render() {
            String s = "%" + index + flags;
            if (width >= 0) s += width;
            if (precision >= 0) s += "." + precision;
            return s + conv;
        }
    }

    static int addArg(Object value) {
        args[argc] = value;
        argc++;
        return argc;
    }

    static double pow10(int e) {
        return e >= 0 ? DPOW[e] : 1.0 / DPOW[-e];
    }

    static boolean fitsF(double d) {
        return Double.isNaN(d) || Double.isInfinite(d) || (d >= -1e18 && d <= 1e18);
    }

    static boolean fitsF(float f) {
        return Float.isNaN(f) || Float.isInfinite(f) || (f >= -1e18f && f <= 1e18f);
    }

    static Object integral() {
        int kind = pick(4);
        int n = pick(100);
        if (kind == 0) {
            byte v = n < 60 ? BYTES[pick(BYTES.length)] : (byte) next();
            return Byte.valueOf(v);
        }
        if (kind == 1) {
            short v = n < 60 ? SHORTS[pick(SHORTS.length)] : (short) next();
            return Short.valueOf(v);
        }
        if (kind == 2) {
            int v = n < 60 ? INTS[pick(INTS.length)] : (int) next();
            return Integer.valueOf(v);
        }
        long v = n < 60 ? LONGS[pick(LONGS.length)] : next();
        return Long.valueOf(v);
    }

    static double doubleValue(boolean small) {
        int kind = pick(8);
        if (kind <= 1) {
            for (int t = 0; t < 20; t++) {
                double d = Double.longBitsToDouble(next());
                if (!small || fitsF(d)) return d;
            }
            return 0.125;
        }
        if (kind == 2) {
            int digits = 1 + pick(17);
            long m = LPOW[digits - 1] + (next() >>> 1) % (LPOW[digits] - LPOW[digits - 1]);
            int places = pick(18);
            double d = (double) m / (double) LPOW[places];
            return next() < 0 ? -d : d;
        }
        if (kind == 3) {
            double d = HALVES[pick(HALVES.length)];
            return next() < 0 ? -d : d;
        }
        if (kind == 4) {
            int e = pick(601) - 300;
            double d = pow10(e);
            if (small && !fitsF(d)) {
                e = pick(319) - 300;
                d = pow10(e);
            }
            return next() < 0 ? -d : d;
        }
        if (kind == 5) {
            long v = (next() >>> 1) % 1000000000000000001L;
            if (next() < 0) v = -v;
            return (double) v;
        }
        if (kind == 6) {
            long bits = next() & 0x000FFFFFFFFFFFFFL;
            if (next() < 0) bits |= 0x8000000000000000L;
            return Double.longBitsToDouble(bits);
        }
        for (int t = 0; t < 20; t++) {
            double d = FIXED_DOUBLES[pick(FIXED_DOUBLES.length)];
            if (!small || fitsF(d)) return d;
        }
        return 1.005;
    }

    static float floatValue(boolean small) {
        int kind = pick(7);
        if (kind <= 1) {
            for (int t = 0; t < 20; t++) {
                float f = Float.intBitsToFloat((int) next());
                if (!small || fitsF(f)) return f;
            }
            return 0.125f;
        }
        if (kind == 2) {
            int digits = 1 + pick(9);
            long m = LPOW[digits - 1] + (next() >>> 1) % (LPOW[digits] - LPOW[digits - 1]);
            int places = pick(9);
            float f = (float) ((double) m / (double) LPOW[places]);
            return next() < 0 ? -f : f;
        }
        if (kind == 3) {
            float f = (float) HALVES[pick(HALVES.length)];
            return next() < 0 ? -f : f;
        }
        if (kind == 4) {
            int e = pick(94) - 45;
            float f = (float) pow10(e);
            if (small && !fitsF(f)) f = 0.125f;
            return next() < 0 ? -f : f;
        }
        if (kind == 5) {
            int bits = (int) next() & 0x007FFFFF;
            if (next() < 0) bits |= 0x80000000;
            return Float.intBitsToFloat(bits);
        }
        for (int t = 0; t < 20; t++) {
            float f = FIXED_FLOATS[pick(FIXED_FLOATS.length)];
            if (!small || fitsF(f)) return f;
        }
        return 2.5f;
    }

    static Object charValue() {
        int kind = pick(5);
        if (kind == 0) return Character.valueOf(CHARS[pick(CHARS.length)]);
        if (kind == 1) return Byte.valueOf((byte) (32 + pick(95)));
        if (kind == 2) return Short.valueOf((short) (33 + pick(1000)));
        if (kind == 3) return Integer.valueOf(CODES[pick(CODES.length)]);
        return Character.valueOf((char) ('a' + pick(26)));
    }

    static Object anyValue() {
        int kind = pick(10);
        if (kind == 0) return Boolean.valueOf(pick(2) == 0);
        if (kind == 1 || kind == 8 || kind == 9) return integral();
        if (kind == 2) return Character.valueOf(CHARS[pick(CHARS.length)]);
        if (kind == 3 || kind == 7) return STRINGS[pick(STRINGS.length)];
        if (kind == 4) return null;
        if (kind == 5) return Float.valueOf(floatValue(false));
        return Double.valueOf(doubleValue(false));
    }

    static Object textValue() {
        int kind = pick(10);
        if (kind <= 3) return STRINGS[pick(STRINGS.length)];
        if (kind == 4) return null;
        if (kind == 5) return Boolean.valueOf(pick(2) == 0);
        if (kind == 6) return Character.valueOf(CHARS[pick(CHARS.length)]);
        if (kind == 7 || kind == 9) return integral();
        if (kind == 8) return Float.valueOf(floatValue(false));
        return Double.valueOf(doubleValue(false));
    }

    static Object randomArg(char c) {
        if (pick(100) < 4) return null;
        if (c == 'd' || c == 'x' || c == 'X' || c == 'o') return integral();
        if (c == 'f' || c == 'e' || c == 'E' || c == 'g' || c == 'G' || c == 'a' || c == 'A') {
            return pick(100) < 35 ? (Object) Float.valueOf(floatValue(c == 'f')) : (Object) Double.valueOf(doubleValue(c == 'f'));
        }
        if (c == 'c' || c == 'C') return charValue();
        if (c == 'b' || c == 'B') return anyValue();
        return textValue();
    }

    static boolean compatible(char c, Object a) {
        if (a == null) return true;
        if (c == 'd' || c == 'x' || c == 'X' || c == 'o') {
            return a instanceof Byte || a instanceof Short || a instanceof Integer || a instanceof Long;
        }
        if (c == 'f') {
            if (a instanceof Double) return fitsF(((Double) a).doubleValue());
            if (a instanceof Float) return fitsF(((Float) a).floatValue());
            return false;
        }
        if (c == 'e' || c == 'E' || c == 'g' || c == 'G' || c == 'a' || c == 'A') {
            return a instanceof Double || a instanceof Float;
        }
        if (c == 'c' || c == 'C') {
            if (a instanceof Character) return true;
            if (a instanceof Byte || a instanceof Short || a instanceof Integer) {
                long v = ((Number) a).longValue();
                return v >= 32 && v <= 0x10FFFF && !(v >= 0xD800 && v <= 0xDFFF);
            }
            return false;
        }
        if (c == 's' || c == 'S' || c == 'b' || c == 'B' || c == 'h' || c == 'H') return true;
        return false;
    }

    static char convForArg(Object a) {
        for (int t = 0; t < 100; t++) {
            char c = CONVS.charAt(pick(CONVS.length()));
            if (c == 'n' || c == '%') continue;
            if (compatible(c, a)) return c;
        }
        return 's';
    }

    static String flagsFor(char c) {
        String pool;
        if (c == 'd') pool = "-+ 0,(";
        else if (c == 'x' || c == 'X' || c == 'o') pool = "-#0";
        else if (c == 'f') pool = "-#+ 0,(";
        else if (c == 'e' || c == 'E') pool = "-#+ 0(";
        else if (c == 'g' || c == 'G') pool = "-+ 0,(";
        else if (c == 'a' || c == 'A') pool = "-#+ 0";
        else if (c == 's' || c == 'S' || c == 'c' || c == 'C' || c == 'b' || c == 'B' || c == 'h' || c == 'H') pool = "-";
        else return "";
        String flags = "";
        for (int i = 0; i < pool.length(); i++) {
            if (pick(100) < 22) flags += pool.charAt(i);
        }
        if (flags.indexOf('-') >= 0 && flags.indexOf('0') >= 0) flags = flags.replace("0", "");
        if (flags.indexOf('+') >= 0 && flags.indexOf(' ') >= 0) flags = flags.replace(" ", "");
        return flags;
    }

    static long widthFor(char c, String flags) {
        if (c == 'n') return -1;
        if (flags.indexOf('-') >= 0 || flags.indexOf('0') >= 0) return 1 + pick(30);
        if (pick(100) < 45) return 1 + pick(30);
        return -1;
    }

    static int precisionFor(char c) {
        if (c == 'f' || c == 'e' || c == 'E' || c == 'g' || c == 'G' || c == 'a' || c == 'A'
            || c == 's' || c == 'S' || c == 'b' || c == 'B' || c == 'h' || c == 'H') {
            if (pick(100) < 50) return pick(26);
        }
        return -1;
    }

    static Spec makeSpec(char c, int argIndex, String prefix) {
        Spec sp = new Spec();
        sp.conv = c;
        sp.arg = argIndex;
        sp.index = prefix;
        sp.flags = flagsFor(c);
        sp.width = widthFor(c, sp.flags);
        sp.precision = precisionFor(c);
        return sp;
    }

    static Spec ordinarySpec(char c) {
        int idx = ordinary;
        ordinary++;
        if (idx > argc) {
            addArg(randomArg(c));
        } else {
            Object a = args[idx - 1];
            if (!compatible(c, a)) c = convForArg(a);
        }
        lastArg = idx;
        return makeSpec(c, idx, "");
    }

    static Spec explicitSpec(char c) {
        int target;
        if (argc == 0 || pick(100) < 55) {
            target = addArg(randomArg(c));
        } else {
            target = -1;
            for (int t = 0; t < 6; t++) {
                int j = 1 + pick(argc);
                if (compatible(c, args[j - 1])) {
                    target = j;
                    break;
                }
            }
            if (target < 0) target = addArg(randomArg(c));
        }
        lastArg = target;
        return makeSpec(c, target, target + "$");
    }

    static Spec relativeSpec(char c) {
        if (lastArg >= 1 && lastArg <= argc) {
            Object a = args[lastArg - 1];
            if (!compatible(c, a)) c = convForArg(a);
            return makeSpec(c, lastArg, "<");
        }
        return ordinarySpec(c);
    }

    static Spec validSpec() {
        char c = CONVS.charAt(pick(CONVS.length()));
        if (c == 'n' || c == '%') {
            Spec sp = new Spec();
            sp.conv = c;
            if (c == '%' && pick(100) < 35) {
                sp.width = 1 + pick(30);
                if (pick(100) < 20) sp.flags = "-";
            }
            return sp;
        }
        int mode = pick(100);
        if (mode < 68) return ordinarySpec(c);
        if (mode < 88) return explicitSpec(c);
        return relativeSpec(c);
    }

    static Spec badSpec(int kind) {
        Spec sp = new Spec();
        if (kind == 0) {
            String letters = "zqiDFN";
            sp.conv = letters.charAt(pick(letters.length()));
            return sp;
        }
        if (kind == 1) {
            String convs = "sdfxc";
            sp.conv = convs.charAt(pick(convs.length()));
            sp.index = (20 + pick(5)) + "$";
            return sp;
        }
        if (kind == 2) {
            int p = pick(8);
            char conv;
            Object wrong;
            if (p == 0) { conv = 'd'; wrong = "text"; }
            else if (p == 1) { conv = 'f'; wrong = Integer.valueOf(3); }
            else if (p == 2) { conv = 'x'; wrong = Double.valueOf(1.5); }
            else if (p == 3) { conv = 'c'; wrong = "a"; }
            else if (p == 4) { conv = 'e'; wrong = Long.valueOf(5L); }
            else if (p == 5) { conv = 'o'; wrong = Float.valueOf(1.5f); }
            else if (p == 6) { conv = 'd'; wrong = Boolean.TRUE; }
            else { conv = 'g'; wrong = "bad"; }
            int idx = addArg(wrong);
            sp.conv = conv;
            sp.arg = idx;
            sp.index = idx + "$";
            if (pick(2) == 0) sp.width = 1 + pick(30);
            return sp;
        }
        if (kind == 3) {
            int p = pick(5);
            if (p == 0) {
                sp.conv = '%';
                sp.flags = "-";
                return sp;
            }
            char conv;
            String flags;
            Object arg;
            if (p == 1) { conv = 'd'; flags = "-"; arg = Integer.valueOf(42); }
            else if (p == 2) { conv = 's'; flags = "-"; arg = "text"; }
            else if (p == 3) { conv = 'd'; flags = "0"; arg = Integer.valueOf(42); }
            else { conv = 'd'; flags = "-,"; arg = Integer.valueOf(1234); }
            int idx = addArg(arg);
            sp.conv = conv;
            sp.flags = flags;
            sp.arg = idx;
            sp.index = idx + "$";
            return sp;
        }
        if (kind == 4) {
            int p = pick(10);
            char conv;
            String flags;
            Object arg;
            if (p == 0) { conv = 'g'; flags = "#"; arg = Double.valueOf(1.0); }
            else if (p == 1) { conv = 'd'; flags = "#"; arg = Integer.valueOf(1); }
            else if (p == 2) { conv = 's'; flags = "#"; arg = "a"; }
            else if (p == 3) { conv = 's'; flags = "+"; arg = "a"; }
            else if (p == 4) { conv = 's'; flags = " "; arg = "a"; }
            else if (p == 5) { conv = 'x'; flags = ","; arg = Integer.valueOf(10); }
            else if (p == 6) { conv = 'a'; flags = ","; arg = Double.valueOf(1.0); }
            else if (p == 7) { conv = 'c'; flags = "#"; arg = Character.valueOf('a'); }
            else if (p == 8) { conv = 'b'; flags = "#"; arg = Boolean.TRUE; }
            else { conv = 'e'; flags = ","; arg = Double.valueOf(1.0); }
            int idx = addArg(arg);
            sp.conv = conv;
            sp.flags = flags;
            sp.arg = idx;
            sp.index = idx + "$";
            sp.width = 5;
            return sp;
        }
        if (kind == 5) {
            int p = pick(6);
            if (p == 0) {
                sp.conv = 'n';
                sp.precision = 3;
                return sp;
            }
            if (p == 1) {
                sp.conv = '%';
                sp.precision = 2;
                return sp;
            }
            char conv;
            Object arg;
            if (p == 2) { conv = 'd'; arg = Integer.valueOf(1); }
            else if (p == 3) { conv = 'c'; arg = Character.valueOf('a'); }
            else if (p == 4) { conv = 'x'; arg = Integer.valueOf(15); }
            else { conv = 'o'; arg = Integer.valueOf(8); }
            int idx = addArg(arg);
            sp.conv = conv;
            sp.arg = idx;
            sp.index = idx + "$";
            sp.width = 5;
            sp.precision = 2;
            return sp;
        }
        if (kind == 6) {
            if (pick(2) == 0) {
                sp.conv = 'n';
                sp.width = 5;
                return sp;
            }
            int idx = addArg(Integer.valueOf(1));
            sp.conv = 'd';
            sp.arg = idx;
            sp.index = idx + "$";
            sp.width = 99999999999L;
            return sp;
        }
        if (kind == 7) {
            int p = pick(3);
            if (p == 2) {
                sp.conv = 'n';
                sp.flags = "-";
                return sp;
            }
            char conv = p == 0 ? 'f' : 'd';
            Object arg = p == 0 ? (Object) Double.valueOf(1.5) : (Object) Integer.valueOf(3);
            String flags;
            if (p == 0) flags = pick(2) == 0 ? "-0" : "+ ";
            else flags = "-0";
            int idx = addArg(arg);
            sp.conv = conv;
            sp.flags = flags;
            sp.arg = idx;
            sp.index = idx + "$";
            sp.width = 5;
            return sp;
        }
        if (kind == 8) {
            int p = pick(4);
            String flags = p == 0 ? "--" : p == 1 ? ",," : p == 2 ? "++" : "##";
            char conv = p == 3 ? 'x' : 'd';
            int idx = addArg(Integer.valueOf(1234));
            sp.conv = conv;
            sp.flags = flags;
            sp.arg = idx;
            sp.index = idx + "$";
            sp.width = 5;
            return sp;
        }
        if (kind == 9) {
            int[] bad = {-1, 0x110000, -42, 0x7FFFFFFF};
            int idx = addArg(Integer.valueOf(bad[pick(bad.length)]));
            sp.conv = 'c';
            sp.arg = idx;
            sp.index = idx + "$";
            if (pick(2) == 0) sp.width = 1 + pick(30);
            return sp;
        }
        addArg("dummy");
        if (pick(2) == 0) {
            sp.conv = 's';
            sp.index = "0$";
        } else {
            sp.conv = 's';
            sp.index = "99999999999$";
        }
        return sp;
    }

    static String escaped(String s) {
        if (s.indexOf('\n') < 0 && s.indexOf('\r') < 0) return s;
        return s.replace("\n", "\\n").replace("\r", "\\r");
    }

    public static void main(String[] argsMain) {
        LPOW[0] = 1;
        for (int i = 1; i <= 18; i++) LPOW[i] = LPOW[i - 1] * 10;
        DPOW[0] = 1;
        for (int i = 1; i <= 300; i++) DPOW[i] = DPOW[i - 1] * 10;

        for (int line = 0; line < COUNT; line++) {
            argc = 0;
            ordinary = 1;
            lastArg = 0;
            int n = 1 + pick(4);
            boolean bad = pick(100) < 20;
            int badAt = bad ? pick(n) : -1;
            int badKind = bad ? pick(11) : -1;
            Spec[] specs = new Spec[n];
            for (int i = 0; i < n; i++) {
                if (i == badAt) specs[i] = badSpec(badKind);
                else specs[i] = validSpec();
            }
            String format = EDGE[pick(EDGE.length)];
            for (int i = 0; i < n; i++) {
                format += specs[i].render();
                if (i + 1 < n) format += BETWEEN[pick(BETWEEN.length)];
            }
            format += EDGE[pick(EDGE.length)];
            Object[] callArgs = new Object[argc];
            for (int i = 0; i < argc; i++) callArgs[i] = args[i];
            String result;
            try {
                result = String.format(Locale.ROOT, format, callArgs);
            } catch (RuntimeException e) {
                result = "!" + e.getClass().getName() + ": " + e.getMessage();
            }
            System.out.println(escaped(format) + " => " + escaped(result));
        }
    }
}
