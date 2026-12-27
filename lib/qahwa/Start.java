package qahwa;

// What happens before `main`.
class Start {
    // The arguments lie in memory as UTF-8, each with a 0 at its end.
    static String[] arguments(int at, int size) {
        int count = 0;
        for (int i = 0; i < size; i++) if (Mem.load8(at + i) == 0) count++;
        String[] all = new String[count];
        int start = at;
        for (int i = 0; i < count; i++) {
            int end = start;
            while (Mem.load8(end) != 0) end++;
            all[i] = decode(start, end);
            start = end + 1;
        }
        return all;
    }

    // UTF-8 without mistakes.
    static String decode(int at, int end) {
        Chars c = Mem.chars(end - at);
        int n = 0;
        while (at < end) {
            int b = Mem.load8(at);
            int more = b < 0x80 ? 0 : b < 0xE0 ? 1 : b < 0xF0 ? 2 : 3;
            if (more > 0) b &= 63 >> more;
            at++;
            for (; more > 0; more--) {
                b = b << 6 | Mem.load8(at) & 63;
                at++;
            }
            if (b > 0xFFFF) {
                Mem.set(c, n, 0xD800 + (b - 0x10000 >> 10));
                n++;
                b = 0xDC00 + (b & 0x3FF);
            }
            Mem.set(c, n, b);
            n++;
        }
        return new String(c, n);
    }

    // The static fields of the library have no values yet.
    static void error(String s) {
        Out.on(2);
        Out.print(s);
        Out.flush();
    }

    static void refused() {
        error("Exception in thread \"main\" java.lang.InstantiationException\n");
    }

    static void constructor() {
        error("error: no non-private zero argument constructor found\n");
    }
}
