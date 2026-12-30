package java.nio.charset;

public abstract class Charset implements Comparable<Charset> {
    private final String name;

    Charset(String name) {
        this.name = name;
    }
    abstract int kind();

    public final String name() {
        return name;
    }
    public String displayName() {
        return name;
    }
    public static Charset defaultCharset() {
        return StandardCharsets.UTF_8;
    }
    public static Charset forName(String charsetName) {
        if (charsetName == null) throw new IllegalArgumentException("Null charset name");
        if (!legal(charsetName)) throw new IllegalCharsetNameException(charsetName);
        Charset c = find(charsetName.toLowerCase());
        if (c == null) throw new UnsupportedCharsetException(charsetName);
        return c;
    }
    private static boolean legal(String s) {
        int n = s.length();
        if (n == 0) return false;
        for (int i = 0; i < n; i++) {
            char c = s.charAt(i);
            boolean first = i == 0;
            if (c >= 'A' && c <= 'Z' || c >= 'a' && c <= 'z' || c >= '0' && c <= '9') continue;
            if (first || c != '-' && c != '+' && c != '.' && c != ':' && c != '_') return false;
        }
        return true;
    }
    private static boolean in(String n, String... names) {
        for (int i = 0; i < names.length; i++) if (n.equals(names[i])) return true;
        return false;
    }
    private static Charset find(String n) {
        if (in(n, "us-ascii", "ascii", "iso-ir-6", "cp367", "ansi_x3.4-1986", "us", "646", "iso646-us", "iso_646.irv:1991", "csascii", "ibm367", "ascii7", "ansi_x3.4-1968", "iso_646.irv:1983"))
            return StandardCharsets.US_ASCII;
        if (in(n, "iso-8859-1", "csisolatin1", "ibm819", "latin1", "iso8859-1", "iso-ir-100", "iso_8859-1:1987", "iso8859_1", "819", "l1", "iso_8859-1", "8859_1", "ibm-819", "cp819", "iso_8859_1"))
            return StandardCharsets.ISO_8859_1;
        if (in(n, "utf-8", "unicode-1-1-utf-8", "utf8"))
            return StandardCharsets.UTF_8;
        if (in(n, "utf-16", "unicodebig", "utf16", "utf_16", "unicode"))
            return StandardCharsets.UTF_16;
        if (in(n, "utf-16be", "utf_16be", "unicodebigunmarked", "x-utf-16be", "iso-10646-ucs-2"))
            return StandardCharsets.UTF_16BE;
        if (in(n, "utf-16le", "utf_16le", "x-utf-16le", "unicodelittleunmarked"))
            return StandardCharsets.UTF_16LE;
        return null;
    }
    public final int compareTo(Charset that) {
        return name.compareToIgnoreCase(that.name);
    }
    public final int hashCode() {
        return name.hashCode();
    }
    public final boolean equals(Object o) {
        return o == this || o instanceof Charset && name.equals(((Charset) o).name);
    }
    public final String toString() {
        return name;
    }

    static class Named extends Charset {
        private final int kind;
        Named(int kind, String name) {
            super(name);
            this.kind = kind;
        }
        int kind() {
            return kind;
        }
    }
    public native String displayName(java.util.Locale locale);
    public static native Charset forName(String name, Charset fallback);
}
