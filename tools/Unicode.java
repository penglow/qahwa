import java.nio.file.*;
import java.util.*;

/**
 * Asks the JDK about every character and writes the answers as short texts of printable characters.
 * A number below 60 is one character; a larger one is 60 + the rest of it modulo 30, then the remaining part.
 */
public class Unicode {
    static final int END = 0x110000;

    static StringBuilder out;

    static void put(int v) {
        for (; v >= 60; v = (v - 60) / 30) digit(60 + (v - 60) % 30);
        digit(v);
    }

    static void digit(int v) {
        int c = 35 + v;
        out.append((char) (c >= '\\' ? c + 1 : c));
    }

    static int zigzag(int v) {
        return v < 0 ? -2 * v - 1 : 2 * v;
    }

    /** Runs of 0 = neither, 1 = letter, 2 = alphabetic but no letter: the length * 2, plus 1 if the next kind is the higher of the other two. */
    static void letters() {
        int kind = 0, start = 0;
        for (int c = 0; c <= END; c++) {
            int k = c == END ? 0 : Character.isLetter(c) ? 1 : Character.isAlphabetic(c) ? 2 : 0;
            if (Character.isLetter(c) && !Character.isAlphabetic(c)) throw new AssertionError("a letter that is not alphabetic");
            if (k == kind && c < END) continue;
            if (c < END) put((c - start) * 2 + (k == (kind == 2 ? 1 : 2) ? 1 : 0));
            kind = k;
            start = c;
        }
    }

    /** Where the runs of the digits 0 to 9 start, each counted from the end of the one before. */
    static void digits() {
        int end = 0;
        for (int c = 0; c < END; c++) {
            if (!Character.isDigit(c)) continue;
            for (int i = 0; i < 10; i++) if (!Character.isDigit(c + i) || Character.digit(c + i, 10) != i) throw new AssertionError("digits at " + c);
            put(c - end);
            end = c + 10;
            c += 9;
        }
    }

    /** 1 = upper case, 2 = lower case; the way to the lower and to the upper case. */
    static List<Integer> cased(int c) {
        return List.of(Character.isUpperCase(c) ? 1 : 0, Character.isLowerCase(c) ? 1 : 0, Character.toLowerCase(c) - c, Character.toUpperCase(c) - c);
    }

    /**
     * Runs with the same answers: the gap before, the length, the kind. Kind 0 is pairs of an upper case letter
     * and its lower case letter. A kind that is one above the last known is new, and its answers follow.
     */
    static void cases() {
        var none = List.of(0, 0, 0, 0);
        var upper = List.of(1, 0, 1, 0);
        var lower = List.of(0, 1, 0, -1);
        var kinds = new ArrayList<List<Integer>>();
        kinds.add(none);
        int end = 0;
        for (int c = 0; c < END;) {
            var k = cased(c);
            if (k.equals(none)) {
                c++;
                continue;
            }
            int start = c, kind = 0;
            while (cased(c).equals(upper) && cased(c + 1).equals(lower)) c += 2;
            boolean fresh = false;
            if (c == start) {
                while (cased(c).equals(k)) c++;
                kind = kinds.indexOf(k);
                fresh = kind < 0;
                if (fresh) {
                    kind = kinds.size();
                    kinds.add(k);
                }
            }
            put(start - end);
            put(c - start);
            put(kind);
            if (fresh) {
                put(k.get(0) + 2 * k.get(1));
                put(zigzag(k.get(2)));
                put(zigzag(k.get(3)));
            }
            end = c;
        }
    }

    /** Characters whose upper case is more than one character: the gap before, how many, and those. */
    static void longer() {
        int last = 0;
        for (int c = 0; c < END; c++) {
            if (c >= 0xD800 && c < 0xE000) continue;
            String s = Character.toString(c);
            String u = s.toUpperCase(Locale.ROOT), l = s.toLowerCase(Locale.ROOT);
            if (!l.equals(Character.toString(Character.toLowerCase(c))) && c != 0x130) throw new AssertionError("lower case of " + c);
            if (u.equals(Character.toString(Character.toUpperCase(c)))) continue;
            put(c - last);
            put(u.length());
            for (char x : u.toCharArray()) put(x);
            last = c;
        }
    }

    /** Letters with case after which a sigma does not get its form for the end of a word: the gap before, and the length. */
    static void small() {
        int end = 0;
        for (int c = 0; c < END; c++) {
            int start = c;
            while (Character.isLetter(c) && c != 0x130 && !cased(c).equals(List.of(0, 0, 0, 0)) && !(Character.toString(c) + "\u03a3").toLowerCase(Locale.ROOT).endsWith("\u03c2")) c++;
            if (c == start) continue;
            put(start - end);
            put(c - start);
            end = c;
        }
    }

    static int numeric(int c) {
        return Character.isDigit(c) ? -1 : Character.getNumericValue(c);
    }

    /** The number after `v`: 1 more, or, by the other rule, as in 8, 9, 10, 20, 30. Those below 0 stay. */
    static int next(int v, boolean round) {
        if (v < 0 || !round) return v < 0 ? v : v + 1;
        int unit = 1;
        while (v / unit >= 10) unit *= 10;
        return v + unit;
    }

    static int run(int c, boolean round) {
        int n = 0;
        for (int v = numeric(c); c < END && numeric(c) == v; c++, n++) v = next(v, round);
        return n;
    }

    /** Numbers that are not digits: the gap before, the length, and (the value of the first + 2) * 2, plus 1 for the second rule. */
    static void numbers() {
        int end = 0;
        for (int c = 128; c < END;) {
            if (numeric(c) == -1) {
                c++;
                continue;
            }
            int a = run(c, false), b = run(c, true);
            put(c - end);
            put(Math.max(a, b));
            put((numeric(c) + 2) * 2 + (b > a ? 1 : 0));
            end = c += Math.max(a, b);
        }
    }

    static String table(String name, Runnable write) {
        out = new StringBuilder();
        write.run();
        String s = out.toString().replace("\"", "\\\"");
        System.out.println(name + ": " + out.length() + " bytes");
        return "    static final String " + name + " = \"" + s + "\";\n";
    }

    public static void main(String[] args) throws Exception {
        Files.writeString(Path.of(args[0]), "package qahwa;\n\n// Written by tools/unicode from the answers of JDK " + Runtime.version().feature()
            + "; tools/Unicode.java explains the format.\nclass Tables {\n" + table("LETTERS", Unicode::letters) + table("DIGITS", Unicode::digits)
            + table("CASES", Unicode::cases) + table("LONGER", Unicode::longer) + table("SMALL", Unicode::small) + table("NUMBERS", Unicode::numbers) + "}\n");
    }
}
