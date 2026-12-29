import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedList;
import java.util.List;
import java.util.Random;
import java.util.StringJoiner;
import java.util.random.RandomGenerator;

/**
 * The everyday library against the JDK: Random and RandomGenerator defaults, a Random subclass that replaces next(int),
 * shuffles, StringJoiner, and text/byte conversion in all six standard charsets.
 * tools/compare/run changes SEED. Prints one line per step, about 100,000 lines.
 */
class Everyday {
    static final long SEED = 1;
    static long state = SEED * 0x9E3779B97F4A7C15L;
    static final String HEX = "0123456789ABCDEF";
    static final Charset[] CHARSETS = {
        StandardCharsets.US_ASCII, StandardCharsets.ISO_8859_1, StandardCharsets.UTF_8,
        StandardCharsets.UTF_16, StandardCharsets.UTF_16BE, StandardCharsets.UTF_16LE
    };
    static final String[] ALIASES = {
        "US-ASCII", "ascii", "ANSI_X3.4-1968", "ISO-8859-1", "latin1", "cp819",
        "UTF-8", "UTF8", "unicode-1-1-utf-8", "UTF-16", "unicode", "UTF_16",
        "UTF-16BE", "X-UTF-16BE", "UTF-16LE", "UnicodeLittleUnmarked"
    };
    static final String[] PIECES = {
        "\uD83D\uDE00", "\uD801\uDC00", "\uD83D\uDE80", "\uD800", "\uDC00", "\uD83D",
        "\u00E9", "\u00DF", "\u20AC", "\u4E2D", "\u6587", "\uFFFD", "\u0000", "abc", "", " "
    };

    static long random() {
        long z = state += 0x9E3779B97F4A7C15L;
        z = (z ^ z >>> 30) * 0xBF58476D1CE4E5B9L;
        z = (z ^ z >>> 27) * 0x94D049BB133111EBL;
        return z ^ z >>> 31;
    }
    static int pick(int n) {
        return (int) ((random() >>> 33) % n);
    }
    static String hex(byte[] a) {
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < a.length; i++) {
            int x = a[i] & 255;
            b.append(HEX.charAt(x >> 4)).append(HEX.charAt(x & 15));
        }
        return b.toString();
    }
    static String units(String s) {
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            int x = s.charAt(i);
            b.append(HEX.charAt(x >> 12 & 15)).append(HEX.charAt(x >> 8 & 15))
             .append(HEX.charAt(x >> 4 & 15)).append(HEX.charAt(x & 15));
        }
        return b.toString();
    }
    static String bytesText(byte[] a) {
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < a.length; i++) {
            if (i > 0) b.append(',');
            b.append(a[i]);
        }
        return b.toString();
    }

    static final class Mixed extends Random {
        private long s;
        Mixed(long seed) {
            super(seed);
            s = seed ^ 0xD1B54A32D192ED03L;
        }
        protected int next(int bits) {
            long z = s += 0x9E3779B97F4A7C15L;
            z = (z ^ z >>> 30) * 0xBF58476D1CE4E5B9L;
            z = (z ^ z >>> 27) * 0x94D049BB133111EBL;
            z ^= z >>> 31;
            return (int) (z >>> (64 - bits));
        }
    }

    static String wrong(Random r) {
        try {
            int k = pick(24);
            switch (k) {
                case 0 -> r.nextInt(0);
                case 1 -> r.nextInt(-1);
                case 2 -> r.nextInt(Integer.MIN_VALUE);
                case 3 -> r.nextInt(5, 5);
                case 4 -> r.nextInt(6, 5);
                case 5 -> r.nextInt(-5, -10);
                case 6 -> r.nextLong(0);
                case 7 -> r.nextLong(-1);
                case 8 -> r.nextLong(Long.MIN_VALUE);
                case 9 -> r.nextLong(5, 5);
                case 10 -> r.nextLong(6, 5);
                case 11 -> r.nextLong(Long.MIN_VALUE, Long.MIN_VALUE);
                case 12 -> r.nextDouble(0.0);
                case 13 -> r.nextDouble(-1.0);
                case 14 -> r.nextDouble(Double.NaN);
                case 15 -> r.nextDouble(Double.POSITIVE_INFINITY);
                case 16 -> r.nextDouble(2.0, 1.0);
                case 17 -> r.nextDouble(Double.NaN, 1.0);
                case 18 -> r.nextDouble(Double.NEGATIVE_INFINITY, 1.0);
                case 19 -> r.nextDouble(1.0, Double.POSITIVE_INFINITY);
                case 20 -> r.nextFloat(0f);
                case 21 -> r.nextFloat(2f, 1f);
                case 22 -> r.nextFloat(Float.NaN, 1f);
                default -> r.nextGaussian(1.0, -0.5);
            }
            return "wrong?";
        } catch (RuntimeException e) {
            return "E:" + e;
        }
    }

    static String op(Random r) {
        int k = pick(20);
        switch (k) {
            case 0:
                return "b " + r.nextBoolean();
            case 1: {
                byte[] a = new byte[pick(9)];
                r.nextBytes(a);
                return "bytes " + bytesText(a);
            }
            case 2:
                return "i " + r.nextInt();
            case 3: {
                int b;
                int c = pick(4);
                if (c == 0) b = 1 << pick(31);
                else if (c == 1) b = 1 + pick(100);
                else if (c == 2) b = Integer.MAX_VALUE - pick(3);
                else b = 1 + pick(Integer.MAX_VALUE - 1);
                if (b <= 0) b = 1;
                return "ib " + b + " " + r.nextInt(b);
            }
            case 4: {
                int a, b;
                int c = pick(6);
                if (c == 0) { a = -50 + pick(100); b = a + 1 + pick(1000); }
                else if (c == 1) { a = Integer.MIN_VALUE; b = Integer.MAX_VALUE; }
                else if (c == 2) { a = -1; b = Integer.MAX_VALUE; }
                else if (c == 3) { a = Integer.MIN_VALUE; b = 1 + pick(100); }
                else if (c == 4) { a = Integer.MAX_VALUE - 1 - pick(100); b = Integer.MAX_VALUE; }
                else { a = pick(Integer.MAX_VALUE); b = a + 1 + pick(100); if (b <= a) b = a + 1; }
                return "ir " + a + " " + b + " " + r.nextInt(a, b);
            }
            case 5:
                return "l " + r.nextLong();
            case 6: {
                long b;
                int c = pick(4);
                if (c == 0) b = 1L << pick(63);
                else if (c == 1) b = 1 + pick(1000);
                else if (c == 2) b = Long.MAX_VALUE - pick(3);
                else b = 1 + (random() >>> 1) % (Long.MAX_VALUE - 1);
                if (b <= 0) b = 1;
                return "lb " + b + " " + r.nextLong(b);
            }
            case 7: {
                long a, b;
                int c = pick(7);
                if (c == 0) { a = -100 + pick(200); b = a + 1 + pick(100000); }
                else if (c == 1) { a = Long.MIN_VALUE; b = Long.MAX_VALUE; }
                else if (c == 2) { a = -1L; b = Long.MAX_VALUE; }
                else if (c == 3) { a = Long.MIN_VALUE; b = 0L; }
                else if (c == 4) { a = Long.MIN_VALUE; b = 1L + pick(1000); }
                else if (c == 5) { a = Long.MAX_VALUE - 1 - pick(100); b = Long.MAX_VALUE; }
                else { a = random(); b = a + 1 + (random() >>> 2); if (b <= a) b = Long.MAX_VALUE; }
                return "lr " + a + " " + b + " " + r.nextLong(a, b);
            }
            case 8:
                return "f " + r.nextFloat();
            case 9: {
                float b;
                int c = pick(4);
                if (c == 0) b = Float.intBitsToFloat(1 << pick(24));
                else if (c == 1) b = 0.001f + pick(1000) / 100f;
                else if (c == 2) b = Float.MAX_VALUE / (1 + pick(4));
                else b = Math.nextUp((float) pick(1000));
                return "fb " + b + " " + r.nextFloat(b);
            }
            case 10: {
                float a, b;
                int c = pick(5);
                if (c == 0) { a = pick(100) - 50; b = a + 0.5f + pick(100) / 10f; }
                else if (c == 1) { a = -Float.MAX_VALUE; b = Float.MAX_VALUE; }
                else if (c == 2) { a = -1e30f * randomFloat(); b = 1e30f * randomFloat(); if (!(a < b)) { a = -1f; b = 1f; } }
                else if (c == 3) { a = -10f; b = -1f; }
                else { a = randomFloat(); b = a + 0.0001f + randomFloat(); if (!(a < b)) b = Math.nextUp(a); }
                return "fr " + a + " " + b + " " + r.nextFloat(a, b);
            }
            case 11:
                return "d " + r.nextDouble();
            case 12: {
                double b;
                int c = pick(5);
                if (c == 0) b = Math.scalb(1.0, pick(1074) - 1074);
                else if (c == 1) b = 0.001 + pick(10000) / 1000.0;
                else if (c == 2) b = Double.MAX_VALUE / (1 + pick(8));
                else if (c == 3) b = Math.nextUp((double) pick(1000));
                else b = 1e300 * randomDouble() + 1;
                return "db " + b + " " + r.nextDouble(b);
            }
            case 13: {
                double a, b;
                int c = pick(6);
                if (c == 0) { a = pick(200) - 100; b = a + 0.001 + pick(10000) / 100.0; }
                else if (c == 1) { a = -Double.MAX_VALUE; b = Double.MAX_VALUE; }
                else if (c == 2) { a = -1e308; b = 1e308; }
                else if (c == 3) { a = -1.0; b = -0.9999999999999999; }
                else if (c == 4) { a = 0.0; b = Double.MIN_VALUE * (1 + pick(20)); }
                else { a = (randomDouble() - 0.5) * 1e6; b = a + randomDouble() * 1e6 + 1e-9; if (!(a < b)) b = Math.nextUp(a); }
                return "dr " + a + " " + b + " " + r.nextDouble(a, b);
            }
            case 14:
                return "g " + r.nextGaussian();
            case 15: {
                double mean = pick(11) - 5 + (pick(2) == 0 ? 0 : pick(100) / 100.0);
                double dev = pick(4) == 0 ? 0.0 : pick(4) == 1 ? 0.25 : pick(4) == 2 ? 2.0 : 7.5;
                return "gm " + r.nextGaussian(mean, dev);
            }
            case 16: {
                long seed = random();
                r.setSeed(seed);
                return "seed " + seed + " " + r.nextInt() + " " + r.nextDouble();
            }
            case 17:
                return wrong(r);
            case 18: {
                byte[] a = new byte[pick(24)];
                for (int i = 0; i < a.length; i++) a[i] = (byte) random();
                byte[] b = new byte[a.length];
                r.nextBytes(b);
                return "morebytes " + bytesText(b);
            }
            default: {
                long seed = random();
                r.setSeed(seed);
                return "after " + seed + " " + r.nextLong() + " " + r.nextBoolean();
            }
        }
    }
    static double randomDouble() {
        return ((random() >>> 11) * 0x1.0p-53);
    }
    static float randomFloat() {
        return ((random() >>> 40) * 0x1.0p-24f);
    }

    static String text() {
        int n = pick(14);
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < n; i++) {
            int k = pick(12);
            if (k < 3) b.append((char) (32 + pick(95)));
            else if (k < 5) b.append((char) (0xA0 + pick(0x60)));
            else if (k < 6) b.append((char) (0x4E00 + pick(0x300)));
            else if (k < 8) b.append(PIECES[pick(PIECES.length)]);
            else if (k == 8) b.append((char) (0xD800 + pick(0x800)));
            else b.append((char) pick(0x10000));
        }
        return b.toString();
    }
    static byte[] rawBytes() {
        int mode = pick(4);
        if (mode == 0) {
            String s = text();
            byte[] a = s.getBytes(StandardCharsets.UTF_8);
            int k = pick(4);
            if (k == 0 && a.length > 0) {
                a = Arrays.copyOf(a, a.length - 1 - pick(a.length));
            } else if (k == 1 && a.length > 0) {
                a = a.clone();
                int at = pick(a.length);
                int[] bad = {0x80, 0xC0, 0xC1, 0xF5, 0xFF, 0xFE, 0xED, 0xE0, 0xF0, 0xF4};
                a[at] = (byte) bad[pick(bad.length)];
            } else if (k == 2 && a.length > 0) {
                a = a.clone();
                int at = pick(a.length);
                a[at] = (byte) (0x80 + pick(64));
            }
            return a;
        }
        if (mode == 1) {
            int n = pick(18);
            byte[] a = new byte[n];
            for (int i = 0; i < n; i++) {
                int k = pick(16);
                if (k < 5) a[i] = (byte) pick(128);
                else if (k < 7) a[i] = (byte) (0xC2 + pick(30));
                else if (k < 9) a[i] = (byte) (0xE0 + pick(16));
                else if (k < 10) a[i] = (byte) (0xF0 + pick(5));
                else if (k < 12) a[i] = (byte) (0x80 + pick(64));
                else if (k == 12) a[i] = (byte) (0xC0 + pick(2));
                else if (k == 13) a[i] = (byte) random();
                else if (k == 14) a[i] = (byte) (0xFE + pick(2));
                else a[i] = (byte) (0xED);
            }
            return a;
        }
        if (mode == 2) {
            byte[][] seeds = {
                {(byte) 0xC3, (byte) 0xA9}, {(byte) 0xE2, (byte) 0x82, (byte) 0xAC},
                {(byte) 0xF0, (byte) 0x9F, (byte) 0x98, (byte) 0x80},
                {(byte) 0xED, (byte) 0xA0, (byte) 0xBD}, {(byte) 0xFE, (byte) 0xFF, 0, 65},
                {(byte) 0xFF, (byte) 0xFE, 65, 0}, {(byte) 0xE0, (byte) 0x80, (byte) 0xAF},
                {(byte) 0xF4, (byte) 0x90, (byte) 0x80, (byte) 0x80}
            };
            byte[] s = seeds[pick(seeds.length)];
            byte[] a = new byte[s.length + 2 * pick(3)];
            for (int i = 0; i < a.length; i++) a[i] = i < s.length ? s[i] : (byte) (pick(4) == 0 ? random() : pick(256));
            if (pick(2) == 0 && a.length > 0) a = Arrays.copyOf(a, pick(a.length) + 1);
            return a;
        }
        byte[] a = new byte[pick(12)];
        for (int i = 0; i < a.length; i++) a[i] = (byte) random();
        return a;
    }

    public static void main(String[] args) {
        Random random1 = new Random(SEED * 0x1234567L + 3);
        for (int i = 0; i < 30000; i++) {
            System.out.println("R " + op(random1));
        }
        Mixed mixed = new Mixed(SEED * 0x7654321L + 9);
        for (int i = 0; i < 10000; i++) {
            System.out.println("S " + op(mixed));
        }
        for (int i = 0; i < 15000; i++) {
            int kind = pick(3), n = pick(22);
            long seed = random();
            List<Integer> list;
            if (kind == 0) list = new ArrayList<Integer>();
            else if (kind == 1) list = new LinkedList<Integer>();
            else {
                Integer[] all = new Integer[n];
                for (int k = 0; k < n; k++) all[k] = k;
                list = Arrays.asList(all);
            }
            if (kind != 2) for (int k = 0; k < n; k++) list.add(k);
            if (kind != 2 && pick(10) == 0) list.add((Integer) null);
            Collections.shuffle(list, new Random(seed));
            System.out.println("L " + kind + " " + n + " " + seed + " " + list);
        }
        for (int i = 0; i < 10000; i++) {
            String d = pick(6) == 0 ? "" : "," + (pick(3) == 0 ? " " : "");
            StringJoiner a;
            if (pick(2) == 0) a = new StringJoiner(d);
            else a = new StringJoiner(d, pick(2) == 0 ? "[" : "(", pick(2) == 0 ? "]" : ")");
            if (pick(3) == 0) a.setEmptyValue(pick(2) == 0 ? "" : "<none>");
            int count = pick(5);
            for (int k = 0; k < count; k++) {
                int c = pick(5);
                if (c == 0) a.add((CharSequence) null);
                else if (c == 1) a.add("");
                else if (c == 2) a.add(String.valueOf(pick(1000)));
                else a.add(text());
            }
            StringJoiner b = new StringJoiner(pick(2) == 0 ? ";" : d, "{", "}");
            int more = pick(4);
            for (int k = 0; k < more; k++) b.add(pick(3) == 0 ? "x" : text());
            if (pick(3) == 0) b.setEmptyValue("EMPTY");
            if (pick(2) == 0) a.merge(b);
            System.out.println("J " + a.length() + " " + a + " | " + b + " " + b.length());
        }
        for (int i = 0; i < 15000; i++) {
            String s = text();
            int ci = i % 6;
            Charset cs = CHARSETS[ci];
            byte[] b;
            String back;
            String tag = cs.name();
            String named = null;
            if (pick(4) == 0) {
                named = ALIASES[pick(ALIASES.length)];
                try {
                    b = s.getBytes(named);
                    back = new String(b, named);
                    tag = named;
                } catch (Exception e) {
                    b = new byte[0];
                    back = "ERR";
                    tag = "ERR";
                }
            } else {
                b = s.getBytes(cs);
                back = new String(b, cs);
            }
            int from = b.length == 0 ? 0 : pick(b.length);
            int len = pick(b.length - from + 1);
            String part;
            if (named != null && pick(2) == 0) {
                try {
                    part = new String(b, from, len, named);
                } catch (Exception e) {
                    part = "ERR";
                }
            } else {
                part = new String(b, from, len, cs);
            }
            if (pick(5) == 0) {
                byte[] def = s.getBytes();
                String defBack = new String(def);
                System.out.println("T " + tag + " " + units(s) + " " + hex(b) + " " + units(back) + " " + hex(part.getBytes(cs)) + " " + units(defBack));
            } else {
                System.out.println("T " + tag + " " + units(s) + " " + hex(b) + " " + units(back) + " " + units(part));
            }
        }
        for (int i = 0; i < 20000; i++) {
            byte[] a = rawBytes();
            int ci = i % 6;
            Charset cs = CHARSETS[ci];
            String s = new String(a, cs);
            byte[] re = s.getBytes(cs);
            System.out.println("B " + cs.name() + " " + hex(a) + " " + units(s) + " " + hex(re));
        }
    }
}
