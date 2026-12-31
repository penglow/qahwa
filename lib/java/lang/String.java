package java.lang;

public final class String implements java.io.Serializable, Comparable<String>, CharSequence, java.lang.constant.Constable, java.lang.constant.ConstantDesc { //@144
    public static final Comparator<String> CASE_INSENSITIVE_ORDER = new String$CaseInsensitiveComparator();

    // The compiler writes constants with these three fields, in this order. A constant has no `value` until
    // it is first read; until then `hash` is the address of its text in memory.
    private Chars value;
    final int length;
    private int hash;

    String(Chars value, int length) {
        this.value = value;
        this.length = length;
    }

    // The text at an address: twice its length, plus 1 if every unit takes two bytes, and the units.
    static String at(int address) {
        String s = new String((Chars) null, Mem.load32(address) >>> 1);
        s.hash = address;
        return s;
    }

    // The array that starts with the units of this string. It may be longer.
    Chars text() {
        Chars c = value;
        return c != null ? c : load();
    }

    Chars load() {
        int at = hash + 4, n = length;
        Chars c = Mem.chars(n);
        if ((Mem.load32(hash) & 1) == 0) {
            for (int i = 0; i < n; i++) Mem.set(c, i, Mem.load8(at + i));
        } else {
            for (int i = 0; i < n; i++) Mem.set(c, i, Mem.load8(at + 2 * i) | Mem.load8(at + 2 * i + 1) << 8);
        }
        value = c;
        hash = 0;
        return c;
    }

    // Part of an array.
    static String part(Chars c, int from, int to) {
        Chars d = Mem.chars(to - from);
        Mem.copy(d, 0, c, from, to - from);
        return new String(d, to - from);
    }

    static String part(char[] value, int offset, int count) {
        int n = value.length;
        if ((offset | count | offset + count | n - offset - count) < 0) Fail.count(offset, count, n);
        return part(Mem.data(value), offset, offset + count);
    }

    // Does the JDK store it with two bytes for each character? Its code has other line numbers then.
    boolean wide() {
        Chars c = text();
        for (int i = 0; i < length; i++) if (Mem.get(c, i) > 255) return true;
        return false;
    }

    public String() {
        this.value = Mem.chars(0);
        this.length = 0;
    }

    public String(String original) {
        this.value = original.value;
        this.length = original.length;
        if (value == null) value = original.text();
        this.hash = original.hash;
    }

    public String(StringBuilder asb) {
        if (asb == null) Fail.nothing("Cannot invoke \"java.lang.AbstractStringBuilder.getValue()\" because \"asb\" is null");
        int n = asb.length();
        Chars c = Mem.chars(n);
        Mem.copy(c, 0, asb.value, 0, n);
        this.value = c;
        this.length = n;
    }

    public String(char[] value) {
        this(value, 0, value.length);
    }

    public String(char[] value, int offset, int count) {
        String s = part(value, offset, count);
        this.value = s.value;
        this.length = count;
    }

    public String(int[] codePoints, int offset, int count) {
        int n = codePoints.length;
        if ((offset | count | offset + count | n - offset - count) < 0) Fail.count(offset, count, n);
        StringBuilder b = new StringBuilder(count);
        for (int i = offset; i < offset + count; i++) {
            if (!Character.isValidCodePoint(codePoints[i])) Fail.argument(Integer.toString(codePoints[i]));
            b.appendCodePoint(codePoints[i]);
        }
        this.value = b.value;
        this.length = b.length();
    }

    public String(byte[] bytes) {
        this(bytes, 0, bytes.length);
    }

    public String(byte[] bytes, int offset, int length) {
        int n = bytes.length;
        if ((offset | length | offset + length | n - offset - length) < 0) Fail.count(offset, length, n);
        String s = Utf8.decode(bytes, offset, offset + length, 2);
        this.value = s.value;
        this.length = s.length;
    }

    static String decoded(byte[] bytes, int offset, int length, Charset charset) {
        int n = bytes.length;
        if ((offset | length | offset + length | n - offset - length) < 0) Fail.count(offset, length, n);
        return Utf8.decode(bytes, offset, offset + length, charset.kind());
    }
    public String(byte[] bytes, Charset charset) {
        if (charset == null) Fail.nothing(null);
        String s = decoded(bytes, 0, bytes.length, charset);
        this.value = s.value;
        this.length = s.length;
    }
    public String(byte[] bytes, int offset, int length, Charset charset) {
        if (charset == null) Fail.nothing(null);
        String s = decoded(bytes, offset, length, charset);
        this.value = s.value;
        this.length = s.length;
    }
    static Charset charset(String name) throws UnsupportedEncodingException {
        if (name == null) Fail.nothing(null);
        try {
            return Charset.forName(name);
        } catch (IllegalArgumentException e) {
            throw new UnsupportedEncodingException(name);
        }
    }
    public String(byte[] bytes, String charsetName) throws UnsupportedEncodingException {
        Charset cs = charset(charsetName);
        String s = decoded(bytes, 0, bytes.length, cs);
        this.value = s.value;
        this.length = s.length;
    }
    public String(byte[] bytes, int offset, int length, String charsetName) throws UnsupportedEncodingException {
        Charset cs = charset(charsetName);
        String s = decoded(bytes, offset, length, cs);
        this.value = s.value;
        this.length = s.length;
    }
    public byte[] getBytes() {
        return getBytes(StandardCharsets.UTF_8);
    }
    public byte[] getBytes(Charset charset) {
        if (charset == null) Fail.nothing(null);
        return Utf8.encode(this, charset.kind());
    }
    public byte[] getBytes(String charsetName) throws UnsupportedEncodingException {
        return getBytes(charset(charsetName));
    }

    public String(byte[] ascii, int hibyte) {
        this(ascii, hibyte, 0, ascii.length);
    }

    public String(byte[] ascii, int hibyte, int offset, int count) {
        int n = ascii.length;
        if ((offset | count | offset + count | n - offset - count) < 0) Fail.count(offset, count, n);
        Chars c = Mem.chars(count);
        for (int i = 0; i < count; i++) Mem.set(c, i, hibyte << 8 | ascii[offset + i] & 255);
        this.value = c;
        this.length = count;
    }

    public char charAt(int index) {
        if (Mem.outside(index, length)) {
            Fail.outside(index, length, wide() ? "java.lang.StringUTF16.checkIndex(StringUTF16.java:1650)\njava.lang.StringUTF16.charAt(StringUTF16.java:1551)\njava.lang.String.charAt(String.java:1626)"
                : "java.lang.StringLatin1.charAt(StringLatin1.java:45)\njava.lang.String.charAt(String.java:1624)");
        }
        Chars c = value;
        return Mem.get(c != null ? c : load(), index);
    }

    public int codePointAt(int index) {
        if (Mem.outside(index, length)) Fail.outside(index, length, null);
        return Text.codePoint(text(), index, length);
    }

    public int codePointCount(int beginIndex, int endIndex) {
        if (beginIndex < 0 || beginIndex > endIndex || endIndex > length) throw new IndexOutOfBoundsException("Range [" + beginIndex + ", " + endIndex + ") out of bounds for length " + length);
        Chars c = text();
        int n = 0;
        for (int i = beginIndex; i < endIndex; i++) {
            n++;
            if (cAt(c, i) >= 0xD800 && cAt(c, i) <= 0xDBFF && i + 1 < endIndex
                && cAt(c, i + 1) >= 0xDC00 && cAt(c, i + 1) <= 0xDFFF) i++;
        }
        return n;
    }
    private static int cAt(Chars c, int i) {
        return Mem.get(c, i);
    }

    public int compareTo(String anotherString) {
        Chars d = anotherString.value; //@2105
        if (d == null) d = anotherString.text();
        Chars c = text();
        int n = length < anotherString.length ? length : anotherString.length;
        for (int i = 0; i < n; i++) if (Mem.get(c, i) != Mem.get(d, i)) return Mem.get(c, i) - Mem.get(d, i);
        return length - anotherString.length;
    }

    public int compareToIgnoreCase(String s2) {
        Chars d = s2.value;
        if (d == null) d = s2.text();
        Chars c = text();
        int m = s2.length, n = length < m ? length : m;
        for (int i = 0; i < n; i++) {
            int a = Mem.get(c, i), b = Mem.get(d, i);
            if (a == b) continue;
            int x = Text.around(c, 0, i, length), y = Text.around(d, 0, i, m);
            // The JDK looks at single units if one of the two is stored with one byte for each.
            if ((x | y) >>> 16 == 0 || wide() && s2.wide()) {
                a = x;
                b = y;
            }
            a = Unicode.fold(a);
            b = Unicode.fold(b);
            if (a != b) return a - b;
        }
        return length - m;
    }

    public String concat(String str) {
        return str.isEmpty() ? this : Text.join(this, str);
    }

    public boolean contains(CharSequence s) {
        return indexOf(s.toString()) >= 0;
    }

    public boolean contentEquals(CharSequence cs) {
        int n = cs.length();
        if (n != length) return false;
        Chars c = text();
        for (int i = 0; i < n; i++) if (Mem.get(c, i) != cs.charAt(i)) return false;
        return true;
    }

    public static String copyValueOf(char[] value) {
        return part(value, 0, value.length);
    }

    public static String copyValueOf(char[] value, int offset, int count) {
        return part(value, offset, count);
    }

    public boolean endsWith(String suffix) {
        return startsWith(suffix, length - suffix.length());
    }

    public boolean equals(Object a) {
        if (this == a) return true;
        if (!(a instanceof String)) return false;
        String s = (String) a;
        int n = length;
        if (n != s.length) return false;
        Chars c = text(), d = s.text();
        for (int i = 0; i < n; i++) if (Mem.get(c, i) != Mem.get(d, i)) return false;
        return true;
    }

    public boolean equalsIgnoreCase(String a) {
        return this == a || a != null && a.length == length && regionMatches(true, 0, a, 0, length);
    }

    public void getChars(int srcBegin, int srcEnd, char[] dst, int dstBegin) {
        if (srcBegin < 0 || srcBegin > srcEnd || srcEnd > length) Fail.range(srcBegin, srcEnd, length, null);
        int n = dst.length, count = srcEnd - srcBegin;
        if ((dstBegin | n - dstBegin - count) < 0) Fail.count(dstBegin, count, n);
        Mem.copy(Mem.data(dst), dstBegin, text(), srcBegin, count);
    }

    public int hashCode() {
        Chars c = text();
        int h = hash, n = length;
        if (h == 0) {
            for (int i = 0; i < n; i++) h = 31 * h + Mem.get(c, i);
            hash = h;
        }
        return h;
    }

    public int indexOf(String str) {
        if (str == null) Fail.nothing("Cannot invoke \"String.coder()\" because \"str\" is null");
        return Text.find(text(), length, str.text(), str.length, 0);
    }

    public int indexOf(String tgtStr, int fromIndex) {
        int m = tgtStr.length();
        return Text.find(text(), length, tgtStr.text(), m, fromIndex);
    }

    public int indexOf(String str, int beginIndex, int endIndex) {
        int m = str.length();
        if (beginIndex < 0 || beginIndex > endIndex || endIndex > length) Fail.range(beginIndex, endIndex, length, null);
        return Text.find(text(), endIndex, str.text(), m, beginIndex);
    }

    public int indexOf(int ch) {
        return Text.find(text(), ch, 0, length);
    }

    public int indexOf(int ch, int fromIndex) {
        return Text.find(text(), ch, fromIndex < 0 ? 0 : fromIndex, length);
    }

    public int indexOf(int ch, int beginIndex, int endIndex) {
        if (beginIndex < 0 || beginIndex > endIndex || endIndex > length) Fail.range(beginIndex, endIndex, length, null);
        return Text.find(text(), ch, beginIndex, endIndex);
    }

    public String intern() {
        return Pool.intern(this);
    }

    public boolean isBlank() {
        return strip(true, false) == length;
    }

    public boolean isEmpty() {
        return length == 0;
    }

    public static String join(CharSequence delimiter, CharSequence... elements) {
        String d = delimiter.toString(); //@3541
        StringBuilder b = new StringBuilder();
        int n = elements.length; //@3542
        for (int i = 0; i < n; i++) {
            if (i > 0) b.append(d);
            b.append(String.valueOf(elements[i])); //@3544
        }
        return b.toString();
    }

    public static String join(CharSequence delimiter, Iterable<? extends CharSequence> elements) {
        Objects.requireNonNull(delimiter); //@3635
        Objects.requireNonNull(elements); //@3636
        String d = delimiter.toString(); //@3637
        StringBuilder b = new StringBuilder();
        boolean more = false;
        for (CharSequence s : elements) { //@3640
            if (more) b.append(d);
            b.append(String.valueOf(s)); //@3644
            more = true;
        }
        return b.toString();
    }

    public int lastIndexOf(String tgtStr) {
        return lastIndexOf(tgtStr, length);
    }

    public int lastIndexOf(String tgtStr, int fromIndex) {
        Chars d = tgtStr.value;
        return Text.findLast(text(), length, d == null ? tgtStr.text() : d, tgtStr.length, fromIndex);
    }

    public int lastIndexOf(int ch) {
        return Text.findLast(text(), length, ch, length - 1);
    }

    public int lastIndexOf(int ch, int fromIndex) {
        return Text.findLast(text(), length, ch, fromIndex);
    }

    public int length() {
        return length;
    }

    public boolean regionMatches(int toffset, String other, int ooffset, int len) {
        return regionMatches(false, toffset, other, ooffset, len);
    }

    public boolean regionMatches(boolean ignoreCase, int toffset, String other, int ooffset, int len) {
        int m = other.length();
        if (ooffset < 0 || toffset < 0 || toffset > (long) length - len || ooffset > (long) m - len) return false;
        Chars c = text(), d = other.text();
        for (int i = 0; i < len; i++) {
            if (Mem.get(c, toffset + i) == Mem.get(d, ooffset + i)) continue;
            if (!ignoreCase) return false;
            int x = Text.around(c, toffset, toffset + i, toffset + len), y = Text.around(d, ooffset, ooffset + i, ooffset + len);
            if (Unicode.fold(x) != Unicode.fold(y)) return false;
        }
        return true;
    }

    public String repeat(int count) {
        if (count < 0) Fail.argument("count is negative: " + count);
        if (count == 1) return this;
        if (count == 0 || length == 0) return "";
        int n = length;
        Chars c = text(), d;
        if (n > 2147483647 / count) Fail.raise(new OutOfMemoryError("Required length exceeds implementation limit"), "");
        d = Text.room(n * count);
        for (int i = 0; i < count; i++) Mem.copy(d, i * n, c, 0, n);
        return new String(d, n * count);
    }

    public String replace(CharSequence target, CharSequence replacement) {
        String t = target.toString(), r = replacement.toString();
        Chars c = text(), d = t.text();
        int m = t.length;
        if (m == 1 && r.length == 1) return replace(t.charAt(0), r.charAt(0));
        int i = Text.find(c, length, d, m, 0);
        if (i < 0) return this;
        StringBuilder b = new StringBuilder(length + 16);
        int from = 0;
        while (i >= 0 && i <= length) {
            b.append(c, from, i);
            b.append(r);
            from = i + m;
            // Every place counts for an empty target.
            if (m == 0) {
                if (i == length) break;
                b.append(c, i, i + 1);
                from = i + 1;
            }
            i = Text.find(c, length, d, m, from);
        }
        if (from < length) b.append(c, from, length);
        return b.toString();
    }

    public String replace(char oldChar, char newChar) {
        int n = length, i = 0;
        Chars c = text();
        while (i < n && Mem.get(c, i) != oldChar) i++;
        if (i == n || oldChar == newChar) return this;
        Chars d = Mem.chars(n);
        Mem.copy(d, 0, c, 0, n);
        for (; i < n; i++) if (Mem.get(c, i) == oldChar) Mem.set(d, i, newChar);
        return new String(d, n);
    }

    static boolean literalPattern(String regex) {
        int n = regex.length();
        if (n == 0) return false;
        for (int i = 0; i < n; i++) {
            char c = regex.charAt(i);
            if (c >= 0xD800 && c <= 0xDFFF) return false;
            if (c < 128 && ".$|()[]{}?*+\\^$".indexOf(c) >= 0) return false;
        }
        return true;
    }

    static String[] splitLiteral(String s, String regex, int limit) {
        int n = s.length(), m = regex.length();
        if (limit == 1) return new String[] { s };
        String[] parts = new String[8];
        int count = 0, from = 0, at = 0;
        while (at <= n - m && (limit <= 0 || count < limit - 1)) {
            int found = s.indexOf(regex, at);
            if (found < 0) break;
            if (count == parts.length) {
                String[] a = new String[count * 2];
                System.arraycopy(parts, 0, a, 0, count);
                parts = a;
            }
            parts[count++] = s.cut(from, found);
            from = found + m;
            at = from == found ? found + 1 : from;
        }
        if (from == 0) return new String[] { s };
        if (count == parts.length) {
            String[] a = new String[count + 1];
            System.arraycopy(parts, 0, a, 0, count);
            parts = a;
        }
        parts[count++] = s.cut(from, n);
        if (limit == 0) while (count > 0 && parts[count - 1].length() == 0) count--;
        String[] all = new String[count];
        for (int i = 0; i < count; i++) all[i] = parts[i];
        return all;
    }

    public boolean matches(String regex) {
        if (regex == null) Fail.nothing("Cannot invoke \"String.isEmpty()\" because \"this.pattern\" is null");
        if (literalPattern(regex)) return equals(regex);
        return Rx.matches(this, regex);
    }
    public String replaceAll(String regex, String replacement) {
        if (regex == null) Fail.nothing("Cannot invoke \"String.isEmpty()\" because \"this.pattern\" is null");
        if (literalPattern(regex)) {
            int i = indexOf(regex);
            if (i < 0) return this;
            if (replacement == null) Fail.nothing("Cannot invoke \"String.length()\" because \"replacement\" is null");
            if (replacement.indexOf('$') < 0 && replacement.indexOf('\\') < 0) return replace(regex, replacement);
        }
        return Rx.replaceAll(this, regex, replacement);
    }
    public String replaceFirst(String regex, String replacement) {
        if (regex == null) Fail.nothing("Cannot invoke \"String.isEmpty()\" because \"this.pattern\" is null");
        if (replacement == null) Fail.nothing("replacement");
        if (literalPattern(regex) && replacement.indexOf('$') < 0 && replacement.indexOf('\\') < 0) {
            int i = indexOf(regex);
            return i < 0 ? this : cut(0, i) + replacement + cut(i + regex.length(), length);
        }
        return Rx.replaceFirst(this, regex, replacement);
    }

    public String[] split(String regex) {
        return split(regex, 0);
    }

    public String[] split(String regex, int limit) {
        if (regex == null) Fail.nothing("Cannot invoke \"String.isEmpty()\" because \"this.pattern\" is null");
        if (literalPattern(regex) && !regex.equals(" ") && regex.length() > 0) return splitLiteral(this, regex, limit);
        if (regex.equals(" ")) {
            // A single space is a literal in split, unlike most one-character patterns.
            return splitLiteral(this, regex, limit);
        }
        return Rx.split(this, regex, limit);
    }

    public String[] splitWithDelimiters(String regex, int limit) {
        if (regex == null) Fail.nothing("Cannot invoke \"String.length()\" because \"regex\" is null");
        return Rx.splitWithDelimiters(this, regex, limit);
    }

    public boolean startsWith(String prefix) {
        return startsWith(prefix, 0);
    }

    public boolean startsWith(String prefix, int toffset) {
        int m = prefix.length();
        if (toffset < 0 || toffset > length - m) return false;
        Chars c = text(), d = prefix.text();
        for (int i = 0; i < m; i++) if (Mem.get(c, toffset + i) != Mem.get(d, i)) return false;
        return true;
    }

    // Where the text starts or ends without white space: from the left, or from the right.
    int strip(boolean left, boolean plain) {
        Chars c = text();
        int i = left ? 0 : length;
        while (left ? i < length : i > 0) {
            char x = Mem.get(c, left ? i : i - 1);
            if (plain ? x > ' ' : !Character.isWhitespace(x)) break;
            i += left ? 1 : -1;
        }
        return i;
    }

    String cut(int from, int to) {
        return from == 0 && to == length ? this : from >= to ? "" : part(text(), from, to);
    }

    public String strip() {
        return length == 0 ? "" : cut(strip(true, false), strip(false, false));
    }

    public String stripLeading() {
        return cut(strip(true, false), length);
    }

    public String stripTrailing() {
        return cut(0, strip(false, false));
    }

    public String trim() {
        return cut(strip(true, true), strip(false, true));
    }

    public CharSequence subSequence(int beginIndex, int endIndex) {
        if (beginIndex < 0 || beginIndex > endIndex || endIndex > length) {
            Fail.range(beginIndex, endIndex, length, "java.lang.String.substring(String.java:2899)\njava.lang.String.subSequence(String.java:2937)");
        }
        return cut(beginIndex, endIndex);
    }

    public String substring(int beginIndex) {
        if (Mem.outside(beginIndex, length + 1)) Fail.range(beginIndex, length, length, "java.lang.String.substring(String.java:2899)\njava.lang.String.substring(String.java:2872)");
        return cut(beginIndex, length);
    }

    public String substring(int beginIndex, int endIndex) {
        if (beginIndex < 0 || beginIndex > endIndex || endIndex > length) Fail.range(beginIndex, endIndex, length, "java.lang.String.substring(String.java:2899)");
        return cut(beginIndex, endIndex);
    }

    public char[] toCharArray() {
        char[] a = new char[length];
        Mem.copy(Mem.data(a), 0, text(), 0, length);
        return a;
    }

    // The locales that write small and capital letters in their own way cannot be made yet.
    public String toLowerCase(Locale locale) {
        Objects.requireNonNull(locale);
        return Unicode.lower(this);
    }
    public String toUpperCase(Locale locale) {
        Objects.requireNonNull(locale);
        return Unicode.upper(this);
    }

    public String toLowerCase() {
        return Unicode.lower(this);
    }

    public String toString() {
        return this;
    }

    public String toUpperCase() {
        return Unicode.upper(this);
    }

    public static String valueOf(Object a) {
        return a == null ? "null" : a.toString(); //@4530
    }

    public static String valueOf(boolean a) {
        return a ? "true" : "false";
    }

    public static String valueOf(char a) {
        return Text.of(a);
    }

    public static String valueOf(char[] value) {
        return part(value, 0, value.length);
    }

    public static String valueOf(char[] value, int offset, int count) {
        return part(value, offset, count);
    }

    public static String valueOf(double a) {
        return Text.of(a);
    }

    public static String valueOf(float a) {
        return Text.of(a);
    }

    public static String valueOf(int a) {
        return Text.of(a);
    }

    public static String valueOf(long a) {
        return Text.of(a);
    }

    public static String format(String format, Object... args) {
        return format((Locale) null, format, args);
    }

    public static String format(Locale l, String format, Object... args) {
        StringBuilder b = new StringBuilder();
        Format.format(b, format, args);
        return b.toString();
    }

    public String formatted(Object... args) {
        return format(this, args);
    }
    public IntStream chars() {
        return CharSequence.super.chars();
    }
    public Stream<String> lines() {
        return new Ref<String>(new Source.Lines(this));
    }
    public native void getBytes(int srcBegin, int srcEnd, byte[] dst, int dstBegin);
}
