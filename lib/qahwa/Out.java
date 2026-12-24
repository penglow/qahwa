package qahwa;

// The two output streams. Bytes are collected in a buffer at address BUFFER and written when it is full,
// when the other stream is used, or when the program ends.
class Out {
    static final int BUFFER = 16;
    static final int SIZE = 8192;

    static int used;
    static int stream = 1;
    // The first half of a character that needs two; the second half may come with the next call.
    static int half;
    // The same for the stream that is not in use.
    static int other;

    static void on(int s) {
        if (s == stream) return;
        flush();
        stream = s;
        int h = half;
        half = other;
        other = h;
    }

    static void flush() {
        if (used > 0) Mem.write(stream, BUFFER, used);
        used = 0;
    }

    static void put(int b) {
        if (used == SIZE) flush();
        Mem.store8(BUFFER + used, b);
        used++;
    }

    // A lone half cannot be written; Java prints a question mark.
    static void settle() {
        if (half != 0) {
            half = 0;
            put('?');
        }
    }

    // Text without anything outside ASCII, shorter than the buffer.
    static void copy(int from, int count) {
        settle();
        if (count > SIZE - used) flush();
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

    static void print(String x) {
        String s = Text.of(x);
        print(s.chars(), 0, s.length);
    }

    static void print(Chars c, int from, int to) {
        int i = from, end = BUFFER + SIZE;
        if (half != 0 && i < to) {
            print(Mem.get(c, i));
            i++;
        }
        int at = BUFFER + used;
        for (; i < to; i++) {
            char x = Mem.get(c, i);
            if (x < 0x80 && at < end && half == 0) {
                Mem.store8(at, x);
                at++;
            } else {
                used = at - BUFFER;
                print(x);
                at = BUFFER + used;
            }
        }
        used = at - BUFFER;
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

    static void line() {
        settle();
        put('\n');
    }
}
