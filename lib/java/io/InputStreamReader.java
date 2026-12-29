package java.io;

public class InputStreamReader extends Reader {
    private InputStream in;
    private final int kind;
    private final String encoding;
    private boolean closed;
    private byte[] bytes;
    private int bytesLen;
    private char[] chars;
    private int charPos, charLen;
    private boolean loaded;

    public InputStreamReader(InputStream in) {
        this(in, java.nio.charset.StandardCharsets.UTF_8);
    }

    public InputStreamReader(InputStream in, java.nio.charset.Charset charset) {
        if (in == null) Fail.nothing(null);
        if (charset == null) Fail.nothing("charset");
        this.in = in;
        kind = charset.kind();
        encoding = name(kind);
        if (kind == 2) {
            bytes = new byte[8192];
            chars = new char[8192];
        }
    }

    private static String name(int kind) {
        if (kind == 0) return "ASCII";
        if (kind == 1) return "ISO8859_1";
        if (kind == 2) return "UTF8";
        if (kind == 3) return "UTF-16";
        if (kind == 4) return "UnicodeBigUnmarked";
        return "UnicodeLittleUnmarked";
    }

    private static java.nio.charset.Charset charset(String charsetName) throws UnsupportedEncodingException {
        if (charsetName == null) Fail.nothing("charsetName");
        return String.charset(charsetName);
    }

    public InputStreamReader(InputStream in, String charsetName) throws UnsupportedEncodingException {
        this(in, charset(charsetName));
    }

    private void ensureOpen() throws IOException {
        if (closed) throw new IOException("Stream closed");
    }

    private void loadAll() throws IOException {
        byte[] all = new byte[8192];
        int n = 0;
        while (true) {
            if (n == all.length) {
                byte[] bigger = new byte[all.length * 2];
                System.arraycopy(all, 0, bigger, 0, n);
                all = bigger;
            }
            int k = in.read(all, n, all.length - n);
            if (k == -1) break;
            if (k > 0) n += k;
        }
        chars = Utf8.decode(all, 0, n, kind).toCharArray();
        charLen = chars.length;
        loaded = true;
    }

    private int decode(boolean eof) {
        int i = 0, n = 0, len = bytesLen;
        while (i < len) {
            int b = bytes[i++] & 255;
            if (b < 0x80) {
                chars[n++] = (char) b;
                continue;
            }
            int need, low = 0x80, high = 0xBF, value;
            if (b >= 0xC2 && b < 0xE0) {
                need = 1;
                value = b & 31;
            } else if (b >= 0xE0 && b < 0xF0) {
                need = 2;
                if (b == 0xE0) low = 0xA0;
                value = b & 15;
            } else if (b >= 0xF0 && b < 0xF5) {
                need = 3;
                if (b == 0xF0) low = 0x90;
                if (b == 0xF4) high = 0x8F;
                value = b & 7;
            } else {
                chars[n++] = 0xFFFD;
                continue;
            }
            int start = i - 1;
            boolean ok = true;
            while (need > 0) {
                if (i == len) {
                    if (!eof) {
                        int rem = len - start;
                        for (int k = 0; k < rem; k++) bytes[k] = bytes[start + k];
                        bytesLen = rem;
                        return n;
                    }
                    chars[n++] = 0xFFFD;
                    i = len;
                    ok = false;
                    break;
                }
                int x = bytes[i] & 255;
                if (x < low || x > high) {
                    chars[n++] = 0xFFFD;
                    ok = false;
                    break;
                }
                value = value << 6 | x & 63;
                low = 0x80;
                high = 0xBF;
                i++;
                need--;
            }
            if (!ok) continue;
            if (value >= 0xD800 && value <= 0xDFFF) {
                chars[n++] = 0xFFFD;
            } else if (value > 0xFFFF) {
                int v = value - 0x10000;
                chars[n++] = (char) (0xD800 + (v >>> 10));
                chars[n++] = (char) (0xDC00 + (v & 0x3FF));
            } else {
                chars[n++] = (char) value;
            }
        }
        bytesLen = 0;
        return n;
    }

    private boolean moreChars() throws IOException {
        charPos = 0;
        charLen = 0;
        while (true) {
            if (bytesLen > 0) {
                int n = decode(false);
                if (n > 0) {
                    charLen = n;
                    return true;
                }
            }
            int k = in.read(bytes, bytesLen, bytes.length - bytesLen);
            if (k == -1) {
                if (bytesLen > 0) {
                    charLen = decode(true);
                    return charLen > 0;
                }
                return false;
            }
            if (k == 0) continue;
            bytesLen += k;
            int n = decode(false);
            if (n > 0) {
                charLen = n;
                return true;
            }
        }
    }

    private int take(char[] cbuf, int off, int len) {
        int k = charLen - charPos;
        if (k > len) k = len;
        if (k > 1 && charPos + k < charLen) {
            char a = chars[charPos + k - 1], b = chars[charPos + k];
            if (a >= 0xD800 && a <= 0xDBFF && b >= 0xDC00 && b <= 0xDFFF) k--;
        }
        System.arraycopy(chars, charPos, cbuf, off, k);
        charPos += k;
        return k;
    }

    private int readUtf8(char[] cbuf, int off, int len) throws IOException {
        int total = 0;
        while (total < len) {
            if (charPos < charLen) {
                int k = take(cbuf, off + total, len - total);
                total += k;
                if (charPos == charLen) {
                    charPos = 0;
                    charLen = 0;
                }
                if (total == len) break;
                if (in.available() <= 0) break;
                continue;
            }
            if (total > 0 && in.available() <= 0) break;
            if (!moreChars()) break;
        }
        return total > 0 ? total : -1;
    }

    public int read() throws IOException {
        ensureOpen();
        char[] one = new char[1];
        int n = read(one, 0, 1);
        return n < 0 ? -1 : one[0];
    }

    public int read(char[] cbuf, int off, int len) throws IOException {
        ensureOpen();
        if (cbuf == null) Fail.nothing("Cannot read the array length because \"cbuf\" is null");
        java.util.Objects.checkFromIndexSize(off, len, cbuf.length);
        if (len == 0) return 0;
        if (kind != 2) {
            if (!loaded) loadAll();
            if (charPos >= charLen) return -1;
            return take(cbuf, off, len);
        }
        return readUtf8(cbuf, off, len);
    }

    public boolean ready() throws IOException {
        ensureOpen();
        if (charPos < charLen) return true;
        if (kind != 2) {
            if (loaded) return false;
            return in.available() > 0;
        }
        return bytesLen > 0 || in.available() > 0;
    }

    public String getEncoding() {
        return encoding;
    }

    public void close() throws IOException {
        if (closed) return;
        closed = true;
        in.close();
    }
}
