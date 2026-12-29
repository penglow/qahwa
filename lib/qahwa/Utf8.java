package qahwa;

// Bytes and text for the standard charsets: 0 ASCII, 1 ISO-8859-1, 2 UTF-8, 3 UTF-16, 4 UTF-16BE, 5 UTF-16LE.
class Utf8 {
    static boolean low(char c) {
        return c >= 0xDC00 && c <= 0xDFFF;
    }
    static boolean high(char c) {
        return c >= 0xD800 && c <= 0xDBFF;
    }
    static byte[] encode(String s, int kind) {
        int n = s.length(), len = 0;
        if (kind == 0 || kind == 1) {
            for (int i = 0; i < n; i++) {
                char c = s.charAt(i);
                if (high(c) && i + 1 < n && low(s.charAt(i + 1))) i++;
                len++;
            }
        } else if (kind == 2) {
            for (int i = 0; i < n; i++) {
                char c = s.charAt(i);
                if (c < 0x80) len++;
                else if (c < 0x800) len += 2;
                else if (high(c)) {
                    if (i + 1 < n && low(s.charAt(i + 1))) {
                        len += 4;
                        i++;
                    } else len++;
                } else if (low(c)) len++;
                else len += 3;
            }
        } else len = n * 2 + (kind == 3 && n > 0 ? 2 : 0);
        byte[] a = new byte[len];
        int k = 0;
        if (kind == 0 || kind == 1) {
            int max = kind == 0 ? 0x7F : 0xFF;
            for (int i = 0; i < n; i++) {
                char c = s.charAt(i);
                if (high(c) && i + 1 < n && low(s.charAt(i + 1))) {
                    a[k++] = '?';
                    i++;
                } else a[k++] = (byte) (c > max || high(c) || low(c) ? '?' : c);
            }
        } else if (kind == 2) {
            for (int i = 0; i < n; i++) {
                char c = s.charAt(i);
                if (c < 0x80) a[k++] = (byte) c;
                else if (c < 0x800) {
                    a[k++] = (byte) (0xC0 | c >> 6);
                    a[k++] = (byte) (0x80 | c & 0x3F);
                } else if (high(c)) {
                    if (i + 1 < n && low(s.charAt(i + 1))) {
                        int cp = (c - 0xD800 << 10) + (s.charAt(i + 1) - 0xDC00) + 0x10000;
                        a[k++] = (byte) (0xF0 | cp >> 18);
                        a[k++] = (byte) (0x80 | cp >> 12 & 0x3F);
                        a[k++] = (byte) (0x80 | cp >> 6 & 0x3F);
                        a[k++] = (byte) (0x80 | cp & 0x3F);
                        i++;
                    } else a[k++] = '?';
                } else if (low(c)) a[k++] = '?';
                else {
                    a[k++] = (byte) (0xE0 | c >> 12);
                    a[k++] = (byte) (0x80 | c >> 6 & 0x3F);
                    a[k++] = (byte) (0x80 | c & 0x3F);
                }
            }
        } else {
            boolean little = kind == 5;
            if (kind == 3 && n > 0) {
                a[k++] = (byte) 0xFE;
                a[k++] = (byte) 0xFF;
            }
            for (int i = 0; i < n; i++) {
                char c = s.charAt(i);
                if (high(c) && i + 1 < n && low(s.charAt(i + 1))) {
                    k = unit(a, k, c, little);
                    k = unit(a, k, s.charAt(++i), little);
                } else k = unit(a, k, high(c) || low(c) ? 0xFFFD : c, little);
            }
        }
        return a;
    }
    private static int unit(byte[] a, int k, int u, boolean little) {
        if (little) {
            a[k++] = (byte) u;
            a[k++] = (byte) (u >> 8);
        } else {
            a[k++] = (byte) (u >> 8);
            a[k++] = (byte) u;
        }
        return k;
    }
    static String decode(byte[] a, int from, int to, int kind) {
        int n = to - from;
        if (kind == 1) {
            Chars c = Mem.chars(n);
            for (int i = 0; i < n; i++) Mem.set(c, i, a[from + i] & 255);
            return new String(c, n);
        }
        if (kind == 0) {
            Chars c = Mem.chars(n);
            for (int i = 0; i < n; i++) {
                int b = a[from + i] & 255;
                Mem.set(c, i, b < 0x80 ? b : 0xFFFD);
            }
            return new String(c, n);
        }
        if (kind == 2) {
            Chars c = Mem.chars(n);
            return new String(c, decode(a, from, to, c));
        }
        boolean little = kind == 5;
        int i = from;
        if (kind == 3 && to - from >= 2) {
            int b0 = a[from] & 255, b1 = a[from + 1] & 255;
            if (b0 == 0xFE && b1 == 0xFF) i += 2;
            else if (b0 == 0xFF && b1 == 0xFE) {
                little = true;
                i += 2;
            }
        }
        Chars c = Mem.chars(n);
        int k = 0;
        while (i < to) {
            if (to - i < 2) {
                Mem.set(c, k++, 0xFFFD);
                break;
            }
            int u = read(a, i, little);
            i += 2;
            if (high((char) u)) {
                if (to - i >= 2) {
                    int v = read(a, i, little);
                    if (low((char) v)) {
                        Mem.set(c, k++, u);
                        Mem.set(c, k++, v);
                    } else Mem.set(c, k++, 0xFFFD);
                    i += 2;
                } else {
                    Mem.set(c, k++, 0xFFFD);
                    i = to;
                }
            } else if (low((char) u)) Mem.set(c, k++, 0xFFFD);
            else Mem.set(c, k++, u);
        }
        return new String(c, k);
    }
    private static int read(byte[] a, int i, boolean little) {
        int b0 = a[i] & 255, b1 = a[i + 1] & 255;
        return little ? b0 | b1 << 8 : b0 << 8 | b1;
    }
    // Returns the number of units.
    static int decode(byte[] a, int i, int end, Chars to) {
        int n = 0;
        while (i < end) {
            int b = a[i] & 255, more = 0, low = 0x80, high = 0xBF;
            i++;
            if (b >= 0xC2 && b < 0xE0) {
                more = 1;
                b &= 31;
            } else if (b >= 0xE0 && b < 0xF0) {
                more = 2;
                if (b == 0xE0) low = 0xA0;
                b &= 15;
            } else if (b >= 0xF0 && b < 0xF5) {
                more = 3;
                if (b == 0xF0) low = 0x90;
                if (b == 0xF4) high = 0x8F;
                b &= 7;
            } else if (b >= 0x80) {
                b = 0xFFFD;
            }
            for (; more > 0; more--) {
                int x = i < end ? a[i] & 255 : 0;
                if (x < low || x > high) {
                    b = 0xFFFD;
                    break;
                }
                b = b << 6 | x & 63;
                low = 0x80;
                high = 0xBF;
                i++;
            }
            // Half of a pair.
            if (b >>> 11 == 27) b = 0xFFFD;
            if (b > 0xFFFF) {
                Mem.set(to, n, Character.highSurrogate(b));
                n++;
                b = Character.lowSurrogate(b);
            }
            Mem.set(to, n, b);
            n++;
        }
        return n;
    }
}
