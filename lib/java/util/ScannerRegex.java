package java.util;

// The delimiter of a Scanner that useDelimiter made from a regular expression.
class ScannerRegex implements ScannerDelimiter {
    final java.util.regex.Pattern pattern;
    java.util.regex.Matcher last;

    ScannerRegex(String regex) {
        pattern = java.util.regex.Pattern.compile(regex);
    }

    ScannerRegex(java.util.regex.Pattern pattern) {
        this.pattern = pattern;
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
            java.util.regex.Matcher m = pattern.matcher(s.text);
            m.region(p, len);
            m.useTransparentBounds(true);
            m.useAnchoringBounds(!s.end);
            int end;
            while (true) {
                len = s.text.length();
                m.region(p, len);
                if (m.lookingAt() && m.end() > p) {
                    end = m.end();
                    break;
                }
                if (p >= len) {
                    end = p;
                    break;
                }
                p += Character.charCount(Character.isHighSurrogate(s.text.charAt(p)) && p + 1 < len && Character.isLowSurrogate(s.text.charAt(p + 1))
                    ? Character.toCodePoint(s.text.charAt(p), s.text.charAt(p + 1)) : s.text.charAt(p));
                if (p > len) p = len;
            }
            // Find the next delimiter after a non-empty token.
            int start = s.at;
            if (end > start && (m.lookingAt() || true)) {
                // restart search from start
            }
            p = start;
            int hit = -1, hitEnd = -1;
            while (p <= len) {
                m.region(p, len);
                if (m.lookingAt() && (m.end() > p || p > start)) {
                    hit = p;
                    hitEnd = m.end();
                    break;
                }
                if (p == len) break;
                p += p < len && Character.isHighSurrogate(s.text.charAt(p)) && p + 1 < len && Character.isLowSurrogate(s.text.charAt(p + 1)) ? 2 : 1;
            }
            if (hit < 0) {
                if (!s.end && s.more()) {
                    grew = true;
                    continue;
                }
                if (len > start) {
                    s.from = start;
                    s.to = len;
                    last = m;
                    return true;
                }
                return false;
            }
            if (hit == start && hitEnd == start) {
                s.at = start + (start < len ? 1 : 0);
                continue;
            }
            if (hit == start) {
                s.at = hitEnd;
                continue;
            }
            s.from = start;
            s.to = hit;
            last = m;
            return true;
        }
    }
}
