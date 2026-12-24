// System.out: bytes are collected in a buffer at address BUFFER and written when it is full or the
// program ends. Until there are objects, everything here is static.
class PrintStream {
    static final int BUFFER = 16;
    static final int SIZE = 8192;

    static int used;
    /** The first half of a character that needs two; the second half may come with the next call. */
    static int half;

    static void flush() {
        if (used > 0) Mem.write(1, BUFFER, used);
        used = 0;
    }

    static void put(int b) {
        if (used == SIZE) flush();
        Mem.store8(BUFFER + used, b);
        used++;
    }

    /** A lone half cannot be written; Java prints a question mark. */
    static void settle() {
        if (half != 0) {
            half = 0;
            put('?');
        }
    }

    static void copy(int from, int count) {
        settle();
        if (count > SIZE - used) {
            flush();
            if (count > SIZE) {
                Mem.write(1, from, count);
                return;
            }
        }
        Mem.copy(BUFFER + used, from, count);
        used += count;
    }

    static void print(char x) {
        int c = x;
        if (half != 0 && c >= 0xDC00 && c <= 0xDFFF) {
            c = 0x10000 + (half - 0xD800 << 10) + (c - 0xDC00);
            half = 0;
            put(0xF0 | c >> 18);
            put(0x80 | c >> 12 & 63);
            put(0x80 | c >> 6 & 63);
            put(0x80 | c & 63);
            return;
        }
        settle();
        if (c < 0x80) {
            put(c);
        } else if (c < 0x800) {
            put(0xC0 | c >> 6);
            put(0x80 | c & 63);
        } else if (c >= 0xD800 && c <= 0xDBFF) {
            half = c;
        } else if (c >= 0xDC00 && c <= 0xDFFF) {
            put('?');
        } else {
            put(0xE0 | c >> 12);
            put(0x80 | c >> 6 & 63);
            put(0x80 | c & 63);
        }
    }

    /** A constant is its length in bytes, then its text. The length is negative if a lone half is inside. */
    static void print(String x) {
        int at = Mem.address(x);
        if (at == 0) at = Mem.address("null");
        int n = Mem.load32(at);
        at += 4;
        if (n >= 0) {
            copy(at, n);
            return;
        }
        for (int end = at - n; at < end; ) {
            int b = Mem.load8(at);
            int more = b < 0x80 ? 0 : b < 0xE0 ? 1 : b < 0xF0 ? 2 : 3;
            if (more == 2) {
                print((char) ((b & 15) << 12 | (Mem.load8(at + 1) & 63) << 6 | Mem.load8(at + 2) & 63));
                at += 3;
            } else {
                settle();
                for (; more >= 0; more--) {
                    put(Mem.load8(at));
                    at++;
                }
            }
        }
    }

    static void print(boolean x) {
        print(x ? "true" : "false");
    }

    static void print(int x) {
        copy(Numbers.TEXT, Numbers.text(x));
    }

    static void print(long x) {
        copy(Numbers.TEXT, Numbers.text(x));
    }

    static void print(float x) {
        copy(Numbers.TEXT, Numbers.text(x));
    }

    static void print(double x) {
        copy(Numbers.TEXT, Numbers.text(x));
    }

    static void println() {
        settle();
        put('\n');
    }

    static void println(boolean x) {
        print(x);
        println();
    }

    static void println(char x) {
        print(x);
        println();
    }

    static void println(int x) {
        print(x);
        println();
    }

    static void println(long x) {
        print(x);
        println();
    }

    static void println(float x) {
        print(x);
        println();
    }

    static void println(double x) {
        print(x);
        println();
    }

    static void println(String x) {
        print(x);
        println();
    }
}
