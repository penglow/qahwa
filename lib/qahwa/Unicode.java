package qahwa;

// What Java knows about characters outside ASCII. The texts in `Tables` are read when they are first needed.
class Unicode {
    // The table being read, and the place in it.
    static Chars from;
    static int at, end;

    static void open(String table) {
        from = table.text();
        at = 0;
        end = table.length;
    }

    static int read() {
        int c = Mem.get(from, at) - 35;
        at++;
        if (c > 57) c--;
        return c < 60 ? c : c + 30 * read();
    }

    static int digit(int c) {
        open(Tables.DIGITS);
        for (int zero = 0; at < end; zero += 10) {
            zero += read();
            if (c < zero + 10) return c < zero ? -1 : c - zero;
        }
        return -1;
    }

    // The value of a number that is no digit: -1 if it is none, -2 if it is not a whole number.
    static int number(int c) {
        open(Tables.NUMBERS);
        for (int start = 0; at < end; ) {
            start += read();
            int n = read(), v = read();
            if (c < start) return -1;
            if (c < start + n) {
                boolean round = (v & 1) != 0;
                v = (v >> 1) - 2;
                if (v < 0) return v;
                for (; start < c; start++) {
                    int unit = 1;
                    while (round && v / unit >= 10) unit *= 10;
                    v += unit;
                }
                return v;
            }
            start += n;
        }
        return -1;
    }

    // Where each run starts, * 4, plus its kind.
    static int[] letters;
    static int letterRuns;

    // 1 for a letter, 2 for other alphabetic characters.
    static int letter(int c) {
        if (letters == null) {
            open(Tables.LETTERS);
            int[] all = new int[end + 1];
            int start = 0, kind = 0, runs = 0;
            while (at < end) {
                int x = read();
                start += x >> 1;
                kind = (x & 1) != 0 ? kind == 2 ? 1 : 2 : kind == 0 ? 1 : 0;
                runs++;
                all[runs] = start * 4 + kind;
            }
            letterRuns = runs;
            letters = all;
        }
        return letters[last(letters, letterRuns, c * 4 + 3)] & 3;
    }

    // The last of `n + 1` places in ascending order with a number up to `x`.
    static int last(int[] a, int n, int x) {
        int low = 0;
        while (low < n) {
            int middle = low + n + 1 >>> 1;
            if (a[middle] <= x) low = middle; else n = middle - 1;
        }
        return low;
    }

    // Runs with the same answers: where they start, how long they are, and the place of the answers.
    static int[] starts, lengths, kinds, answers;
    static int runs;

    // 0: 1 for upper case and 2 for lower case; 1: what to add for lower case; 2: for upper case.
    static int cased(int c, int what) {
        if (starts == null) readCases();
        int run = last(starts, runs, c);
        int i = c - starts[run], kind = kinds[run];
        if (i >= lengths[run]) return 0;
        // Pairs of an upper case letter and its lower case.
        if (kind == 0) return (i & 1) == 0 ? what == 2 ? 0 : 1 : what == 0 ? 2 : what == 1 ? 0 : -1;
        return answers[kind + what];
    }

    static void readCases() {
        open(Tables.CASES);
        // The stack can be full in here, so the fields change when all is ready.
        int[] first = new int[end / 3], size = new int[end / 3], kinds = new int[end / 3], answers = new int[end];
        int start = 0, known = 0, runs = 0;
        while (at < end) {
            runs++;
            start += read();
            first[runs] = start;
            start += size[runs] = read();
            int kind = read();
            kinds[runs] = 3 * kind;
            if (kind > known) {
                known = kind;
                answers[3 * kind] = read();
                for (int i = 1; i < 3; i++) {
                    int x = read();
                    answers[3 * kind + i] = (x & 1) != 0 ? -(x + 1 >> 1) : x >> 1;
                }
            }
        }
        Unicode.runs = runs;
        lengths = size;
        Unicode.kinds = kinds;
        Unicode.answers = answers;
        starts = first;
    }

    // For comparing without regard to case.
    static int fold(int c) {
        return Character.toLowerCase(Character.toUpperCase(c));
    }

    static String lower(String s) {
        int n = s.length, i = 0;
        Chars c = s.text();
        StringBuilder b = null;
        while (i < n) {
            int x = Text.codePoint(c, i, n), y = Character.toLowerCase(x), size = x > 0xFFFF ? 2 : 1;
            if (x == 0x3A3 && ends(c, i, n)) y = 0x3C2;
            // The JDK makes a new string as soon as it meets a half or a pair of halves.
            if ((x != y || x > 0xFFFF || x >>> 11 == 27) && b == null) {
                b = new StringBuilder(n);
                b.append(c, 0, i);
            }
            if (b != null) {
                b.appendCodePoint(y);
                if (x == 0x130) b.append('\u0307');
            }
            i += size;
        }
        return b == null ? s : b.toString();
    }

    // A sigma has another form at the end of a word: a letter with case comes before it in the word, and none after it.
    static boolean ends(Chars c, int i, int n) {
        return word(c, i, n, -1) && !word(c, i, n, 1);
    }

    static boolean word(Chars c, int i, int n, int step) {
        while (true) {
            i += step;
            if (i < 0 || i >= n) return false;
            int x = Mem.get(c, i);
            if (x >>> 11 == 27) {
                // Half of a pair: look at the whole.
                if (step < 0 && i > 0) i--;
                x = Text.codePoint(c, i, n);
                if (step > 0) i++;
            }
            if (x >= 0x300 && x <= 0x36F || x >= 0x1AB0 && x <= 0x1AFF || x >= 0x1DC0 && x <= 0x1DFF || x >= 0x20D0 && x <= 0x20FF
                || x >= 0xFE00 && x <= 0xFE0F || x >= 0xFE20 && x <= 0xFE2F || x == 0xAD || x == 0x93C || x == 0x903
                || x >= 0x200B && x <= 0x200F || x >= 0x202A && x <= 0x202E || x >= 0x2060 && x <= 0x206F || x == 0xFEFF) continue;
            if (Character.isLetter(x) && (x < 128 || cased(x, 0) != 0 || cased(x, 1) != 0) && !small(x) || x >= 0x2160 && x < 0x2180 || step > 0 && x == 0x345) return true;
            if (Character.isLetter(x) || Character.isAlphabetic(x) || Character.getNumericValue(x) != -1) continue;
            // Some signs belong to a word if letters are on both sides, or digits.
            boolean always = x == '\'' || x == '.', letters = always || x == '_' || x == '-' || x == '"' || x == 0xAD, digits = always || x == ',';
            if (!letters && !digits || i == 0 || i == n - 1) return false;
            char a = Mem.get(c, i - 1), b = Mem.get(c, i + 1);
            if (!(letters && Character.isLetter(a) && Character.isLetter(b) || digits && Character.isDigit(a) && Character.isDigit(b))) return false;
        }
    }

    static boolean small(int c) {
        open(Tables.SMALL);
        for (int x = 0; at < end; ) {
            x += read();
            if (c < x) return false;
            x += read();
            if (c < x) return true;
        }
        return false;
    }

    static String upper(String s) {
        int n = s.length;
        Chars c = s.text();
        StringBuilder b = null;
        for (int i = 0; i < n; ) {
            int x = Text.codePoint(c, i, n), y = Character.toUpperCase(x);
            // The characters that become more than one lie in these ranges.
            boolean longer = x >= 0xDF && x <= 0xFB17 && (x <= 0x3B0 || x >= 0x587 && x <= 0x587 || x >= 0x1E96 && x < 0x2000 || x >= 0xFB00) && longer(x);
            if ((x != y || longer || x == 0x130 || x > 0xFFFF || x >>> 11 == 27) && b == null) {
                b = new StringBuilder(n + 4);
                b.append(c, 0, i);
            }
            if (longer) {
                for (int m = read(); m > 0; m--) b.append((char) read());
            } else if (b != null) {
                b.appendCodePoint(y);
            }
            i += x > 0xFFFF ? 2 : 1;
        }
        return b == null ? s : b.toString();
    }

    // Goes to the place in the table where the upper case of `c` is, if it is there.
    static boolean longer(int c) {
        open(Tables.LONGER);
        for (int x = 0; at < end; ) {
            x += read();
            if (x >= c) return x == c;
            for (int m = read(); m > 0; m--) read();
        }
        return false;
    }
}
