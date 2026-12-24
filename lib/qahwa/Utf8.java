package qahwa;

// Bytes to text. What is not UTF-8 becomes U+FFFD, once for each longest part that could have started a character.
class Utf8 {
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
