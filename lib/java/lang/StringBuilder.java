package java.lang;

public final class StringBuilder implements java.io.Serializable, Comparable<StringBuilder>, CharSequence {
    Chars value;
    private int count;
    private boolean wide;

    public StringBuilder() {
        value = Mem.chars(16);
    }

    public StringBuilder(int capacity) {
        if (capacity < 0) Fail.size(capacity);
        value = Text.room(capacity);
    }

    public StringBuilder(String str) {
        value = Mem.chars(str.length() + 16);
        append(str);
    }

    public StringBuilder(CharSequence seq) {
        value = Mem.chars(seq.length() + 16);
        append(seq);
    }

    static boolean high(Chars c, int from, int to) {
        for (int i = from; i < to; i++) if (Mem.get(c, i) > 255) return true;
        return false;
    }

    static boolean high(CharSequence s, int from, int to) {
        for (int i = from; i < to; i++) if (s.charAt(i) > 255) return true;
        return false;
    }

    // Makes room for this many characters in all.
    void room(int n) {
        room(n, false);
    }

    void room(int n, boolean high) {
        if (n < 0 || n == 2147483647) Fail.raise(new OutOfMemoryError("Required length exceeds implementation limit"), "");
        int old = Mem.size(value), size = old;
        if (n > old) {
            boolean first = high && !wide;
            size = first ? (n > old + 2 ? n : old + 2) : (n > 2 * old + 2 || old > 200000000 ? n : 2 * old + 2);
        }
        if (high) wide = true;
        if (size != old) {
            Chars c = Text.room(size);
            Mem.copy(c, 0, value, 0, old);
            value = c;
        }
    }

    // Moves what is behind `at` to make a gap of `n` characters.
    void gap(int at, int n) {
        gap(at, n, false);
    }

    void gap(int at, int n, boolean high) {
        if (Mem.outside(at, count + 1)) Fail.range(at, count, count, null);
        room(count + n, high);
        Mem.copy(value, at + n, value, at, count - at);
        count += n;
    }

    void append(Chars c, int from, int to) {
        room(count + to - from, high(c, from, to));
        Mem.copy(value, count, c, from, to - from);
        count += to - from;
    }

    void appendArray(Chars c, int from, int to) {
        boolean h = high(c, from, to);
        room(count + to - from);
        if (h) wide = true;
        Mem.copy(value, count, c, from, to - from);
        count += to - from;
    }

    // The text of a number, which lies in memory.
    StringBuilder number(int n) {
        room(count + n);
        for (int i = 0; i < n; i++) Mem.set(value, count + i, Mem.load8(Numbers.TEXT + i));
        count += n;
        return this;
    }

    public StringBuilder append(CharSequence s) {
        if (s == null || s instanceof String) return append((String) s);
        return append(s, 0, s.length());
    }

    public StringBuilder append(CharSequence s, int start, int end) {
        if (s == null) s = "null";
        int n = s.length();
        if (start < 0 || start > end || end > n) Fail.raise(new IndexOutOfBoundsException(Fail.ends(start, end, n)), "");
        int at = count;
        room(at + end - start, high(s, start, end));
        put(at, s, start, end, at + end - start);
        return this;
    }

    // Writes at `at`, where there is room. `charAt` can change this builder, too; it still ends up with `size` characters.
    void put(int at, CharSequence s, int start, int end, int size) {
        for (int i = start; i < end; i++) {
            char c = s.charAt(i);
            Mem.set(value, at + i - start, c);
        }
        count = size;
    }

    public StringBuilder append(Object obj) {
        return append(String.valueOf(obj)); //@173
    }

    public StringBuilder append(String str) {
        String s = Text.of(str);
        append(s.text(), 0, s.length);
        return this;
    }

    public StringBuilder append(boolean b) {
        return append(Text.of(b));
    }

    public StringBuilder append(char c) {
        int n = count;
        room(n + 1, c > 255);
        Mem.set(value, n, c);
        count = n + 1;
        return this;
    }

    public StringBuilder append(char[] str) {
        int n = str.length;
        appendArray(Mem.data(str), 0, n);
        return this;
    }

    public StringBuilder append(char[] str, int offset, int len) {
        int n = str.length, end = offset + len;
        if (offset < 0 || offset > end || end > n) Fail.raise(new IndexOutOfBoundsException(Fail.ends(offset, end, n)), "");
        appendArray(Mem.data(str), offset, end);
        return this;
    }

    public StringBuilder append(double d) {
        // As much room as the JDK makes, which `capacity` shows.
        room(count + 24);
        return number(Numbers.text(d));
    }

    public StringBuilder append(float f) {
        room(count + 15);
        return number(Numbers.text(f));
    }

    public StringBuilder append(int i) {
        return number(Numbers.text(i));
    }

    public StringBuilder append(long lng) {
        return number(Numbers.text(lng));
    }

    public StringBuilder appendCodePoint(int codePoint) {
        if (codePoint >>> 16 == 0) return append((char) codePoint);
        if (!Character.isValidCodePoint(codePoint)) Fail.codePoint(codePoint);
        return append(Character.highSurrogate(codePoint)).append(Character.lowSurrogate(codePoint));
    }

    public int capacity() {
        return Mem.size(value);
    }

    public char charAt(int index) {
        if (Mem.outside(index, count)) Fail.outside(index, count, "java.lang.AbstractStringBuilder.charAt(AbstractStringBuilder.java:435)\njava.lang.StringBuilder.charAt(StringBuilder.java:91)");
        return Mem.get(value, index);
    }

    public int codePointAt(int index) {
        if (Mem.outside(index, count)) Fail.outside(index, count, null);
        return Text.codePoint(value, index, count);
    }

    public int compareTo(StringBuilder another) {
        Chars c = value, d = another.value;
        int n = count < another.count ? count : another.count;
        for (int i = 0; i < n; i++) if (Mem.get(c, i) != Mem.get(d, i)) return Mem.get(c, i) - Mem.get(d, i);
        return count - another.count;
    }

    public StringBuilder delete(int start, int end) {
        if (end > count) end = count;
        if (start < 0 || start > end) Fail.range(start, end, count, null);
        Mem.copy(value, start, value, end, count - end);
        count -= end - start;
        return this;
    }

    public StringBuilder deleteCharAt(int index) {
        if (Mem.outside(index, count)) Fail.outside(index, count, "java.lang.AbstractStringBuilder.deleteCharAt(AbstractStringBuilder.java:1087)\njava.lang.StringBuilder.deleteCharAt(StringBuilder.java:298)");
        return delete(index, index + 1);
    }

    public void ensureCapacity(int minimumCapacity) {
        if (minimumCapacity > 0) room(minimumCapacity);
    }

    public void getChars(int srcBegin, int srcEnd, char[] dst, int dstBegin) {
        if (srcBegin < 0 || srcBegin > srcEnd || srcEnd > count) Fail.range(srcBegin, srcEnd, count, null);
        int n = dst.length, end = dstBegin + srcEnd - srcBegin;
        if (dstBegin < 0 || dstBegin > end || end > n) Fail.raise(new IndexOutOfBoundsException(Fail.ends(dstBegin, end, n)), "");
        Mem.copy(Mem.data(dst), dstBegin, value, srcBegin, srcEnd - srcBegin);
    }

    public int indexOf(String tgtStr) {
        return indexOf(tgtStr, 0);
    }

    public int indexOf(String tgtStr, int fromIndex) {
        int m = tgtStr.length();
        return Text.find(value, count, tgtStr.text(), m, fromIndex);
    }

    StringBuilder insert(int at, Chars c, int from, int to) {
        gap(at, to - from, high(c, from, to));
        Mem.copy(value, at, c, from, to - from);
        return this;
    }

    public StringBuilder insert(int offset, CharSequence s) {
        if (s == null || s instanceof String) return insert(offset, (String) s);
        return insert(offset, s, 0, s.length());
    }

    public StringBuilder insert(int dstOffset, CharSequence s, int start, int end) {
        if (s == null) s = "null";
        if (Mem.outside(dstOffset, count + 1)) Fail.range(dstOffset, count, count, null);
        int size = count, n = s.length(), now = count;
        if (start < 0 || start > end || end > n) Fail.raise(new IndexOutOfBoundsException(Fail.ends(start, end, n)), "");
        Chars old = value;
        count = size;
        gap(dstOffset, end - start, high(s, start, end));
        // If `s` is this builder, it changes while it is read, unless it had to grow. The JDK does the same.
        if (s == this) for (int i = start; i < end; i++) Mem.set(value, dstOffset + i - start, Mem.get(old, i));
        else {
            count = now;
            put(dstOffset, s, start, end, size + end - start);
        }
        return this;
    }

    public StringBuilder insert(int offset, Object obj) {
        return insert(offset, obj == null ? "null" : obj.toString());
    }

    public StringBuilder insert(int offset, String str) {
        String s = Text.of(str);
        return insert(offset, s.text(), 0, s.length);
    }

    public StringBuilder insert(int offset, boolean b) {
        return insert(offset, Text.of(b));
    }

    public StringBuilder insert(int offset, char c) {
        gap(offset, 1, c > 255);
        Mem.set(value, offset, c);
        return this;
    }

    public StringBuilder insert(int offset, char[] str) {
        if (Mem.outside(offset, count + 1)) Fail.range(offset, count, count, null);
        int n = str.length;
        return insert(offset, Mem.data(str), 0, n);
    }

    public StringBuilder insert(int index, char[] str, int offset, int len) {
        if (Mem.outside(index, count + 1)) Fail.range(index, count, count, null);
        int n = str.length, end = offset + len;
        if (offset < 0 || offset > end || end > n) Fail.range(offset, end, n, null);
        return insert(index, Mem.data(str), offset, end);
    }

    public StringBuilder insert(int offset, double d) {
        return insert(offset, Text.of(d));
    }

    public StringBuilder insert(int offset, float f) {
        return insert(offset, Text.of(f));
    }

    public StringBuilder insert(int offset, int i) {
        return insert(offset, Text.of(i));
    }

    public StringBuilder insert(int offset, long l) {
        return insert(offset, Text.of(l));
    }

    public int lastIndexOf(String tgtStr) {
        return lastIndexOf(tgtStr, count);
    }

    public int lastIndexOf(String tgtStr, int fromIndex) {
        Chars d = tgtStr.value;
        return Text.findLast(value, count, d == null ? tgtStr.text() : d, tgtStr.length, fromIndex);
    }

    public int length() {
        return count;
    }

    public StringBuilder repeat(CharSequence cs, int count) {
        if (count < 0) Fail.argument("count is negative: " + count);
        if (count == 0) return this;
        if (cs == null) cs = "null";
        int n = cs.length(), at = this.count;
        // Like the JDK, which asks for the length again.
        if (count == 1) return append(cs, 0, n);
        if (n == 0) return this;
        if (n == 1) return repeat(cs.charAt(0), count);
        if (count > 2147483647 / n) room(-1);
        room(at + n * count);
        put(at, cs, 0, n, at + n * count);
        for (int i = 1; i < count; i++) Mem.copy(value, at + i * n, value, at, n);
        return this;
    }

    public StringBuilder repeat(int codePoint, int count) {
        if (count < 0) Fail.argument("count is negative: " + count);
        if (count > 0 && !Character.isValidCodePoint(codePoint)) Fail.codePoint(codePoint);
        room(this.count + count * Character.charCount(codePoint));
        for (; count > 0; count--) appendCodePoint(codePoint);
        return this;
    }

    public StringBuilder replace(int start, int end, String str) {
        if (end > count) end = count;
        if (start < 0 || start > end) Fail.range(start, end, count, null);
        int m = str.length();
        String s = str;
        room(count + m - (end - start), high(s.text(), 0, m));
        Mem.copy(value, start + m, value, end, count - end);
        Mem.copy(value, start, s.text(), 0, m);
        count += m - (end - start);
        return this;
    }

    public StringBuilder reverse() {
        Chars c = value;
        boolean pairs = false;
        for (int i = 0, j = count - 1; i <= j; i++, j--) {
            char a = Mem.get(c, i), b = Mem.get(c, j);
            pairs |= Character.isSurrogate(a) | Character.isSurrogate(b);
            Mem.set(c, i, b);
            Mem.set(c, j, a);
        }
        for (int i = 1; pairs && i < count; i++) {
            char a = Mem.get(c, i - 1), b = Mem.get(c, i);
            if (Character.isLowSurrogate(a) && Character.isHighSurrogate(b)) {
                Mem.set(c, i - 1, b);
                Mem.set(c, i, a);
                i++;
            }
        }
        return this;
    }

    public void setCharAt(int index, char ch) {
        if (Mem.outside(index, count)) Fail.outside(index, count, "java.lang.AbstractStringBuilder.setCharAt(AbstractStringBuilder.java:598)\njava.lang.StringBuilder.setCharAt(StringBuilder.java:91)");
        if (ch > 255) wide = true;
        Mem.set(value, index, ch);
    }

    public void setLength(int newLength) {
        if (newLength < 0) Fail.raise(new StringIndexOutOfBoundsException("String index out of range: " + newLength), "");
        // What `room` adds is 0 already.
        int old = Mem.size(value);
        room(newLength);
        for (int i = count; i < newLength && i < old; i++) Mem.set(value, i, 0);
        count = newLength;
    }

    public CharSequence subSequence(int start, int end) {
        return substring(start, end);
    }

    public String substring(int start) {
        return substring(start, count);
    }

    public String substring(int start, int end) {
        if (start < 0 || start > end || end > count) Fail.range(start, end, count, null);
        return start == end ? "" : String.part(value, start, end);
    }

    public String toString() {
        return count == 0 ? "" : String.part(value, 0, count);
    }
}
