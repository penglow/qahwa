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
            int c = read();
            if (c == -1) return i == 0 ? -1 : i;
            b[off + i] = (byte) c;
            i++;
        }
        return i;
    }

    public byte[] readAllBytes() throws IOException {
        byte[] all = new byte[8192];
        int n = 0;
        while (true) {
            if (n == all.length) {
                byte[] bigger = new byte[all.length * 2];
                System.arraycopy(all, 0, bigger, 0, n);
                all = bigger;
            }
            int k = read(all, n, all.length - n);
            if (k == -1) break;
            n += k;
        }
        if (n == all.length) return all;
        byte[] r = new byte[n];
        System.arraycopy(all, 0, r, 0, n);
        return r;
    }

    public byte[] readNBytes(int len) throws IOException {
        if (len < 0) throw new IllegalArgumentException("len < 0");
        byte[] all = new byte[len < 8192 ? len : 8192];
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

    public int readNBytes(byte[] b, int off, int len) throws IOException {
        if (b == null) Fail.nothing("Cannot read the array length because \"b\" is null");
        java.util.Objects.checkFromIndexSize(off, len, b.length);
        int n = 0;
        while (n < len) {
            int k = read(b, off + n, len - n);
            if (k == -1) break;
            n += k;
        }
        return n;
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

    public void skipNBytes(long n) throws IOException {
        if (n <= 0) return;
        while (n > 0) {
            long k = skip(n);
            if (k == 0) {
                if (read() == -1) throw new EOFException();
                n--;
            } else n -= k;
        }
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
}
