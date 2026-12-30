package java.io;

public abstract class Reader implements Readable, Closeable {
    protected Object lock;

    protected Reader() {
        lock = this;
    }

    protected Reader(Object lock) {
        if (lock == null) Fail.nothing(null);
        this.lock = lock;
    }

    public int read(java.nio.CharBuffer cb) throws IOException {
        if (cb == null) Fail.nothing("Cannot invoke \"java.nio.CharBuffer.isReadOnly()\" because \"target\" is null");
        int n = cb.remaining();
        if (n == 0) return 0;
        char[] b = new char[n];
        int k = read(b, 0, n);
        if (k > 0) cb.put(b, 0, k);
        return k;
    }

    public int read() throws IOException {
        char[] b = new char[1];
        int n = read(b, 0, 1);
        return n == -1 ? -1 : b[0];
    }

    public int read(char[] cbuf) throws IOException {
        if (cbuf == null) Fail.nothing("Cannot read the array length because \"cbuf\" is null");
        return read(cbuf, 0, cbuf.length);
    }

    public abstract int read(char[] cbuf, int off, int len) throws IOException;

    public long skip(long n) throws IOException {
        if (n < 0) throw new IllegalArgumentException("skip value is negative");
        if (n == 0) return 0;
        int size = n < 8192 ? (int) n : 8192;
        char[] buf = new char[size];
        long left = n;
        while (left > 0) {
            int want = left < size ? (int) left : size;
            int k = read(buf, 0, want);
            if (k == -1) break;
            left -= k;
        }
        return n - left;
    }

    public boolean ready() throws IOException {
        return false;
    }

    public boolean markSupported() {
        return false;
    }

    public void mark(int readAheadLimit) throws IOException {
        throw new IOException("mark() not supported");
    }

    public void reset() throws IOException {
        throw new IOException("reset() not supported");
    }

    public abstract void close() throws IOException;
}
