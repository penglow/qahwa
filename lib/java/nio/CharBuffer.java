package java.nio;

public abstract class CharBuffer extends Buffer {
    CharBuffer(int capacity) {
        super(capacity);
    }

    public static CharBuffer allocate(int capacity) {
        if (capacity < 0) throw new IllegalArgumentException("capacity < 0: (" + capacity + " < 0)");
        return new Array(new char[capacity]);
    }
    public abstract CharBuffer put(char c);
    public abstract char get();
    public CharBuffer put(char[] src, int offset, int length) {
        if (src == null) Fail.nothing("Cannot read the array length because \"src\" is null");
        if (offset < 0 || length < 0 || offset + length > src.length) throw new IndexOutOfBoundsException();
        if (length > remaining()) throw new IllegalStateException();
        for (int i = 0; i < length; i++) put(src[offset + i]);
        return this;
    }
    public final CharBuffer put(char[] src) {
        return put(src, 0, src.length);
    }
    public CharBuffer put(String src, int start, int end) {
        if (src == null) Fail.nothing("Cannot read the array length because \"src\" is null");
        if (start < 0 || start > end || end > src.length()) throw new IndexOutOfBoundsException();
        if (end - start > remaining()) throw new IllegalStateException();
        for (int i = start; i < end; i++) put(src.charAt(i));
        return this;
    }
    public final CharBuffer put(String src) {
        return put(src, 0, src.length());
    }
    public CharBuffer get(char[] dst, int offset, int length) {
        if (dst == null) Fail.nothing("Cannot read the array length because \"dst\" is null");
        if (offset < 0 || length < 0 || offset + length > dst.length) throw new IndexOutOfBoundsException();
        if (length > remaining()) throw new IllegalStateException();
        for (int i = 0; i < length; i++) dst[offset + i] = get();
        return this;
    }

    static class Array extends CharBuffer {
        final char[] data;

        Array(char[] data) {
            super(data.length);
            this.data = data;
        }
        public CharBuffer put(char c) {
            if (!hasRemaining()) throw new IllegalStateException();
            data[position++] = c;
            return this;
        }
        public char get() {
            if (!hasRemaining()) throw new IllegalStateException();
            return data[position++];
        }
    }
}
