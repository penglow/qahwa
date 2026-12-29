package qahwa;

// Standard input. Bytes come from the host only when the program asks for them.
class Input extends java.io.InputStream {
    private final byte[] bytes;
    private int from, to;

    Input() {
        bytes = new byte[Out.SIZE];
    }

    private boolean more() {
        if (from < to) return true;
        Out.flush();
        int n = Mem.read(Out.BUFFER, Out.SIZE);
        if (n <= 0) return false;
        for (int i = 0; i < n; i++) bytes[i] = (byte) Mem.load8(Out.BUFFER + i);
        from = 0;
        to = n;
        return true;
    }

    public int read() {
        if (!more()) return -1;
        return bytes[from++] & 255;
    }

    public int read(byte[] b, int off, int len) {
        if (b == null) Fail.nothing("Cannot read the array length because \"b\" is null");
        java.util.Objects.checkFromIndexSize(off, len, b.length);
        if (len == 0) return 0;
        if (!more()) return -1;
        int n = to - from;
        if (n > len) n = len;
        System.arraycopy(bytes, from, b, off, n);
        from += n;
        return n;
    }
}
