package java.io;

public class PrintStream {
    public native PrintStream(String a, String b) { }
    public native PrintStream(String a) { }
    public native PrintStream append(CharSequence a);
    public native PrintStream append(CharSequence a, int b, int c);
    public native PrintStream append(char a);
    public native boolean checkError();
    public native void close();
    public native void flush();
    public native PrintStream format(String a, Object... b);
    public native void print(Object a);
    public native void print(String a);
    public native void print(boolean a);
    public native void print(char a);
    public native void print(char[] a);
    public native void print(double a);
    public native void print(float a);
    public native void print(int a);
    public native void print(long a);
    public native PrintStream printf(String a, Object... b);
    public native void println();
    public native void println(Object a);
    public native void println(String a);
    public native void println(boolean a);
    public native void println(char a);
    public native void println(char[] a);
    public native void println(double a);
    public native void println(float a);
    public native void println(int a);
    public native void println(long a);
    public native void write(byte[] a);
    public native void write(byte[] a, int b, int c);
    public native void write(int a);
}
