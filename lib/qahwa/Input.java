package qahwa;

// Standard input. Bytes come from the host only when the program asks for them.
class Input extends java.io.InputStream {
    private final byte[] bytes;
    private int from, to;
    // Is there probably more that the host can give without waiting? So it is before the first time, and after a
    // full buffer.
    private boolean likely = true;
    private boolean closed;

    Input() {
        bytes = new byte[Out.SIZE];
    }

    private boolean more() throws java.io.IOException {
        if (closed) throw new java.io.IOException("Stream closed");
        if (from < to) return true;
        Out.flush();
        int n = Mem.read(Out.BUFFER, Out.SIZE);
        likely = n == Out.SIZE;
        if (n <= 0) return false;
        for (int i = 0; i < n; i++) bytes[i] = (byte) Mem.load8(Out.BUFFER + i);
        from = 0;
        to = n;
        return true;
    }

    public int available() throws java.io.IOException {
        if (closed || likely) more();
        return to - from;
    }

    public void close() {
        closed = true;
    }

    public int read() throws java.io.IOException {
        if (!more()) return -1;
        return bytes[from++] & 255;
    }

    public int read(byte[] b, int off, int len) throws java.io.IOException {
        if (b == null) Fail.nothing("Cannot read the array length because \"b\" is null");
        java.util.Objects.checkFromIndexSize(off, len, b.length);
        if (len == 0) return 0;
        if (!more()) return -1;
        int all = 0;
        do {
            int n = Math.min(to - from, len - all);
            System.arraycopy(bytes, from, b, off + all, n);
            from += n;
            all += n;
        } while (all < len && available() > 0);
        return all;
    }
}
