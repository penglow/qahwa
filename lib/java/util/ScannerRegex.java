package java.util;

// The delimiter of a Scanner that useDelimiter made from a regular expression.
class ScannerRegex implements ScannerDelimiter {
    private final SmallPattern pattern;
    private final boolean empty;

    ScannerRegex(String regex) {
        empty = regex.length() == 0;
        if (empty) {
            pattern = null;
        } else {
            int n = regex.length();
            pattern = new SmallPattern(regex.text(), n);
        }
    }

    private void sync(Scanner s) {
        pattern.string = s.text.value;
        pattern.length = s.text.length();
    }

    private int at(Scanner s, int pos) {
        sync(s);
        pattern.ended = false;
        return pattern.match(0, pos, pattern.table(), -1);
    }

    public boolean token(Scanner s) {
        boolean grew = false;
        while (true) {
            int len = s.text.length();
            int p = s.at;
            if (p >= len) {
                if (!s.more()) return false;
                continue;
            }
            if (empty) {
                s.from = p;
                s.to = p + 1;
                return true;
            }
            int end;
            while (true) {
                sync(s);
                len = s.text.length();
                end = at(s, p);
                if ((end == len || pattern.ended) && !s.end) {
                    if (s.more()) {
                        grew = true;
                        continue;
                    }
                }
                break;
            }
            if (end > p) p = end;
            boolean whole = false;
            while (true) {
                sync(s);
                len = s.text.length();
                if (p >= len) {
                    if (!s.more()) return false;
                    sync(s);
                    len = s.text.length();
                }
                boolean[] seen = pattern.table();
                int q = p;
                pattern.ended = false;
                while (q < len) {
                    sync(s);
                    int stop = pattern.match(0, q, seen, -1);
                    if (pattern.ended && !whole) break;
                    if (q == p && grew && stop > q && stop == len && !s.end) {
                        if (!s.more()) return false;
                        len = s.text.length();
                        continue;
                    }
                    if (stop > q || stop == q && q > p) {
                        s.from = p;
                        s.to = q;
                        return true;
                    }
                    if (pattern.wide && q + 1 < len && Text.codePoint(s.text.value, q, len) > 0xFFFF) q += 2;
                    else q++;
                }
                // Was it only the end of what was read so far?
                if (pattern.ended && !whole) {
                    whole = s.end || !s.more();
                    continue;
                }
                if (!s.more()) {
                    len = s.text.length();
                    if (len > p) {
                        s.from = p;
                        s.to = len;
                        return true;
                    }
                    return false;
                }
            }
        }
    }
}
