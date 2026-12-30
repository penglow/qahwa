package java.io;

public abstract class InputStream implements Closeable {
    public InputStream() { }

    public abstract int read() throws IOException;

    public int read(byte[] b) throws IOException {
        if (b == null) Fail.nothing("Cannot read the array length because \"b\" is null");
        return read(b, 0, b.length);
    }

    public int read(byte[] b, int off, int len) throws IOException {
        if (b == null) Fail.nothing("Cannot read the array length because \"b\" is null");
        java.util.Objects.checkFromIndexSize(off, len, b.length);
        if (len == 0) return 0;
        int i = 0;
        while (i < len) {
            int c;
            try {
                c = read();
            } catch (IOException e) {
                if (i == 0) throw e;
                return i;
            }
            if (c == -1) return i == 0 ? -1 : i;
            b[off + i] = (byte) c;
            i++;
        }
        return i;
    }

    public byte[] readAllBytes() throws IOException {
        return readNBytes(2147483647);
    }

    public byte[] readNBytes(int len) throws IOException {
        if (len < 0) throw new IllegalArgumentException("len < 0");
        byte[] all = new byte[len < 16384 ? len : 16384];
        int n = 0;
        while (n < len) {
            if (n == all.length) {
                int size = all.length * 2;
                if (size > len) size = len;
                byte[] bigger = new byte[size];
                System.arraycopy(all, 0, bigger, 0, n);
                all = bigger;
            }
            int k = read(all, n, (len - n < all.length - n ? len - n : all.length - n));
            if (k == -1) break;
            n += k;
        }
        if (n == all.length) return all;
        byte[] r = new byte[n];
        System.arraycopy(all, 0, r, 0, n);
        return r;
    }

    public long skip(long n) throws IOException {
        if (n <= 0) return 0;
        byte[] buf = new byte[2048];
        long left = n;
        while (left > 0) {
            int want = left < buf.length ? (int) left : buf.length;
            int k = read(buf, 0, want);
            if (k == -1) break;
            left -= k;
        }
        return n - left;
    }

    public int available() throws IOException {
        return 0;
    }

    public void close() throws IOException { }

    public boolean markSupported() {
        return false;
    }

    public void mark(int readlimit) { }

    public void reset() throws IOException {
        throw new IOException("mark/reset not supported");
    }
    public native int readNBytes(byte[] b, int off, int len) throws IOException;
}
