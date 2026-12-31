package java.util;

// The delimiter of a Scanner that useDelimiter made from a regular expression.
class ScannerRegex implements ScannerDelimiter {
    final java.util.regex.Pattern pattern;
    private final boolean empty;

    ScannerRegex(String regex) {
        this(java.util.regex.Pattern.compile(regex));
    }

    ScannerRegex(java.util.regex.Pattern pattern) {
        this.pattern = pattern;
        this.empty = pattern.pattern().length() == 0;
    }

    private int matchAt(java.util.regex.Matcher m, int p, int len, boolean[] hit) {
        m.region(p, len);
        m.useTransparentBounds(true);
        m.useAnchoringBounds(false);
        boolean ok = m.lookingAt();
        hit[0] = m.hitEnd();
        return ok ? m.end() : -1;
    }

    public boolean token(Scanner s) {
        boolean grew = false;
        boolean[] hit = new boolean[1];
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
            java.util.regex.Matcher m = pattern.matcher(s.text);
            int end;
            while (true) {
                len = s.text.length();
                end = matchAt(m, p, len, hit);
                if ((end == len || hit[0]) && !s.end) {
                    if (s.more()) {
                        grew = true;
                        m.reset(s.text);
                        continue;
                    }
                }
                break;
            }
            if (end > p) p = end;
            boolean whole = false;
            while (true) {
                len = s.text.length();
                if (p >= len) {
                    if (!s.more()) return false;
                    m.reset(s.text);
                    len = s.text.length();
                }
                int q = p;
                hit[0] = false;
                while (q < len) {
                    int stop = matchAt(m, q, len, hit);
                    if (hit[0] && !whole) break;
                    if (q == p && grew && stop > q && stop == len && !s.end) {
                        if (!s.more()) return false;
                        m.reset(s.text);
                        len = s.text.length();
                        continue;
                    }
                    if (stop > q || stop == q && q > p) {
                        s.from = p;
                        s.to = q;
                        return true;
                    }
                    char c = s.text.charAt(q);
                    if (Character.isHighSurrogate(c) && q + 1 < len && Character.isLowSurrogate(s.text.charAt(q + 1))) q += 2;
                    else q++;
                }
                // Was it only the end of what was read so far?
                if (hit[0] && !whole) {
                    whole = s.end || !s.more();
                    if (!whole) m.reset(s.text);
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
                m.reset(s.text);
            }
        }
    }
}
