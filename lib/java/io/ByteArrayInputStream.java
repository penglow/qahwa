package java.io;

public class ByteArrayInputStream extends InputStream {
    protected byte[] buf;
    protected int pos;
    protected int mark;
    protected int count;

    public ByteArrayInputStream(byte[] buf) {
        if (buf == null) Fail.nothing("Cannot read the array length because \"buf\" is null");
        this.buf = buf;
        this.pos = 0;
        this.mark = 0;
        this.count = buf.length;
    }

    public ByteArrayInputStream(byte[] buf, int offset, int length) {
        if (buf == null) Fail.nothing("Cannot read the array length because \"buf\" is null");
        if (offset < 0 && length > 0) throw new ArrayIndexOutOfBoundsException("Index " + offset + " out of bounds for length " + buf.length);
        this.buf = buf;
        this.pos = offset;
        this.mark = offset;
        this.count = Math.min(offset + length, buf.length);
    }

    public int read() {
        return pos < count ? buf[pos++] & 255 : -1;
    }

    public int read(byte[] b, int off, int len) {
        if (b == null) Fail.nothing("Cannot read the array length because \"b\" is null");
        java.util.Objects.checkFromIndexSize(off, len, b.length);
        if (pos >= count) return -1;
        if (len == 0) return 0;
        int n = count - pos;
        if (n > len) n = len;
        System.arraycopy(buf, pos, b, off, n);
        pos += n;
        return n;
    }

    public long skip(long n) {
        if (n <= 0) return 0;
        long k = count - pos;
        if (n > k) n = k;
        pos += (int) n;
        return n;
    }

    public int available() {
        return count - pos;
    }

    public boolean markSupported() {
        return true;
    }

    public void mark(int readAheadLimit) {
        mark = pos;
    }

    public void reset() {
        pos = mark;
    }

    public void close() throws IOException { }
}
