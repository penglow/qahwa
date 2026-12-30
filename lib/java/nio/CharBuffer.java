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
        Objects.checkFromIndexSize(offset, length, src.length);
        if (length > remaining()) throw new BufferOverflowException();
        for (int i = 0; i < length; i++) put(src[offset + i]);
        return this;
    }
    public final CharBuffer put(char[] src) {
        return put(src, 0, src.length);
    }
    public CharBuffer put(String src, int start, int end) {
        if (src == null) Fail.nothing("Cannot read the array length because \"src\" is null");
        Objects.checkFromToIndex(start, end, src.length());
        if (end - start > remaining()) throw new BufferOverflowException();
        for (int i = start; i < end; i++) put(src.charAt(i));
        return this;
    }
    public final CharBuffer put(String src) {
        return put(src, 0, src.length());
    }
    public CharBuffer get(char[] dst, int offset, int length) {
        if (dst == null) Fail.nothing("Cannot read the array length because \"dst\" is null");
        Objects.checkFromIndexSize(offset, length, dst.length);
        if (length > remaining()) throw new BufferUnderflowException();
        for (int i = 0; i < length; i++) dst[offset + i] = get();
        return this;
    }
    public CharBuffer get(char[] dst) {
        return get(dst, 0, dst.length);
    }

    static class Array extends CharBuffer {
        final char[] data;

        Array(char[] data) {
            super(data.length);
            this.data = data;
        }
        public CharBuffer put(char c) {
            if (!hasRemaining()) throw new BufferOverflowException();
            data[position++] = c;
            return this;
        }
        public char get() {
            if (!hasRemaining()) throw new BufferUnderflowException();
            return data[position++];
        }
    }
    public native char get(int index);
    public native CharBuffer get(int index, char[] dst);
    public native CharBuffer get(int index, char[] dst, int offset, int length);
    public native CharBuffer put(CharBuffer src);
    public native CharBuffer put(int index, char c);
    public native CharBuffer put(int index, char[] src);
    public native CharBuffer put(int index, char[] src, int offset, int length);
    public native CharBuffer put(int index, CharBuffer src, int offset, int length);
}
