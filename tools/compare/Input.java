import java.io.*;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Scanner;

/**
 * The input library against the JDK: random texts read with Scanner, BufferedReader, InputStreamReader,
 * StringReader and InputStream, printing one line per call. tools/compare/run changes SEED.
 */
class Input {
    static final long SEED = 1;
    static long state = SEED * 0x9E3779B97F4A7C15L;
    static final String HEX = "0123456789ABCDEF";
    static final String[] WORDS = {
        "abc", "x", "hello", "world", "true", "false", "TrUe", "NaN", "Infinity", "nan", "inf", "null",
        "café", "naïve", "中文", "\uD83D\uDE00", "€", "a_b", "a1", "-", "+", "_"
    };
    static final String[] NUMBERS = {
        "0", "1", "-1", "+7", "007", "42", "2147483647", "-2147483648", "2147483648", "-2147483649",
        "32767", "32768", "-32768", "-32769", "127", "128", "-128", "-129",
        "9223372036854775807", "9223372036854775808", "-9223372036854775808", "-9223372036854775809",
        "99999999999999999999", "1,234", "12,345", "123,456", "1,234,567", "-1,234", "+1,234", "0,123",
        "1234,567", "12,34", "1,2345", "1,,2", ",123", "1,234,", "1.5", "-1.5E-3", ".5", "5.", "+1.5",
        "1e5", "1E+5", "1e-5", "1e400", "-0.0", "0.0", "1,234.5", "1,234,567.89e-2", "1.2.3", "1.5f",
        "1.0D", "1e", "1e+", ".", "0x1p2", "NaN", "+NaN", "-NaN", "Infinity", "+Infinity", "-Infinity",
        "\u0665", "\u0661,\u0662\u0663\u0664", "\u0665.\u0665", "\u0967\u0968", "\u0665e\u0662", "5a",
        "(5)", "--5", "5-", "1_000", "10%", "yes", "1,234.e2", "5.e2", "00,123", "\u0660,\u0661\u0662\u0663"
    };
    static final String[] ENDS = {"\n", "\r\n", "\r", "\u2028", "\u2029", "\u0085"};
    static final String[] DELIMS = {",", ";", ":", "::", "\\s+", ",+", "[0-9]+", "\\s*,\\s*", ",{1,2}", "\\|", ""};

    static long random() {
        long z = state += 0x9E3779B97F4A7C15L;
        z = (z ^ z >>> 30) * 0xBF58476D1CE4E5B9L;
        z = (z ^ z >>> 27) * 0x94D049BB133111EBL;
        return z ^ z >>> 31;
    }
    static int pick(int n) {
        return (int) ((random() >>> 33) % n);
    }
    static String hex4(int c) {
        return "" + HEX.charAt(c >> 12 & 15) + HEX.charAt(c >> 8 & 15) + HEX.charAt(c >> 4 & 15) + HEX.charAt(c & 15);
    }
    static String esc(String s) {
        if (s == null) return "null";
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c == '\n') b.append("\\n");
            else if (c == '\r') b.append("\\r");
            else if (c == '\t') b.append("\\t");
            else if (c == '\\') b.append("\\\\");
            else if (c < 32 || c > 126) b.append("\\u").append(hex4(c));
            else b.append(c);
        }
        return b.toString();
    }
    static String ex(Throwable t) {
        return "!" + t.toString();
    }
    static String token() {
        int k = pick(100);
        if (k < 34) return WORDS[pick(WORDS.length)];
        if (k < 88) return NUMBERS[pick(NUMBERS.length)];
        if (k < 94) return (pick(2) == 0 ? "" : "\t") + WORDS[pick(WORDS.length)];
        return NUMBERS[pick(NUMBERS.length)] + "," + NUMBERS[pick(NUMBERS.length)];
    }
    static String text() {
        int kind = pick(30);
        if (kind == 0) return "";
        if (kind == 1) return " \t\n\r\u2028";
        int lines = 1 + pick(5);
        StringBuilder b = new StringBuilder();
        for (int l = 0; l < lines; l++) {
            if (pick(8) != 0) {
                int tokens = 1 + pick(5);
                for (int i = 0; i < tokens; i++) {
                    if (i > 0) {
                        int gap = pick(8);
                        if (gap == 0) b.append("\t");
                        else if (gap == 1) b.append("  ");
                        else if (gap == 2) b.append(',');
                        else if (gap == 3) b.append('|');
                        else b.append(' ');
                    }
                    b.append(token());
                }
            }
            if (l + 1 < lines || pick(4) != 0) b.append(ENDS[pick(ENDS.length)]);
        }
        return b.toString();
    }

    static class SlowInput extends InputStream {
        private final byte[] data;
        private int at;
        private final int max;
        private final boolean avail;
        SlowInput(byte[] data, int max, boolean avail) {
            this.data = data;
            this.max = max;
            this.avail = avail;
        }
        public int read() {
            return at < data.length ? data[at++] & 255 : -1;
        }
        public int read(byte[] b, int off, int len) {
            if (at >= data.length) return -1;
            int n = data.length - at;
            if (n > len) n = len;
            if (n > max) n = max;
            System.arraycopy(data, at, b, off, n);
            at += n;
            return n;
        }
        public int available() {
            return avail ? data.length - at : 0;
        }
    }
    static class SlowReader extends Reader {
        private final String s;
        private int at;
        private final int max;
        private final boolean ready;
        SlowReader(String s, int max, boolean ready) {
            this.s = s;
            this.max = max;
            this.ready = ready;
        }
        public int read(char[] b, int off, int len) {
            if (at >= s.length()) return -1;
            int n = s.length() - at;
            if (n > len) n = len;
            if (n > max) n = max;
            for (int i = 0; i < n; i++) b[off + i] = s.charAt(at + i);
            at += n;
            return n;
        }
        public boolean ready() {
            return ready;
        }
        public void close() { }
    }

    static void scannerCalls(Scanner s, int calls) {
        for (int i = 0; i < calls; i++) {
            int k = pick(30);
            String out;
            try {
                if (k < 2) {
                    out = "hasNext " + s.hasNext();
                } else if (k < 6) {
                    out = "next " + esc(s.next());
                } else if (k < 7) {
                    out = "hasNextLine " + s.hasNextLine();
                } else if (k < 9) {
                    out = "nextLine " + esc(s.nextLine());
                } else if (k < 11) {
                    out = "hasNextInt " + s.hasNextInt();
                } else if (k < 13) {
                    out = "nextInt " + s.nextInt();
                } else if (k == 13) {
                    out = "hasNextLong " + s.hasNextLong();
                } else if (k == 14) {
                    out = "nextLong " + s.nextLong();
                } else if (k == 15) {
                    out = "hasNextShort " + s.hasNextShort();
                } else if (k == 16) {
                    out = "nextShort " + s.nextShort();
                } else if (k == 17) {
                    out = "hasNextByte " + s.hasNextByte();
                } else if (k == 18) {
                    out = "nextByte " + s.nextByte();
                } else if (k == 19) {
                    out = "hasNextDouble " + s.hasNextDouble();
                } else if (k == 20) {
                    out = "nextDouble " + s.nextDouble();
                } else if (k == 21) {
                    out = "hasNextFloat " + s.hasNextFloat();
                } else if (k == 22) {
                    out = "nextFloat " + s.nextFloat();
                } else if (k == 23) {
                    out = "hasNextBoolean " + s.hasNextBoolean();
                } else if (k == 24) {
                    out = "nextBoolean " + s.nextBoolean();
                } else if (k == 25) {
                    int[] radices = {2, 8, 10, 16, 36, 1, 37};
                    int r = radices[pick(radices.length)];
                    if (pick(2) == 0) out = "hasNextInt(" + r + ") " + s.hasNextInt(r);
                    else out = "nextInt(" + r + ") " + s.nextInt(r);
                } else if (k == 26) {
                    Scanner x = s.useDelimiter(DELIMS[pick(DELIMS.length)]);
                    out = "useDelimiter " + (x == s);
                } else if (k == 27) {
                    Scanner x = s.useLocale(Locale.US);
                    out = "useLocale " + (x == s);
                } else if (k == 28 && i > 0) {
                    s.close();
                    out = "close";
                } else if (k == 29 && i > 0) {
                    s.close();
                    out = "close";
                } else {
                    out = "next " + esc(s.next());
                }
            } catch (Throwable t) {
                out = ex(t);
            }
            System.out.println("S " + out);
        }
    }

    static void scannerFor(String t) {
        int kind = pick(12);
        Scanner s;
        if (kind < 5) {
            s = new Scanner(t);
        } else if (kind < 8) {
            byte[] b = t.getBytes(StandardCharsets.UTF_8);
            s = new Scanner(new ByteArrayInputStream(b), "UTF-8");
        } else if (kind < 10) {
            byte[] b = t.getBytes(StandardCharsets.UTF_8);
            s = new Scanner(new SlowInput(b, 1 + pick(4), pick(2) == 0));
        } else if (kind == 10) {
            byte[] b = t.getBytes(StandardCharsets.UTF_8);
            SlowInput in = new SlowInput(b, 1 + pick(3), pick(2) == 0);
            s = new Scanner(new InputStreamReader(in, StandardCharsets.UTF_8));
        } else {
            s = new Scanner(new StringSlowReader(t));
        }
        int calls = 4 + pick(7);
        scannerCalls(s, calls);
        if (pick(4) == 0) {
            try {
                s.close();
                System.out.println("S closed " + oneMore(s));
            } catch (Throwable e) {
                System.out.println("S closedEx " + ex(e));
            }
        }
    }
    static class StringSlowReader extends Reader {
        private final String s;
        private final int max;
        private final boolean avail;
        private int at;
        StringSlowReader(String s) {
            this.s = s;
            max = 1 + pick(3);
            avail = pick(2) == 0;
        }
        public int read(char[] b, int off, int len) {
            if (at >= s.length()) return -1;
            int n = s.length() - at;
            if (n > len) n = len;
            if (n > max) n = max;
            for (int i = 0; i < n; i++) b[off + i] = s.charAt(at + i);
            at += n;
            return n;
        }
        public void close() { }
    }
    static String oneMore(Scanner s) {
        try {
            return "hasNext " + s.hasNext();
        } catch (Throwable t) {
            return ex(t);
        }
    }

    static void readerCalls(BufferedReader r, int calls) {
        char[] buf = new char[12];
        for (int i = 0; i < calls; i++) {
            int k = pick(10);
            String out;
            try {
                if (k < 2) {
                    out = "read " + (int) r.read();
                } else if (k < 5) {
                    int off = pick(4), len = pick(8);
                    int n = r.read(buf, off, len);
                    out = "readArr " + n + " " + esc(n < 0 ? "" : new String(buf, off, n));
                } else if (k < 7) {
                    String l = r.readLine();
                    out = "readLine " + (l == null ? "null" : esc(l));
                } else if (k == 7) {
                    out = "skip " + r.skip(pick(9) - 1);
                } else if (k == 8) {
                    out = "ready " + r.ready();
                } else {
                    r.close();
                    out = "close";
                }
            } catch (Throwable t) {
                out = ex(t);
            }
            System.out.println("R " + out);
        }
        if (pick(5) == 0) {
            String out;
            try {
                out = "end " + r.read();
            } catch (Throwable t) {
                out = ex(t);
            }
            System.out.println("R " + out);
        }
    }

    static void bufferedFor(String t) {
        int kind = pick(15);
        Reader in;
        if (kind < 3) {
            in = new StringReader(t);
        } else if (kind < 6) {
            in = new InputStreamReader(new ByteArrayInputStream(t.getBytes(StandardCharsets.UTF_8)), StandardCharsets.UTF_8);
        } else if (kind < 9) {
            byte[] b = t.getBytes(StandardCharsets.UTF_8);
            in = new InputStreamReader(new SlowInput(b, 1 + pick(3), pick(2) == 0), StandardCharsets.UTF_8);
        } else if (kind < 12) {
            in = new SlowReader(t, 1 + pick(3), pick(2) == 0);
        } else if (kind == 12) {
            Charset cs = pick(2) == 0 ? StandardCharsets.ISO_8859_1 : StandardCharsets.US_ASCII;
            in = new InputStreamReader(new ByteArrayInputStream(t.getBytes(cs)), cs);
        } else if (kind == 13) {
            Charset cs = pick(2) == 0 ? StandardCharsets.UTF_16 : (pick(2) == 0 ? StandardCharsets.UTF_16BE : StandardCharsets.UTF_16LE);
            in = new InputStreamReader(new ByteArrayInputStream(t.getBytes(cs)), cs);
        } else {
            byte[] b = t.getBytes(StandardCharsets.UTF_8);
            in = new InputStreamReader(new ByteArrayInputStream(b));
        }
        int size = pick(3) == 0 ? pick(4) + 1 : 8192;
        BufferedReader r = new BufferedReader(in, size);
        readerCalls(r, 3 + pick(6));
    }

    static void directCalls(String t) {
        int kind = pick(4);
        if (kind == 0) {
            byte[] b = t.getBytes(StandardCharsets.UTF_8);
            ByteArrayInputStream in = new ByteArrayInputStream(b);
            byte[] buf = new byte[6];
            for (int i = 0; i < 5; i++) {
                int k = pick(6);
                String out;
                try {
                    if (k == 0) out = "bai read " + in.read();
                    else if (k < 3) {
                        int off = pick(2), len = pick(5);
                        int n = in.read(buf, off, len);
                        out = "bai readArr " + n + " " + esc(n < 0 ? "" : new String(buf, off, n));
                    } else if (k == 3) out = "bai skip " + in.skip(pick(7) - 1);
                    else if (k == 4) out = "bai avail " + in.available();
                    else {
                        if (pick(2) == 0) {
                            in.mark(100);
                            out = "bai mark";
                        } else {
                            in.reset();
                            out = "bai reset " + (char) in.read();
                        }
                    }
                } catch (Throwable e) {
                    out = ex(e);
                }
                System.out.println("B " + out);
            }
        } else if (kind == 1) {
            StringReader in = new StringReader(t);
            char[] buf = new char[6];
            for (int i = 0; i < 5; i++) {
                int k = pick(6);
                String out;
                try {
                    if (k == 0) out = "sr read " + (int) in.read();
                    else if (k < 3) {
                        int off = pick(2), len = pick(5);
                        int n = in.read(buf, off, len);
                        out = "sr readArr " + n + " " + esc(n < 0 ? "" : new String(buf, off, n));
                    } else if (k == 3) out = "sr skip " + in.skip(pick(7) - 1);
                    else if (k == 4) out = "sr ready " + in.ready();
                    else {
                        if (pick(2) == 0) {
                            in.mark(100);
                            out = "sr mark";
                        } else {
                            in.reset();
                            out = "sr reset " + (int) in.read();
                        }
                    }
                } catch (Throwable e) {
                    out = ex(e);
                }
                System.out.println("B " + out);
            }
        } else if (kind == 2) {
            byte[] b = t.getBytes(StandardCharsets.UTF_8);
            InputStreamReader in = new InputStreamReader(new ByteArrayInputStream(b), StandardCharsets.UTF_8);
            char[] buf = new char[6];
            for (int i = 0; i < 5; i++) {
                int k = pick(4);
                String out;
                try {
                    if (k == 0) out = "isr read " + (int) in.read();
                    else if (k == 1) out = "isr ready " + in.ready();
                    else if (k == 2) {
                        int n = in.read(buf, 0, 4);
                        out = "isr readArr " + n + " " + esc(n < 0 ? "" : new String(buf, 0, n));
                    } else out = "isr skip " + in.skip(pick(5) - 1);
                } catch (Throwable e) {
                    out = ex(e);
                }
                System.out.println("B " + out);
            }
        } else {
            byte[] b = t.getBytes(StandardCharsets.UTF_8);
            SlowInput in = new SlowInput(b, 1 + pick(3), pick(2) == 0);
            byte[] buf = new byte[6];
            for (int i = 0; i < 5; i++) {
                int k = pick(5);
                String out;
                try {
                    if (k == 0) out = "in read " + in.read();
                    else if (k < 3) {
                        int off = pick(2), len = pick(5);
                        int n = in.read(buf, off, len);
                        out = "in readArr " + n + " " + esc(new String(buf, off, n < 0 ? 0 : n));
                    } else if (k == 3) out = "in skip " + in.skip(pick(7) - 1);
                    else out = "in avail " + in.available();
                } catch (Throwable e) {
                    out = ex(e);
                }
                System.out.println("B " + out);
            }
        }
    }

    static void edges() {
        String[] texts = {"", " ", "abc", "1,234", "1,5", "2147483648 z", "128 z", "32768 z", "1e400", "\u0665.\u0665", "a\r\nb", "a\r", "a\u2028b"};
        for (int i = 0; i < texts.length; i++) {
            String t = texts[i];
            Scanner s = new Scanner(t);
            for (int k = 0; k < 9; k++) {
                String out;
                try {
                    if (k == 0) out = "e hasNextInt " + s.hasNextInt();
                    else if (k == 1) out = "e nextInt " + s.nextInt();
                    else if (k == 2) out = "e nextLine " + esc(s.nextLine());
                    else if (k == 3) out = "e hasNextLine " + s.hasNextLine();
                    else if (k == 4) out = "e nextDouble " + s.nextDouble();
                    else if (k == 5) out = "e nextBoolean " + s.nextBoolean();
                    else if (k == 6) out = "e nextByte " + s.nextByte();
                    else if (k == 7) out = "e next " + esc(s.next());
                    else out = "e hasNext " + s.hasNext();
                } catch (Throwable e) {
                    out = ex(e);
                }
                System.out.println(out);
            }
        }
        try { new Scanner((String) null); System.out.println("null ok?"); } catch (Throwable e) { System.out.println("edge " + ex(e)); }
        try { new Scanner(new ByteArrayInputStream(new byte[0]), "bogus"); } catch (Throwable e) { System.out.println("edge " + ex(e)); }
        try { new Scanner("x").useLocale(null); } catch (Throwable e) { System.out.println("edge " + ex(e)); }
        try { new Scanner("x").useDelimiter((String) null); } catch (Throwable e) { System.out.println("edge " + ex(e)); }
    }

    public static void main(String[] args) {
        edges();
        int texts = 11500;
        for (int i = 0; i < texts; i++) {
            String t = text();
            int kind = pick(10);
            if (kind < 4) scannerFor(t);
            else if (kind < 6) bufferedFor(t);
            else if (kind < 8) {
                scannerFor(t);
                bufferedFor(t);
            } else if (kind == 8) {
                bufferedFor(t);
                scannerFor(t);
            } else directCalls(t);
        }
    }
}
