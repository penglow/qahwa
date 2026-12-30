package qahwa;

// Regular expressions, as far as `split` needs them: characters, `.`, escapes, classes, groups, `|`, `*`, `+`, `?`,
// `{n,m}`, their lazy forms, `^`, `$`, `\b`, looking ahead and back. No back references, flags, or `&&` in classes.
class Pattern {
    static final int CHAR = 0, ANY = 1, KIND = 2, CLASS = 3, SPLIT = 4, LAZY = 5, JUMP = 6, BEGIN = 7, END = 8, WORD = 9, NOT_WORD = 10;
    // Looking ahead, not ahead, back, not back: the argument leads to the code behind it.
    static final int LOOK = 11, DONE = 15;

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

    Pattern(Chars text, int end) {
        this.text = text;
        this.end = end;
        choice();
        if (at < end) refuse();
        add(DONE, 0);
        for (int i = 0; i < size; i += 3) {
            if (code[i] == SPLIT || code[i] == LAZY) {
                code[i + 2] = splits;
                splits++;
            }
        }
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
            int look = -1;
            if (take('?')) {
                boolean back = take('<');
                if (take('=')) look = 0;
                else if (take('!')) look = 1;
                else if (back || !take(':')) refuse();
                if (back) look += 2;
            } else {
                groups++;
            }
            if (look >= 0) add(LOOK + look, 0);
            choice();
            if (!take(')')) refuse();
            if (look >= 0) {
                add(DONE, 0);
                code[start + 1] = size - start;
            }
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

    // Is `\c` a kind of characters?
    static boolean kind(int c) {
        c |= 32;
        return c == 'd' || c == 's' || c == 'w';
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
            : c < 128 && (c == '_' || Character.isLetterOrDigit(c));
        return is == (kind >= 'a');
    }

    // Reads a class whose `[` was just taken, and says whether `c` is in it.
    boolean in(int c) {
        boolean not = take('^'), is = false;
        wide |= not;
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
            is |= c >= low && c <= high;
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

    // Where a match that starts at `i` ends, or -1. `seen` notes which split was tried at which place: trying it again
    // cannot succeed, or it is a loop that did not get further. `must` is where the match has to end, or -1.
    int match(int p, int i, boolean[] seen, int must) {
        int bottom = depth;
        while (true) {
            int what = code[p], x = code[p + 1];
            boolean ok = true;
            if (what <= CLASS) {
                ok = i < length;
                if (ok) {
                    int c = Mem.get(string, i);
                    if (c >>> 10 == 54) c = Text.codePoint(string, i, length);
                    if (what == CHAR) {
                        ok = c == x;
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
                    }
                    back[depth] = what == SPLIT ? p + x : p + 3;
                    back[depth + 1] = i;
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
                    ok = i == length || i == length - 1 && line(Mem.get(string, i)) && !(i > 0 && Mem.get(string, i) == '\n' && Mem.get(string, i - 1) == '\r') || i == length - 2 && Mem.get(string, i) == '\r' && Mem.get(string, i + 1) == '\n';
                    ended |= ok;
                }
                else if (what == WORD || what == NOT_WORD) ok = word(i - 1) != word(i) == (what == WORD);
                else {
                    int kind = what - LOOK;
                    boolean found = false;
                    for (int from = i; from >= 0 && !found; from--) {
                        found = match(p + 3, from, table(), kind < 2 ? -1 : i) >= 0;
                        if (kind < 2) break;
                    }
                    ok = found == ((kind & 1) == 0);
                    p += x - 3;
                }
                p += 3;
            }
            if (!ok) {
                if (depth == bottom) return -1;
                depth -= 2;
                p = back[depth];
                i = back[depth + 1];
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
        boolean[] seen = table();
        while (start <= length) {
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
                if (c == '{' || c > '0' && c <= '9') Fail.later("the groups of a regular expression in a replacement");
                if (c != '0') Fail.argument("Illegal group reference");
                // More digits belong to the number as long as there is such a group.
                while (i + 1 < n && (c = by.charAt(i + 1)) >= '0' && c <= '0' + groups && c <= '9') {
                    if (c != '0') Fail.later("the groups of a regular expression in a replacement");
                    i++;
                }
                b.append(s, start, stop);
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
