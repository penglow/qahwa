package java.io;

public class PrintStream {
    // 1 or 2
    final int stream;

    PrintStream(int stream) {
        this.stream = stream;
    }

    public native PrintStream(String a, String b) { }
    public native PrintStream(String a) { }
    public native PrintStream append(CharSequence a);
    public native PrintStream append(CharSequence a, int b, int c);
    public native PrintStream append(char a);
    public native boolean checkError();
    public native void close();
    public void flush() {
        Out.on(stream);
        Out.flush();
    }
    public PrintStream format(String format, Object... args) {
        return format((Locale) null, format, args);
    }
    public PrintStream format(Locale l, String format, Object... args) {
        StringBuilder b = new StringBuilder();
        try {
            Format.format(b, format, args);
        } finally {
            print(b.toString());
        }
        return this;
    }
    public void print(Object a) {
        String s = Text.of(a); //@853
        Out.on(stream);
        Out.print(s);
        if (stream == 2) Out.flush();
    }
    public void print(String a) {
        Out.on(stream);
        Out.print(a);
        if (stream == 2) Out.flush();
    }
    public void print(boolean a) {
        Out.on(stream);
        Out.print(Text.of(a));
        if (stream == 2) Out.flush();
    }
    public void print(char a) {
        Out.on(stream);
        Out.print(a);
        if (stream == 2) Out.flush();
    }
    public void print(char[] cbuf) {
        print(new String(cbuf, 0, cbuf.length));
    }
    public void print(double a) {
        Out.on(stream);
        Out.print(a);
        if (stream == 2) Out.flush();
    }
    public void print(float a) {
        Out.on(stream);
        Out.print(a);
        if (stream == 2) Out.flush();
    }
    public void print(int a) {
        Out.on(stream);
        Out.print(a);
        if (stream == 2) Out.flush();
    }
    public void print(long a) {
        Out.on(stream);
        Out.print(a);
        if (stream == 2) Out.flush();
    }
    public PrintStream printf(String format, Object... args) {
        return format(format, args);
    }
    public PrintStream printf(Locale l, String format, Object... args) {
        return format(l, format, args);
    }
    public void println() {
        Out.on(stream);
        Out.line();
        if (stream == 2) Out.flush();
    }
    public void println(Object a) {
        String s = Text.of(a); //@1023
        Out.on(stream);
        Out.print(s);
        Out.line();
        if (stream == 2) Out.flush();
    }
    public void println(String a) {
        Out.on(stream);
        Out.print(a);
        Out.line();
        if (stream == 2) Out.flush();
    }
    public void println(boolean a) {
        Out.on(stream);
        Out.print(Text.of(a));
        Out.line();
        if (stream == 2) Out.flush();
    }
    public void println(char a) {
        Out.on(stream);
        Out.print(a);
        Out.line();
        if (stream == 2) Out.flush();
    }
    public void println(char[] cbuf) {
        println(new String(cbuf, 0, cbuf.length));
    }
    public void println(double a) {
        Out.on(stream);
        Out.print(a);
        Out.line();
        if (stream == 2) Out.flush();
    }
    public void println(float a) {
        Out.on(stream);
        Out.print(a);
        Out.line();
        if (stream == 2) Out.flush();
    }
    public void println(int a) {
        Out.on(stream);
        Out.print(a);
        Out.line();
        if (stream == 2) Out.flush();
    }
    public void println(long a) {
        Out.on(stream);
        Out.print(a);
        Out.line();
        if (stream == 2) Out.flush();
    }
    public native void write(byte[] a);
    public native void write(byte[] a, int b, int c);
    public native void write(int a);
    public native PrintStream(String a, java.nio.charset.Charset b) { }
}
