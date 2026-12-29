package qahwa;

// Standard input. Bytes come from the host only when the program asks for them.
class Input extends java.io.InputStream {
    private byte[] bytes = new byte[Out.SIZE];
    private int from, to, mark = -1, limit;
    // For hosts that cannot tell how much input is available.
    private boolean likely = true;
    private boolean closed;

    private void check() throws java.io.IOException {
        if (closed) throw new java.io.IOException("Stream closed");
    }

    private boolean more() throws java.io.IOException {
        check();
        if (from < to) return true;
        if (mark < 0) from = 0;
        else if (from == bytes.length) {
            if (mark > 0) {
                from -= mark;
                System.arraycopy(bytes, mark, bytes, 0, from);
                mark = 0;
            } else if (from >= limit) {
                mark = -1;
                from = 0;
            } else {
                bytes = java.util.Arrays.copyOf(bytes, Math.min(limit, from * 2));
            }
        }
        to = from;
        Out.flush();
        int room = Math.min(Out.SIZE, bytes.length - from);
        int n = Mem.read(Out.BUFFER, room);
        likely = n == room;
        if (n <= 0) return false;
        for (int i = 0; i < n; i++) bytes[to++] = (byte) Mem.load8(Out.BUFFER + i);
        return true;
    }

    public boolean markSupported() { return true; }

    public void mark(int readlimit) {
        mark = from;
        limit = readlimit;
    }

    public void reset() throws java.io.IOException {
        check();
        if (mark < 0) throw new java.io.IOException("Resetting to invalid mark");
        from = mark;
    }

    public int available() throws java.io.IOException {
        check();
        int n = Mem.read(0, 0);
        if (n >= 0) return Math.min(n, Integer.MAX_VALUE - (to - from)) + (to - from);
        if (likely) more();
        return to - from;
    }

    public long skip(long n) throws java.io.IOException {
        check();
        if (n <= 0) return 0;
        if (from == to) {
            if (mark < 0) {
                int skipped = Mem.read((int) Math.min(n, Integer.MAX_VALUE), -1);
                if (skipped >= 0) return skipped;
                Out.flush();
                long left = n;
                while (left > 0) {
                    int k = Mem.read(Out.BUFFER, (int) Math.min(left, Out.SIZE));
                    if (k <= 0) break;
                    left -= k;
                }
                return n - left;
            }
            if (!more()) return 0;
        }
        int k = (int) Math.min(n, to - from);
        from += k;
        return k;
    }

    public void close() {
        closed = true;
    }

    public int read() throws java.io.IOException {
        if (!more()) return -1;
        return bytes[from++] & 255;
    }

    public int read(byte[] b, int off, int len) throws java.io.IOException {
        check();
        if (b == null) Fail.nothing("Cannot read the array length because \"b\" is null");
        if (off < 0 || len < 0 || off > b.length - len) Fail.bounds(null);
        if (len == 0) return 0;
        if (!more()) return -1;
        int all = 0;
        do {
            int n = Math.min(to - from, len - all);
            System.arraycopy(bytes, from, b, off + all, n);
            from += n;
            all += n;
        } while (all < len && available() > 0 && more());
        return all;
    }
}
