package java.lang;

public final class Character implements java.io.Serializable, Comparable<Character>, java.lang.constant.Constable { //@184
    public static final int MIN_RADIX = 2;
    public static final int MAX_RADIX = 36;
    public static final char MIN_VALUE = '\u0000';
    public static final char MAX_VALUE = '\uffff';
    public static final int MIN_CODE_POINT = 0;
    public static final int MAX_CODE_POINT = 1114111;
    public static final int SIZE = 16;
    public static final int BYTES = 2;
    public static int charCount(int a) {
        return a >= 0x10000 ? 2 : 1;
    }
    public static int compare(char a, char b) {
        return a - b;
    }
    public static int digit(char a, int b) {
        return digit((int) a, b);
    }
    public static int digit(int a, int b) {
        int d = a < 128 ? -1 : Unicode.digit(a);
        if (a >= '0' && a <= '9') d = a - '0';
        // Letters, also the wide ones of East Asia.
        int c = a >= 0xFF21 && a <= 0xFF5A ? a - 0xFEE0 : a;
        if (c >= 'A' && c <= 'Z') d = c - 'A' + 10;
        if (c >= 'a' && c <= 'z') d = c - 'a' + 10;
        return d < b && b >= MIN_RADIX && b <= MAX_RADIX ? d : -1;
    }
    public static char forDigit(int a, int b) {
        return a < 0 || a >= b || b < MIN_RADIX || b > MAX_RADIX ? '\0' : (char) (a < 10 ? '0' + a : 'a' + a - 10);
    }
    public static int getNumericValue(char a) {
        return getNumericValue((int) a);
    }
    public static int getNumericValue(int a) {
        int d = digit(a, 36);
        return d >= 0 || a < 128 ? d : Unicode.number(a);
    }
    public static int hashCode(char a) {
        return a;
    }
    public static char highSurrogate(int a) {
        return (char) ((a >>> 10) + 0xD7C0);
    }
    public static boolean isAlphabetic(int a) {
        return Unicode.letter(a) > 0;
    }
    public static boolean isDigit(char a) {
        return isDigit((int) a);
    }
    public static boolean isDigit(int a) {
        return a < 128 ? a >= '0' && a <= '9' : Unicode.digit(a) >= 0;
    }
    public static boolean isHighSurrogate(char a) {
        return a >>> 10 == 54;
    }
    public static boolean isLetter(char a) {
        return isLetter((int) a);
    }
    public static boolean isLetter(int a) {
        return a < 128 ? (a | 32) >= 'a' && (a | 32) <= 'z' : Unicode.letter(a) == 1;
    }
    public static boolean isLetterOrDigit(char a) {
        return isLetterOrDigit((int) a);
    }
    public static boolean isLetterOrDigit(int a) {
        return isLetter(a) || isDigit(a);
    }
    public static boolean isLowSurrogate(char a) {
        return a >>> 10 == 55;
    }
    public static boolean isLowerCase(char a) {
        return isLowerCase((int) a);
    }
    public static boolean isLowerCase(int a) {
        return a < 128 ? a >= 'a' && a <= 'z' : (Unicode.cased(a, 0) & 2) != 0;
    }
    public static boolean isSpaceChar(char a) {
        return isSpaceChar((int) a);
    }
    public static boolean isSpaceChar(int a) {
        return a == ' ' || a == 0xA0 || a == 0x1680 || a >= 0x2000 && a <= 0x200A || a == 0x2028 || a == 0x2029 || a == 0x202F || a == 0x205F || a == 0x3000;
    }
    public static boolean isSurrogate(char a) {
        return a >>> 11 == 27;
    }
    public static boolean isUpperCase(char a) {
        return isUpperCase((int) a);
    }
    public static boolean isUpperCase(int a) {
        return a < 128 ? a >= 'A' && a <= 'Z' : (Unicode.cased(a, 0) & 1) != 0;
    }
    public static boolean isWhitespace(char a) {
        return isWhitespace((int) a);
    }
    public static boolean isWhitespace(int a) {
        return a >= 9 && a <= 13 || a >= 28 && a <= 31 || isSpaceChar(a) && a != 0xA0 && a != 0x2007 && a != 0x202F;
    }
    public static char lowSurrogate(int a) {
        return (char) ((a & 0x3FF) + 0xDC00);
    }
    public static char reverseBytes(char a) {
        return (char) (a << 8 | a >> 8);
    }
    public static int toCodePoint(char a, char b) {
        return (a << 10) + b - 0x35FDC00;
    }
    public static char toLowerCase(char a) {
        return (char) toLowerCase((int) a);
    }
    public static int toLowerCase(int a) {
        return a < 128 ? a >= 'A' && a <= 'Z' ? a + 32 : a : a + Unicode.cased(a, 1);
    }
    public static String toString(char a) {
        return Text.of(a);
    }
    public static String toString(int a) {
        if (!isValidCodePoint(a)) Fail.codePoint(a);
        if (a < 0x10000) return Text.of((char) a);
        return Text.join(Text.of(highSurrogate(a)), Text.of(lowSurrogate(a)));
    }
    public static char toUpperCase(char a) {
        return (char) toUpperCase((int) a);
    }
    public static int toUpperCase(int a) {
        return a < 128 ? a >= 'a' && a <= 'z' ? a - 32 : a : a + Unicode.cased(a, 2);
    }

    static boolean isValidCodePoint(int a) {
        return a >>> 16 < 17;
    }
    private final char value;
    public Character(char a) {
        value = a;
    }
    // The shared ones, made when they are asked for.
    static Character[] small;
    public static Character valueOf(char a) {
        if (a >= 128) return new Character(a);
        if (small == null) small = new Character[128];
        Character x = small[a];
        if (x == null) {
            x = new Character(a);
            small[a] = x;
        }
        return x;
    }
    public char charValue() {
        return value;
    }
    public int compareTo(Character anotherCharacter) {
        return compare(value, anotherCharacter.value); //@12029
    }
    public boolean equals(Object a) {
        return a instanceof Character && value == ((Character) a).value;
    }
    public int hashCode() {
        return hashCode(value);
    }
    public String toString() {
        return Text.of(value);
    }
}
