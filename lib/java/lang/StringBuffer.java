package java.lang;

public final class StringBuffer implements java.io.Serializable, Comparable<StringBuffer>, CharSequence {
    private final StringBuilder b;

    public StringBuffer() {
        b = new StringBuilder();
    }

    public StringBuffer(int capacity) {
        b = new StringBuilder(capacity);
    }

    public StringBuffer(String str) {
        b = new StringBuilder(str);
    }

    public StringBuffer(CharSequence seq) {
        b = new StringBuilder(seq);
    }

    public int compareTo(StringBuffer another) {
        return b.compareTo(another.b);
    }

    public int length() { return b.length(); }
    public int capacity() { return b.capacity(); }
    public void ensureCapacity(int minimumCapacity) { b.ensureCapacity(minimumCapacity); }
    public void setLength(int newLength) { b.setLength(newLength); }
    public char charAt(int index) { return b.charAt(index); }
    public int codePointAt(int index) { return b.codePointAt(index); }
    public void getChars(int srcBegin, int srcEnd, char[] dst, int dstBegin) { b.getChars(srcBegin, srcEnd, dst, dstBegin); }
    public void setCharAt(int index, char ch) { b.setCharAt(index, ch); }

    public StringBuffer append(Object obj) { b.append(obj); return this; }
    public StringBuffer append(String str) { b.append(str); return this; }
    public StringBuffer append(StringBuffer sb) { b.append(sb == null ? "null" : sb.toString()); return this; }
    public StringBuffer append(CharSequence s) { b.append(s); return this; }
    public StringBuffer append(CharSequence s, int start, int end) { b.append(s, start, end); return this; }
    public StringBuffer append(char[] str) { b.append(str); return this; }
    public StringBuffer append(char[] str, int offset, int len) { b.append(str, offset, len); return this; }
    public StringBuffer append(boolean v) { b.append(v); return this; }
    public StringBuffer append(char c) { b.append(c); return this; }
    public StringBuffer append(int i) { b.append(i); return this; }
    public StringBuffer appendCodePoint(int codePoint) { b.appendCodePoint(codePoint); return this; }
    public StringBuffer append(long lng) { b.append(lng); return this; }
    public StringBuffer append(float f) { b.append(f); return this; }
    public StringBuffer append(double d) { b.append(d); return this; }

    public StringBuffer delete(int start, int end) { b.delete(start, end); return this; }
    public StringBuffer deleteCharAt(int index) { b.deleteCharAt(index); return this; }
    public StringBuffer replace(int start, int end, String str) { b.replace(start, end, str); return this; }
    public String substring(int start) { return b.substring(start); }
    public CharSequence subSequence(int start, int end) { return b.subSequence(start, end); }
    public String substring(int start, int end) { return b.substring(start, end); }

    public StringBuffer insert(int index, char[] str, int offset, int len) { b.insert(index, str, offset, len); return this; }
    public StringBuffer insert(int offset, Object obj) { b.insert(offset, obj); return this; }
    public StringBuffer insert(int offset, String str) { b.insert(offset, str); return this; }
    public StringBuffer insert(int offset, char[] str) { b.insert(offset, str); return this; }
    public StringBuffer insert(int dstOffset, CharSequence s) { b.insert(dstOffset, s); return this; }
    public StringBuffer insert(int dstOffset, CharSequence s, int start, int end) { b.insert(dstOffset, s, start, end); return this; }
    public StringBuffer insert(int offset, boolean v) { b.insert(offset, v); return this; }
    public StringBuffer insert(int offset, char c) { b.insert(offset, c); return this; }
    public StringBuffer insert(int offset, int i) { b.insert(offset, i); return this; }
    public StringBuffer insert(int offset, long l) { b.insert(offset, l); return this; }
    public StringBuffer insert(int offset, float f) { b.insert(offset, f); return this; }
    public StringBuffer insert(int offset, double d) { b.insert(offset, d); return this; }

    public int indexOf(String str) { return b.indexOf(str); }
    public int indexOf(String str, int fromIndex) { return b.indexOf(str, fromIndex); }
    public int lastIndexOf(String str) { return b.lastIndexOf(str); }
    public int lastIndexOf(String str, int fromIndex) { return b.lastIndexOf(str, fromIndex); }
    public StringBuffer reverse() { b.reverse(); return this; }
    public StringBuffer repeat(int codePoint, int count) { b.repeat(codePoint, count); return this; }
    public StringBuffer repeat(CharSequence cs, int count) { b.repeat(cs, count); return this; }
    public String toString() { return b.toString(); }
}
