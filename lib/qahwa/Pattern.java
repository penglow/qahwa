package qahwa;

// Regular expressions, as far as `split` needs them: characters, `.`, escapes, classes, groups, `|`, `*`, `+`, `?`,
// `{n,m}`, their lazy forms, `^`, `$`, `\b`, looking ahead and back. No back references, flags, or `&&` in classes.
class SmallPattern {
    static final int CHAR = 0, ANY = 1, KIND = 2, CLASS = 3, SPLIT = 4, LAZY = 5, JUMP = 6, BEGIN = 7, END = 8, WORD = 9, NOT_WORD = 10;
    // Looking ahead, not ahead, back, not back: the argument leads to the code behind it.
    static final int LOOK = 11, DONE = 15, MARK = 16;

    final Chars text;
    final int end;
    // The place in the pattern.
    int at;
    // Three numbers for each step: what, its argument, and the number of a SPLIT or LAZY.
    int[] code = new int[48];
    int size, splits, groups;
    // Can something match a character of two units, or half of one? Then no match starts inside of a pair that did not
    // match.
    boolean wide;
    boolean marks, fold;
    // Where the groups of the last match start and end, and what they were before each backtracking step.
    int[] capStart, capEnd, undo, backLog, touched;
    int undoN, touch;

    SmallPattern(Chars text, int end) {
        this(text, end, false);
    }

    SmallPattern(Chars text, int end, boolean marks) {
        this.text = text;
        this.end = end;
        this.marks = marks;
        while (end - at >= 4 && Mem.get(text, at) == '(' && Mem.get(text, at + 1) == '?' && Mem.get(text, at + 2) == 'i' && Mem.get(text, at + 3) == ')') {
            fold = true;
            at += 4;
        }
        choice();
        if (at < end) refuse();
        add(DONE, 0);
        for (int i = 0; i < size; i += 3) {
            if (code[i] == SPLIT || code[i] == LAZY) {
                code[i + 2] = splits;
                splits++;
            }
        }
        if (marks) {
            capStart = new int[groups + 1];
            capEnd = new int[groups + 1];
            backLog = new int[16];
        }
    }

    // Does a replacement name a numbered group other than the whole match?
    static boolean refer(String by) {
        for (int i = 0; i < by.length(); i++) {
            if (by.charAt(i) != '$' || i + 1 == by.length()) continue;
            char c = by.charAt(i + 1);
            if (c >= '1' && c <= '9') return true;
            if (c == '0' && i + 2 < by.length() && by.charAt(i + 2) >= '0' && by.charAt(i + 2) <= '9') return true;
        }
        return false;
    }

    void refuse() {
        Fail.raise(new UnsupportedOperationException("Qahwa does not support this regular expression yet: " + String.part(text, 0, end)), "");
    }

    int peek() {
        return at < end ? Mem.get(text, at) : -1;
    }

    boolean take(char c) {
        if (peek() != c) return false;
        at++;
        return true;
    }

    int point() {
        if (at >= end) refuse();
        int c = Text.codePoint(text, at, end);
        at += c > 0xFFFF ? 2 : 1;
        wide |= c >>> 11 == 27 || c > 0xFFFF;
        return c;
    }

    void room(int n) {
        if (size + n > 30000) refuse();
        if (size + n > code.length) {
            int[] a = new int[2 * (size + n)];
            for (int i = 0; i < size; i++) a[i] = code[i];
            code = a;
        }
    }

    void add(int what, int argument) {
        room(3);
        code[size] = what;
        code[size + 1] = argument;
        size += 3;
    }

    // Puts a step in front of the code from `i` on. All arguments that are places are distances, so code can move.
    void put(int i, int what, int argument) {
        room(3);
        for (int j = size - 1; j >= i; j--) code[j + 3] = code[j];
        code[i] = what;
        code[i + 1] = argument;
        size += 3;
    }

    void choice() {
        int start = size;
        while (at < end && peek() != '|' && peek() != ')') item();
        if (take('|')) {
            put(start, SPLIT, size + 6 - start);
            int jump = size;
            add(JUMP, 0);
            choice();
            code[jump + 1] = size - jump;
        }
    }

    void item() {
        int start = size;
        int c = point();
        if (c == '(') {
            int look = -1, g = 0;
            if (take('?')) {
                boolean back = take('<');
                if (take('=')) look = 0;
                else if (take('!')) look = 1;
                else if (back || !take(':')) refuse();
                if (back) look += 2;
            } else {
                groups++;
                g = groups;
            }
            if (look >= 0) add(LOOK + look, 0);
            else if (marks) add(MARK, g);
            choice();
            if (!take(')')) refuse();
            if (look >= 0) {
                int limit = 0;
                boolean loop = false;
                for (int k = start + 3; k < size; k += 3) {
                    if (code[k] <= CLASS) limit += code[k] == CHAR && code[k + 1] > 0xFFFF ? 2 : 1;
                    else if (code[k] == JUMP && code[k + 1] < 0) loop = true;
                }
                add(DONE, 0);
                code[start + 1] = size - start;
                code[start + 2] = loop ? -1 : limit;
            } else if (marks) add(MARK, -g);
        } else if (c == '[') {
            add(CLASS, at);
            in(-1);
        } else if (c == '.') {
            add(ANY, 0);
        } else if (c == '^') {
            add(BEGIN, 0);
        } else if (c == '$') {
            add(END, 0);
        } else if (c == '\\') {
            c = point();
            if (c == 'b' || c == 'B') add(c == 'b' ? WORD : NOT_WORD, 0);
            else if (c == 'Q') {
                boolean any = false;
                while (at < end) {
                    if (peek() == '\\' && at + 1 < end && Mem.get(text, at + 1) == 'E') {
                        at += 2;
                        break;
                    }
                    start = size;
                    add(CHAR, point());
                    any = true;
                }
                if (!any) return;
            } else if (c == 'R') lineBreak();
            else if (c == 'A') add(BEGIN, 0);
            else if (c == 'z') add(END, 2);
            else if (c == 'Z') add(END, 0);
            else if (kind(c)) {
                add(KIND, c);
                wide |= c < 'a';
            }
            else add(CHAR, escape(c));
        } else if (c == '*' || c == '+' || c == '?' || c == '{') {
            refuse();
        } else {
            add(CHAR, c);
        }
        while (true) {
            int low = 0, high = -1;
            if (take('?')) {
                high = 1;
            } else if (take('+')) {
                low = 1;
            } else if (take('{')) {
                low = count();
                if (take(',')) {
                    if (peek() != '}') high = count();
                } else {
                    high = low;
                }
                if (!take('}') || high >= 0 && high < low) refuse();
            } else if (!take('*')) {
                return;
            }
            if (peek() == '+') refuse();
            repeat(start, low, high, take('?') ? LAZY : SPLIT);
            c = peek();
            if (c == '*' || c == '+' || c == '?' || c == '{') refuse();
        }
    }

    int count() {
        int n = 0, from = at;
        while (peek() >= '0' && peek() <= '9' && n < 10000) n = 10 * n + point() - '0';
        if (at == from) refuse();
        return n;
    }

    // The code from `start` on, `low` to `high` times, or without an end if `high` is -1.
    void repeat(int start, int low, int high, int split) {
        int n = size - start, from = size;
        room(n);
        for (int i = 0; i < low; i++) copy(start, n);
        if (high < 0) {
            add(split, n + 6);
            copy(start, n);
            add(JUMP, -n - 3);
        } else {
            for (int i = low; i < high; i++) {
                add(split, (high - i) * (n + 3));
                copy(start, n);
            }
        }
        // Take the first one out.
        for (int i = from; i < size; i++) code[i - n] = code[i];
        size -= n;
    }

    void copy(int from, int n) {
        room(n);
        for (int i = 0; i < n; i++) code[size + i] = code[from + i];
        size += n;
    }

    // \r\n, or a single line break: outside of a loop the first branch can be given up for the second on backtracking.
    void lineBreak() {
        int start = size;
        add(CHAR, '\r');
        add(CHAR, '\n');
        put(start, SPLIT, size + 6 - start);
        add(JUMP, 0);
        int jump = size - 3;
        int c = peek();
        if (c == '*' || c == '+' || c == '?' || c == '{') {
            // Each round of a loop keeps what it took: \r\n is not given up for \r.
            add(LOOK + 1, 12);
            add(CHAR, '\r');
            add(CHAR, '\n');
            add(DONE, 0);
        }
        add(KIND, 'v');
        code[jump + 1] = size - jump;
    }

    // Is `\c` a kind of characters?
    static boolean kind(int c) {
        c |= 32;
        return c == 'd' || c == 's' || c == 'w' || c == 'h' || c == 'v';
    }

    static boolean horizontal(int c) {
        return c == ' ' || c == '\t' || c == 0xA0 || c == 0x1680 || c == 0x180E || c >= 0x2000 && c <= 0x200A || c == 0x202F || c == 0x205F || c == 0x3000;
    }

    static boolean vertical(int c) {
        return c >= 0x0A && c <= 0x0D || c == 0x85 || c == 0x2028 || c == 0x2029;
    }

    // The character that `\c` means.
    int escape(int c) {
        if (c == 't') return '\t';
        if (c == 'n') return '\n';
        if (c == 'r') return '\r';
        if (c == 'f') return '\f';
        if (c == 'u' || c == 'x') {
            int x = hex(c == 'u' ? 4 : 2), from = at;
            wide |= x >>> 11 == 27;
            if (c == 'u' && x >>> 10 == 54 && take('\\') && take('u')) {
                int y = hex(4);
                if (y >>> 10 == 55) return Character.toCodePoint((char) x, (char) y);
            }
            at = from;
            return x;
        }
        if (c < 128 && Character.isLetterOrDigit(c)) refuse();
        return c;
    }

    int hex(int digits) {
        int x = 0;
        for (; digits > 0; digits--) {
            int d = Character.digit(point(), 16);
            if (d < 0) refuse();
            x = 16 * x + d;
        }
        return x;
    }

    static boolean isKind(int kind, int c) {
        boolean is = kind == 'd' || kind == 'D' ? c >= '0' && c <= '9'
            : kind == 's' || kind == 'S' ? c == ' ' || c >= 9 && c <= 13
            : kind == 'h' || kind == 'H' ? horizontal(c)
            : kind == 'v' || kind == 'V' ? vertical(c)
            : c < 128 && (c == '_' || Character.isLetterOrDigit(c));
        return is == (kind >= 'a');
    }

    static boolean same(int a, int b) {
        return a == b || (a | 32) == (b | 32) && (a | 32) >= 'a' && (a | 32) <= 'z';
    }

    // Reads a class whose `[` was just taken, and says whether `c` is in it.
    boolean in(int c) {
        boolean not = take('^'), is = false;
        wide |= not;
        int d = fold && (c >= 'A' && c <= 'Z' || c >= 'a' && c <= 'z') ? c ^ 32 : c;
        int first = at;
        while (at == first || peek() != ']') {
            int low = point();
            if (low == '[' || low == '&' && peek() == '&') refuse();
            if (low == '\\') {
                low = point();
                if (kind(low)) {
                    is |= isKind(low, c);
                    wide |= low < 'a';
                    continue;
                }
                low = escape(low);
            }
            int high = low;
            if (peek() == '-' && at + 1 < end && Mem.get(text, at + 1) != ']') {
                at++;
                high = point();
                if (high == '[') refuse();
                if (high == '\\') high = escape(point());
                if (high < low) refuse();
            }
            is |= c >= low && c <= high || d != c && d >= low && d <= high;
        }
        at++;
        return is != not;
    }

    // The places to come back to: a step and a place in the string.
    int[] back = new int[32];
    Chars string;
    int length;
    // Did a `$` find the end of the string?
    boolean ended;

    static boolean line(int c) {
        return c == '\n' || c == '\r' || c == 0x85 || c == 0x2028 || c == 0x2029;
    }

    boolean word(int i) {
        return i >= 0 && i < length && isKind('w', Mem.get(string, i));
    }

    void save(int g) {
        if (undo == null) undo = new int[48];
        else if (undoN * 3 + 3 > undo.length) {
            int[] a = new int[2 * undo.length];
            for (int i = 0; i < undoN * 3; i++) a[i] = undo[i];
            undo = a;
        }
        undo[undoN * 3] = g;
        undo[undoN * 3 + 1] = capStart[g];
        undo[undoN * 3 + 2] = capEnd[g];
        undoN++;
    }

    void rollback(int n) {
        while (undoN > n) {
            undoN--;
            int k = undoN * 3, g = undo[k];
            capStart[g] = undo[k + 1];
            capEnd[g] = undo[k + 2];
        }
    }

    // A lookaround's captures stay when its inner match worked, even if what follows fails.
    void commit(int n) {
        if (undoN == n) return;
        if (touched == null) touched = new int[groups + 1];
        if (++touch == 0) {
            for (int i = 0; i < touched.length; i++) touched[i] = 0;
            touch = 1;
        }
        for (int j = n; j < undoN; j++) touched[undo[j * 3]] = touch;
        for (int k = 0; k < n; k++) {
            int g = undo[k * 3];
            if (touched[g] == touch) {
                undo[k * 3 + 1] = capStart[g];
                undo[k * 3 + 2] = capEnd[g];
            }
        }
        undoN = n;
    }

    // Where a match that starts at `i` ends, or -1. `seen` notes which split was tried at which place: trying it again
    // cannot succeed, or it is a loop that did not get further. `must` is where the match has to end, or -1.
    int match(int p, int i, boolean[] seen, int must) {
        int bottom = depth, logBottom = undoN;
        while (true) {
            int what = code[p], x = code[p + 1];
            boolean ok = true;
            if (what <= CLASS) {
                ok = i < length;
                if (ok) {
                    int c = Mem.get(string, i);
                    if (c >>> 10 == 54) c = Text.codePoint(string, i, length);
                    if (what == CHAR) {
                        ok = c == x || fold && same(c, x);
                    } else if (what == ANY) {
                        ok = !line(c);
                    } else if (what == KIND) {
                        ok = isKind(x, c);
                    } else {
                        at = x;
                        ok = in(c);
                    }
                    i += c > 0xFFFF ? 2 : 1;
                }
                p += 3;
            } else if (what == SPLIT || what == LAZY) {
                int mark = i * splits + code[p + 2];
                // A loop ends with a jump back to it.
                boolean loop = code[p + x - 3] == JUMP && code[p + x - 2] == 3 - x;
                if (seen[mark]) {
                    ok = loop;
                    p += x;
                } else {
                    seen[mark] = true;
                    if (i > reach) reach = i;
                    if (depth + 2 > back.length) {
                        int[] a = new int[2 * back.length];
                        for (int j = 0; j < depth; j++) a[j] = back[j];
                        back = a;
                        if (capStart != null) {
                            int[] l = new int[a.length / 2];
                            for (int j = 0; j < (depth >> 1); j++) l[j] = backLog[j];
                            backLog = l;
                        }
                    }
                    back[depth] = what == SPLIT ? p + x : p + 3;
                    back[depth + 1] = i;
                    if (capStart != null) backLog[depth >> 1] = undoN;
                    depth += 2;
                    p += what == SPLIT ? 3 : x;
                }
            } else if (what == JUMP) {
                p += x;
            } else if (what == DONE) {
                ok = must < 0 || i == must;
                if (ok) {
                    depth = bottom;
                    return i;
                }
            } else {
                if (what == BEGIN) ok = i == 0;
                else if (what == END) {
                    ok = x == 2 ? i == length
                        : i == length || i == length - 1 && line(Mem.get(string, i)) && !(i > 0 && Mem.get(string, i) == '\n' && Mem.get(string, i - 1) == '\r') || i == length - 2 && Mem.get(string, i) == '\r' && Mem.get(string, i + 1) == '\n';
                    ended |= ok;
                }
                else if (what == WORD || what == NOT_WORD) ok = word(i - 1) != word(i) == (what == WORD);
                else if (what == MARK) {
                    if (capStart != null) {
                        int g = x;
                        if (g > 0) {
                            save(g);
                            capStart[g] = i;
                            capEnd[g] = -1;
                        } else {
                            g = -g;
                            save(g);
                            capEnd[g] = i;
                        }
                    }
                }
                else {
                    int kind = what - LOOK;
                    boolean found = false;
                    int n = code[p + 2];
                    int low = kind < 2 || n < 0 ? 0 : i > n ? i - n : 0;
                    for (int from = i; from >= low && !found; from--) {
                        int before = undoN;
                        found = match(p + 3, from, table(), kind < 2 ? -1 : i) >= 0;
                        if (found && capStart != null) commit(before);
                        if (kind < 2) break;
                    }
                    ok = found == ((kind & 1) == 0);
                    p += x - 3;
                }
                p += 3;
            }
            if (!ok) {
                if (depth == bottom) {
                    if (capStart != null) rollback(logBottom);
                    return -1;
                }
                depth -= 2;
                p = back[depth];
                i = back[depth + 1];
                if (capStart != null) rollback(backLog[depth >> 1]);
            }
        }
    }

    int depth;
    // The last place in the string with something in `seen`.
    int reach;

    boolean[] table() {
        if ((length + 1L) * splits > 2147483647) refuse();
        return new boolean[(length + 1) * splits];
    }

    String[] split(String s, int limit) {
        string = s.text();
        length = s.length;
        if (limit == 1) return new String[] { s };
        String[] parts = new String[8];
        int n = 0, from = 0, start = 0;
        boolean[] seen = table();
        while (start <= length && (limit <= 0 || n < limit - 1)) {
            int stop = match(0, start, seen, -1);
            if (stop < 0) {
                start += wide && start < length && Text.codePoint(string, start, length) > 0xFFFF ? 2 : 1;
                continue;
            }
            // An empty match at the start gives no empty first part.
            if (stop > 0) {
                parts = more(parts, n);
                parts[n] = s.cut(from, start);
                n++;
                from = stop;
            }
            start = stop == start ? start + 1 : stop;
            for (int i = stop * splits; i < (reach + 1) * splits; i++) seen[i] = false;
        }
        if (from == 0) return new String[] { s };
        parts = more(parts, n);
        parts[n] = s.cut(from, length);
        n++;
        if (limit == 0) while (n > 0 && parts[n - 1].length == 0) n--;
        String[] all = new String[n];
        for (int i = 0; i < n; i++) all[i] = parts[i];
        return all;
    }

    // All matches in `s` or only the first replaced with what `by` says.
    String replace(String s, String by, boolean all) {
        string = s.text();
        length = s.length;
        StringBuilder b = null;
        int from = 0, start = 0;
        boolean fresh = true;
        boolean[] seen = table();
        while (start <= length) {
            if (capStart != null && fresh) {
                for (int i = 1; i <= groups; i++) {
                    capStart[i] = -1;
                    capEnd[i] = -1;
                }
                undoN = 0;
                fresh = false;
            }
            int stop = match(0, start, seen, -1);
            if (stop < 0) {
                start += wide && start < length && Text.codePoint(string, start, length) > 0xFFFF ? 2 : 1;
                continue;
            }
            if (b == null) b = new StringBuilder();
            b.append(s, from, start);
            expand(b, by, s, start, stop);
            from = stop;
            if (!all) break;
            start = stop == start ? start + 1 : stop;
            for (int i = stop * splits; i < (reach + 1) * splits; i++) seen[i] = false;
            fresh = true;
        }
        return b == null ? s : b.append(s, from, length).toString();
    }
    // Writes `by`, where `$0` is the match and a backslash takes the next character as it is.
    private void expand(StringBuilder b, String by, String s, int start, int stop) {
        if (by == null) Fail.nothing("Cannot invoke \"String.length()\" because \"replacement\" is null");
        int n = by.length();
        for (int i = 0; i < n; i++) {
            char c = by.charAt(i);
            if (c == '\\') {
                if (++i == n) Fail.argument("character to be escaped is missing");
                b.append(by.charAt(i));
            } else if (c == '$') {
                if (++i == n) Fail.argument("Illegal group reference: group index is missing");
                c = by.charAt(i);
                if (c == '{') Fail.later("the groups of a regular expression in a replacement");
                if (c < '0' || c > '9') Fail.argument("Illegal group reference");
                int ref = c - '0';
                // More digits belong to the number as long as there is such a group.
                while (i + 1 < n) {
                    char d = by.charAt(i + 1);
                    if (d < '0' || d > '9') break;
                    int next = ref * 10 + d - '0';
                    if (next > groups) break;
                    ref = next;
                    i++;
                }
                if (ref > groups) Fail.bounds("No group " + ref);
                if (ref == 0) b.append(s, start, stop);
                else if (capStart[ref] >= 0) b.append(s, capStart[ref], capEnd[ref]);
            } else {
                b.append(c);
            }
        }
    }

    static String[] more(String[] a, int n) {
        if (n < a.length) return a;
        String[] b = new String[2 * n];
        for (int i = 0; i < n; i++) b[i] = a[i];
        return b;
    }
}
