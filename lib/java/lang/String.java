package java.lang;

public final class String implements CharSequence {
    // The compiler writes constants with these three fields, in this order. A constant has no `data` until
    // it is first read; until then `hash` is the address of its text in memory.
    Chars data;
    final int length;
    int hash;

    String(Chars data, int length) {
        this.data = data;
        this.length = length;
    }

    // The text at an address: twice its length, plus 1 if every unit takes two bytes, and the units.
    static String at(int address) {
        String s = new String((Chars) null, Mem.load32(address) >>> 1);
        s.hash = address;
        return s;
    }

    // The array that starts with the units of this string. It may be longer.
    Chars chars() {
        Chars c = data;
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
        data = c;
        hash = 0;
        return c;
    }

    public native String(StringBuilder a) { }
    public native String(byte[] a, String b) { }
    public native String(byte[] a, int b, int c) { }
    public native String(byte[] a) { }
    public native String(char[] a, int b, int c) { }
    public native String(char[] a) { }
    public native String(String a) { }
    public native String() { }
    public native String(byte[] a, int b, int c, String d) { }
    public native String(byte[] a, int b) { }
    public native String(byte[] a, int b, int c, int d) { }
    public native String(int[] a, int b, int c) { }
    public native char charAt(int a);
    public native int codePointAt(int a);
    public native int compareTo(String a);
    public native int compareToIgnoreCase(String a);
    public native String concat(String a);
    public native boolean contains(CharSequence a);
    public native boolean contentEquals(CharSequence a);
    public static native String copyValueOf(char[] a);
    public static native String copyValueOf(char[] a, int b, int c);
    public native boolean endsWith(String a);
    public boolean equals(Object a) {
        if (this == a) return true;
        if (!(a instanceof String)) return false;
        String s = (String) a;
        int n = length;
        if (n != s.length) return false;
        Chars c = chars(), d = s.chars();
        for (int i = 0; i < n; i++) if (Mem.get(c, i) != Mem.get(d, i)) return false;
        return true;
    }
    public native boolean equalsIgnoreCase(String a);
    public native void getChars(int a, int b, char[] c, int d);
    public int hashCode() {
        Chars c = chars();
        int h = hash, n = length;
        if (h == 0) {
            for (int i = 0; i < n; i++) h = 31 * h + Mem.get(c, i);
            hash = h;
        }
        return h;
    }
    public native int indexOf(String a);
    public native int indexOf(String a, int b);
    public native int indexOf(String a, int b, int c);
    public native int indexOf(int a);
    public native int indexOf(int a, int b);
    public native int indexOf(int a, int b, int c);
    public native String intern();
    public native boolean isBlank();
    public native boolean isEmpty();
    public static native String join(CharSequence a, CharSequence... b);
    public native int lastIndexOf(String a);
    public native int lastIndexOf(String a, int b);
    public native int lastIndexOf(int a);
    public native int lastIndexOf(int a, int b);
    public int length() {
        return length;
    }
    public native boolean regionMatches(boolean a, int b, String c, int d, int e);
    public native boolean regionMatches(int a, String b, int c, int d);
    public native String repeat(int a);
    public native String replace(CharSequence a, CharSequence b);
    public native String replace(char a, char b);
    public native String[] split(String a);
    public native String[] split(String a, int b);
    public native boolean startsWith(String a);
    public native boolean startsWith(String a, int b);
    public native String strip();
    public native String stripLeading();
    public native String stripTrailing();
    public native CharSequence subSequence(int a, int b);
    public native String substring(int a);
    public native String substring(int a, int b);
    public native char[] toCharArray();
    public native String toLowerCase();
    public String toString() {
        return this;
    }
    public native String toUpperCase();
    public native String trim();
    public static native String valueOf(Object a);
    public static native String valueOf(boolean a);
    public static native String valueOf(char a);
    public static native String valueOf(char[] a);
    public static native String valueOf(char[] a, int b, int c);
    public static native String valueOf(double a);
    public static native String valueOf(float a);
    public static native String valueOf(int a);
    public static native String valueOf(long a);
}
