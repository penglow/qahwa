package java.io;

public class StringReader extends Reader {
    private String text;
    private int length;
    private int pos;
    private int mark;
    private boolean closed;

    public StringReader(String s) {
        if (s == null) Fail.nothing(null);
        text = s;
        length = s.length();
    }

    private void ensureOpen() throws IOException {
        if (closed) throw new IOException("Stream closed");
    }

    public int read() throws IOException {
        ensureOpen();
        return pos < length ? text.charAt(pos++) : -1;
    }

    public int read(char[] cbuf, int off, int len) throws IOException {
        ensureOpen();
        if (cbuf == null) Fail.nothing("Cannot read the array length because \"cbuf\" is null");
        java.util.Objects.checkFromIndexSize(off, len, cbuf.length);
        if (len == 0) return 0;
        if (pos >= length) return -1;
        int n = length - pos;
        if (n > len) n = len;
        text.getChars(pos, pos + n, cbuf, off);
        pos += n;
        return n;
    }

    public long skip(long n) throws IOException {
        ensureOpen();
        if (pos >= length) return 0;
        long k = length - pos;
        if (n > k) n = k;
        if (n < -(long) pos) n = -(long) pos;
        pos += (int) n;
        return n;
    }

    public boolean ready() throws IOException {
        ensureOpen();
        return true;
    }

    public boolean markSupported() {
        return true;
    }

    public void mark(int readAheadLimit) throws IOException {
        if (readAheadLimit < 0) throw new IllegalArgumentException("Read-ahead limit < 0");
        ensureOpen();
        mark = pos;
    }

    public void reset() throws IOException {
        ensureOpen();
        pos = mark;
    }

    public void close() {
        closed = true;
    }
}
