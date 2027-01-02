// `if (condition) x++`, and static fields that are read right after they get a value.
public class CountedConditions {
    static int hits, other = 5;
    static long wide;
    static short small = 32766;
    static byte tiny = -128;
    static char letter = 65535;
    static boolean flag;
    static double real;
    static Integer box = 127;
    static String text;
    static int[] array = {3, 1, 2};

    static class Lazy {
        static int count = start();

        static int start() {
            System.out.println("Lazy starts");
            return 10;
        }
    }
    static class Own {
        static int inside = 1;
        int field;

        static void up(boolean b) {
            if (b) inside++;
        }
        void down(boolean b) {
            if (b) field++;
        }
    }

    static boolean change() {
        hits += 100;
        return true;
    }
    static boolean fail(int n) {
        return 10 / n > 3;
    }
    static int next() {
        hits = hits * 31 + 7;
        return hits >>> 3;
    }
    static int narrow() {
        small = (short) (small + 1);
        int a = small;
        tiny = (byte) (tiny - 1);
        int b = tiny;
        letter = (char) (letter + 1);
        return a * 1000 + b + letter;
    }
    static long mixed(int n) {
        wide = n * 3_000_000_000L;
        long a = wide;
        real = a / 7.0;
        double d = real;
        flag = d > 1;
        return flag ? wide + (long) d : -1;
    }
    static int twice() {
        other = other + 1;
        int a = other;
        for (int i = 0; i < 3; i++) {
            other = a * i;
            a = other + 1;
        }
        do other = other - 1; while (other > 2);
        return other * 100 + a;
    }

    public static void main(String[] args) {
        int n = 0;
        for (int i = 0; i < 10; i++) {
            if (i % 3 == 0) n++;
            if (i > 7) { ++n; }
            if (n++ > 5) n++;
            if (i == 4) n--;
        }
        System.out.println(n);
        if (change()) hits++;
        System.out.println(hits);
        boolean no = n < 0;
        if (no) hits++;
        if (!no) hits++;
        if (no) Lazy.count++;
        System.out.println(hits + " before");
        if (!no) Lazy.count++;
        System.out.println(Lazy.count);
        Own.up(true);
        Own.up(false);
        Own o = new Own();
        o.down(true);
        o.down(false);
        System.out.println(Own.inside + " " + o.field);
        int max = Integer.MAX_VALUE;
        if (n > 0) max++;
        System.out.println(max);
        Integer b = null;
        if (no) b++;
        if (n > 0) box++;
        long l = 5;
        if (n > 0) l++;
        byte t = 127;
        if (n > 0) t++;
        System.out.println(b + " " + box + " " + l + " " + t);
        if (n < 0) n += 5; else if (n > 1) n++;
        if (n > 100) n = 0; else n++;
        System.out.println(n);
        int seen = 0;
        for (int x : array) if (x > 1 && x < 3 || x == 1) seen++;
        for (Object x : new Object[] {1, "a", null}) if (x instanceof String) seen++;
        System.out.println(seen + " " + next() + " " + next() + " " + narrow() + " " + mixed(5) + " " + twice());
        text = "a" + seen;
        System.out.println(text.length() + text);
        int kept = (hits = 9) + hits;
        System.out.println(kept + " " + hits);
        try {
            if (fail(0)) n++;
        } catch (ArithmeticException e) {
            System.out.println(n + " " + e.getStackTrace()[1].getLineNumber());
        }
        int c = 0;
        Runnable r = () -> {
            int inner = 0;
            if (args.length == 0) inner++;
            if (args.length == 0) hits++;
            System.out.println(inner + " " + hits);
        };
        r.run();
        if (fail(0)) c++;
    }
}
