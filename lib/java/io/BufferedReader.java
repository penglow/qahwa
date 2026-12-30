package java.io;

public class BufferedReader extends Reader {
    private Reader in;
    private char[] buf;
    private int from, to;
    private boolean skipNewline;
    private boolean closed;
    /** The place of the mark in the buffer; -1 without a mark, -2 when more than `limit` was read after it. */
    private int mark = -1;
    private int limit;
    private boolean markSkips;

    public BufferedReader(Reader in, int sz) {
        if (in == null) Fail.nothing(null);
        if (sz <= 0) throw new IllegalArgumentException("Buffer size <= 0");
        this.in = in;
        buf = new char[sz];
    }

    public BufferedReader(Reader in) {
        this(in, 8192);
    }

    private void ensureOpen() throws IOException {
        if (closed) throw new IOException("Stream closed");
    }

    private boolean fill() throws IOException {
        int kept = 0;
        if (mark >= 0) {
            kept = to - mark;
            if (kept >= limit) {
                mark = -2;
                kept = 0;
            } else {
                char[] old = buf;
                if (limit > old.length) buf = new char[limit];
                System.arraycopy(old, mark, buf, 0, kept);
                mark = 0;
            }
        }
        from = kept;
        to = kept;
        int n;
        do n = in.read(buf, kept, buf.length - kept);
        while (n == 0);
        if (n < 0) return false;
        to += n;
        return true;
    }

    public int read() throws IOException {
        ensureOpen();
        while (true) {
            if (from < to) {
                char c = buf[from++];
                if (skipNewline) {
                    skipNewline = false;
                    if (c == '\n') continue;
                }
                return c;
            }
            if (!fill()) return -1;
        }
    }

    private int read1(char[] cbuf, int off, int len) throws IOException {
        // Only an empty buffer is passed by, not one that just had its last line feed skipped.
        boolean empty = from == to;
        if (!empty) {
            if (skipNewline) {
                skipNewline = false;
                if (buf[from] == '\n') from++;
            }
            if (from < to) {
                int n = to - from;
                if (n > len) n = len;
                System.arraycopy(buf, from, cbuf, off, n);
                from += n;
                return n;
            }
        }
        if (skipNewline) {
            if (!fill()) return -1;
            skipNewline = false;
            if (buf[from] == '\n') from++;
            if (from == to) {
                if (!fill()) return -1;
            }
        } else if (from == to) {
            if (empty && len >= buf.length && mark < 0) return in.read(cbuf, off, len);
            if (!fill()) return -1;
        }
        int n = to - from;
        if (n > len) n = len;
        System.arraycopy(buf, from, cbuf, off, n);
        from += n;
        return n;
    }

    public int read(char[] cbuf, int off, int len) throws IOException {
        ensureOpen();
        if (cbuf == null) Fail.nothing("Cannot read the array length because \"cbuf\" is null");
        java.util.Objects.checkFromIndexSize(off, len, cbuf.length);
        if (len == 0) return 0;
        int n = 0;
        while (n < len) {
            int k = read1(cbuf, off + n, len - n);
            if (k <= 0) return n == 0 ? k : n;
            n += k;
            if (n >= len) return n;
            if (!in.ready()) return n;
        }
        return n;
    }

    public String readLine() throws IOException {
        ensureOpen();
        StringBuilder line = new StringBuilder();
        while (true) {
            if (from == to) {
                if (!fill()) return line.length() == 0 ? null : line.toString();
            }
            if (skipNewline) {
                skipNewline = false;
                if (buf[from] == '\n') {
                    from++;
                    continue;
                }
            }
            int start = from;
            while (from < to) {
                char c = buf[from++];
                if (c == '\n') {
                    line.append(buf, start, from - 1 - start);
                    return line.toString();
                }
                if (c == '\r') {
                    line.append(buf, start, from - 1 - start);
                    skipNewline = true;
                    return line.toString();
                }
            }
            line.append(buf, start, from - start);
        }
    }

    static final class LineSource extends Source {
        final BufferedReader in;
        LineSource(BufferedReader in) { this.in = in; }
        boolean one(Sink to) {
            String s;
            try {
                s = in.readLine();
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
            if (s == null) return false;
            to.accept(s);
            return true;
        }
    }

    public Stream<String> lines() {
        return new Ref<String>(new LineSource(this));
    }

    public long skip(long n) throws IOException {
        if (n < 0) throw new IllegalArgumentException("skip value is negative");
        ensureOpen();
        long left = n;
        while (left > 0) {
            if (from < to) {
                if (skipNewline) {
                    skipNewline = false;
                    if (buf[from] == '\n') {
                        from++;
                        continue;
                    }
                }
                int k = to - from;
                if (k > left) k = (int) left;
                from += k;
                left -= k;
                continue;
            }
            if (!fill()) break;
        }
        return n - left;
    }

    public boolean ready() throws IOException {
        ensureOpen();
        if (skipNewline) {
            if (from == to) {
                if (!in.ready()) return false;
                if (!fill()) {
                    skipNewline = false;
                    return in.ready();
                }
            }
            skipNewline = false;
            if (buf[from] == '\n') from++;
        }
        return from < to || in.ready();
    }

    public boolean markSupported() {
        return true;
    }

    public void mark(int readAheadLimit) throws IOException {
        if (readAheadLimit < 0) throw new IllegalArgumentException("Read-ahead limit < 0");
        ensureOpen();
        limit = readAheadLimit;
        mark = from;
        markSkips = skipNewline;
    }

    public void reset() throws IOException {
        ensureOpen();
        if (mark < 0) throw new IOException(mark == -2 ? "Mark invalid" : "Stream not marked");
        from = mark;
        skipNewline = markSkips;
    }

    public void close() throws IOException {
        if (closed) return;
        closed = true;
        in.close();
    }
}
