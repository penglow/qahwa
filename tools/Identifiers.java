import java.io.*;
import java.nio.file.*;

/**
 * Asks the JDK which characters from 128 on can be in a name. The answer is a list of runs. For each run there is the
 * number 5 * length + kind, in groups of seven bits, low ones first, with the high bit set in all bytes but the last.
 * The kinds: 0 = not in a name, 1 = in a name but not its first character, 2 = also the first, 3 = a digit,
 * 4 = left out of the name.
 */
class Identifiers {
    static int kind(int c) {
        // The compiler of the JDK leaves out only characters of one unit.
        return Character.getType(c) == Character.DECIMAL_DIGIT_NUMBER ? 3
            : Character.isJavaIdentifierStart(c) ? 2
            : Character.isIdentifierIgnorable(c) && c < 0x10000 ? 4
            : Character.isJavaIdentifierPart(c) ? 1 : 0;
    }

    public static void main(String[] args) throws IOException {
        var out = new ByteArrayOutputStream();
        for (int c = 128, start = c; start < 0x110000; start = c) {
            while (c < 0x110000 && kind(c) == kind(start)) c++;
            int v = 5 * (c - start) + kind(start);
            for (; v > 127; v >>= 7) out.write(v & 127 | 128);
            out.write(v);
        }
        Files.write(Path.of(args[0]), out.toByteArray());
    }
}
