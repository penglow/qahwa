package java.lang;

public final class StringBuilder implements CharSequence {
    public native StringBuilder(CharSequence a) { }
    public native StringBuilder(String a) { }
    public native StringBuilder(int a) { }
    public native StringBuilder() { }
    public native StringBuilder append(CharSequence a);
    public native StringBuilder append(CharSequence a, int b, int c);
    public native StringBuilder append(Object a);
    public native StringBuilder append(String a);
    public native StringBuilder append(boolean a);
    public native StringBuilder append(char a);
    public native StringBuilder append(char[] a);
    public native StringBuilder append(char[] a, int b, int c);
    public native StringBuilder append(double a);
    public native StringBuilder append(float a);
    public native StringBuilder append(int a);
    public native StringBuilder append(long a);
    public native StringBuilder appendCodePoint(int a);
    public native int capacity();
    public native char charAt(int a);
    public native int codePointAt(int a);
    public native int compareTo(StringBuilder a);
    public native StringBuilder delete(int a, int b);
    public native StringBuilder deleteCharAt(int a);
    public native void ensureCapacity(int a);
    public native void getChars(int a, int b, char[] c, int d);
    public native int indexOf(String a);
    public native int indexOf(String a, int b);
    public native StringBuilder insert(int a, CharSequence b);
    public native StringBuilder insert(int a, CharSequence b, int c, int d);
    public native StringBuilder insert(int a, Object b);
    public native StringBuilder insert(int a, String b);
    public native StringBuilder insert(int a, boolean b);
    public native StringBuilder insert(int a, char b);
    public native StringBuilder insert(int a, char[] b);
    public native StringBuilder insert(int a, char[] b, int c, int d);
    public native StringBuilder insert(int a, double b);
    public native StringBuilder insert(int a, float b);
    public native StringBuilder insert(int a, int b);
    public native StringBuilder insert(int a, long b);
    public native int lastIndexOf(String a);
    public native int lastIndexOf(String a, int b);
    public native int length();
    public native StringBuilder repeat(CharSequence a, int b);
    public native StringBuilder repeat(int a, int b);
    public native StringBuilder replace(int a, int b, String c);
    public native StringBuilder reverse();
    public native void setCharAt(int a, char b);
    public native void setLength(int a);
    public native CharSequence subSequence(int a, int b);
    public native String substring(int a);
    public native String substring(int a, int b);
    public native String toString();
}
