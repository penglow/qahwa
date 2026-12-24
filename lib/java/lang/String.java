package java.lang;

public final class String implements CharSequence {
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
    public native boolean equals(Object a);
    public native boolean equalsIgnoreCase(String a);
    public native void getChars(int a, int b, char[] c, int d);
    public native int hashCode();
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
    public native int length();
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
    public native String toString();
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
