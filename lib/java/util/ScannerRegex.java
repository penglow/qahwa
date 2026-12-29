package java.util;

// The delimiter of a Scanner that useDelimiter made from a regular expression.
class ScannerRegex implements ScannerDelimiter {
    private final Pattern pattern;
    private final boolean empty;

    ScannerRegex(String regex) {
        empty = regex.length() == 0;
        if (empty) {
            pattern = null;
        } else {
            int n = regex.length();
            pattern = new Pattern(regex.text(), n);
        }
    }

    private void sync(Scanner s) {
        pattern.string = s.text.value;
        pattern.length = s.text.length();
    }

    private int at(Scanner s, int pos) {
        sync(s);
        return pattern.match(0, pos, pattern.table(), -1);
    }

    public boolean token(Scanner s) {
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
                if (end == len && !s.end) {
                    if (s.more()) continue;
                }
                break;
            }
            if (end > p) p = end;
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
                while (q < len) {
                    sync(s);
                    int stop = pattern.match(0, q, seen, -1);
                    if (stop > q || stop == q && q > p) {
                        s.from = p;
                        s.to = q;
                        return true;
                    }
                    if (pattern.wide && q + 1 < len && Text.codePoint(s.text.value, q, len) > 0xFFFF) q += 2;
                    else q++;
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
