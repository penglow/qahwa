package java.nio.charset;

public final class StandardCharsets {
    private StandardCharsets() { }
    public static final Charset US_ASCII = new Charset.Named(0, "US-ASCII");
    public static final Charset ISO_8859_1 = new Charset.Named(1, "ISO-8859-1");
    public static final Charset UTF_8 = new Charset.Named(2, "UTF-8");
    public static final Charset UTF_16 = new Charset.Named(3, "UTF-16");
    public static final Charset UTF_16BE = new Charset.Named(4, "UTF-16BE");
    public static final Charset UTF_16LE = new Charset.Named(5, "UTF-16LE");
}
