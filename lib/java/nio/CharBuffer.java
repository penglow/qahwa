package java.nio;

public abstract class CharBuffer extends Buffer implements Comparable<CharBuffer>, CharSequence, Readable {
    CharBuffer(int capacity) {
        super(capacity);
    }

    public static CharBuffer allocate(int capacity) {
        if (capacity < 0) throw new IllegalArgumentException("capacity < 0: " + capacity);
        return new Array(new char[capacity], 0, capacity);
    }
    public static CharBuffer wrap(char[] array) {
        return wrap(array, 0, array.length);
    }
    public static CharBuffer wrap(char[] array, int offset, int length) {
        if (array == null) Fail.nothing("Cannot read the array length because \"array\" is null");
        if (offset < 0 || length < 0 || offset + length > array.length) throw new IndexOutOfBoundsException();
        return new Array(array, offset, length);
    }
    public static CharBuffer wrap(CharSequence cs) {
        return wrap(cs, 0, cs.length());
    }
    public static CharBuffer wrap(CharSequence cs, int start, int end) {
        if (start < 0 || start > end || end > cs.length()) throw new IndexOutOfBoundsException();
        char[] a = new char[end - start];
        for (int i = start; i < end; i++) a[i - start] = cs.charAt(i);
        return new Array(a, 0, a.length);
    }
    public final int length() {
        return remaining();
    }
    public final char charAt(int index) {
        if (index < 0 || index >= remaining()) throw new IndexOutOfBoundsException();
        return get(position + index);
    }
    public final boolean isEmpty() {
        return remaining() == 0;
    }
    public abstract CharBuffer put(char c);
    public abstract CharBuffer put(int index, char c);
    public abstract char get();
    public abstract char get(int index);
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
    public CharBuffer put(CharBuffer src) {
        while (src.hasRemaining()) put(src.get());
        return this;
    }
    public CharBuffer get(char[] dst, int offset, int length) {
        if (dst == null) Fail.nothing("Cannot read the array length because \"dst\" is null");
        if (offset < 0 || length < 0 || offset + length > dst.length) throw new IndexOutOfBoundsException();
        if (length > remaining()) throw new IllegalStateException();
        for (int i = 0; i < length; i++) dst[offset + i] = get();
        return this;
    }
    public int read(CharBuffer target) {
        if (target == null) Fail.nothing("Cannot invoke \"java.nio.CharBuffer.remaining()\" because \"target\" is null");
        if (!hasRemaining()) return -1;
        int n = 0;
        while (hasRemaining() && target.hasRemaining()) {
            target.put(get());
            n++;
        }
        return n;
    }
    public int compareTo(CharBuffer that) {
        int n = remaining(), m = that.remaining();
        int k = n < m ? n : m;
        for (int i = 0; i < k; i++) {
            char a = charAt(i), b = that.charAt(i);
            if (a != b) return a - b;
        }
        return n - m;
    }
    public String toString() {
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < remaining(); i++) b.append(charAt(i));
        return b.toString();
    }

    static class Array extends CharBuffer {
        final char[] data;
        final int base;

        Array(char[] data, int base, int capacity) {
            super(capacity);
            this.data = data;
            this.base = base;
        }
        public CharBuffer put(char c) {
            if (!hasRemaining()) throw new IllegalStateException();
            data[base + position++] = c;
            return this;
        }
        public CharBuffer put(int index, char c) {
            if (index < 0 || index >= limit) throw new IndexOutOfBoundsException();
            data[base + index] = c;
            return this;
        }
        public char get() {
            if (!hasRemaining()) throw new IllegalStateException();
            return data[base + position++];
        }
        public char get(int index) {
            if (index < 0 || index >= limit) throw new IndexOutOfBoundsException();
            return data[base + index];
        }
        public CharSequence subSequence(int start, int end) {
            if (start < 0 || start > end || end > remaining()) throw new IndexOutOfBoundsException();
            StringBuilder b = new StringBuilder();
            for (int i = start; i < end; i++) b.append(charAt(i));
            return b.toString();
        }
    }
}
