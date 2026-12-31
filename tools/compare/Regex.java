import java.util.*;
import java.util.regex.*;

/**
 * Random patterns from a grammar covering java.util.regex syntax, flags, Unicode properties,
 * escapes, backreferences, lookarounds, atomic groups, replacements, splits, regions, bounds,
 * and damaged patterns. Arguments: optional count (default 200000).
 * tools/compare/run changes SEED.
 */
class Regex {
    static final long SEED = 1;
    static final int DEFAULT_COUNT = 200000;
    static long state;

    static int random(int n) {
        state = state * 6364136223846793005L + 1442695040888963407L;
        return (int) ((state >>> 33) % n);
    }

    static final String[] ABC = {
        "a", "b", "c", "A", "B", "1", "0", " ", "\t", ",", "\n", "\r", "\r\n",
        "\u00e9", "e\u0301", "\u03b1", "\u0628", "\u4e2d", "\ud83d\ude00", "\u0007", "\u001b", "\u0001", "_"
    };

    static final String[] PROPS = {
        "Lower", "Upper", "ASCII", "Alpha", "Digit", "Alnum", "Punct", "Graph", "Print", "Blank", "Cntrl", "XDigit", "Space",
        "javaLowerCase", "javaUpperCase", "javaDigit", "javaLetter", "javaWhitespace", "javaAlphabetic", "javaMirrored",
        "L", "Lu", "Ll", "Nd", "M", "P", "S", "Z", "C",
        "IsAlphabetic", "IsDigit", "IsAssigned", "IsEmoji", "IsWhite_Space",
        "IsLatin", "IsGreek", "IsArabic", "IsHan", "sc=Latin", "script=Greek",
        "InBasicLatin", "InGreek", "InLatin-1Supplement", "blk=Basic_Latin", "gc=Nd"
    };

    static final int[] FLAGS = {
        0,
        Pattern.CASE_INSENSITIVE,
        Pattern.MULTILINE,
        Pattern.DOTALL,
        Pattern.UNIX_LINES,
        Pattern.UNICODE_CASE,
        Pattern.UNICODE_CHARACTER_CLASS,
        Pattern.COMMENTS,
        Pattern.LITERAL,
        Pattern.CANON_EQ,
        Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE,
        Pattern.MULTILINE | Pattern.DOTALL | Pattern.UNIX_LINES,
        Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CHARACTER_CLASS,
        Pattern.COMMENTS | Pattern.MULTILINE
    };

    static final String[] REPLS = {
        "X", "$0", "<$0>", "\\$", "\\\\", "$1", "${n}", "$9", "${nope}", "$", "\\", "${}", "${1a}", "$x", "$01"
    };

    static String text(int n) {
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < n; i++) b.append(ABC[random(ABC.length)]);
        return b.toString();
    }

    static String litChar() {
        switch (random(10)) {
            case 0: return "a";
            case 1: return "b";
            case 2: return "c";
            case 3: return "A";
            case 4: return "1";
            case 5: return ",";
            case 6: return "\u00e9";
            case 7: return "\\u0061";
            case 8: return "\\x62";
            default: return "\\x{61}";
        }
    }

    static String atom(int depth, int[] groups, boolean[] hasName) {
        int maxKind = depth >= 1 ? 22 : 34;
        switch (random(maxKind)) {
            case 0: return "a";
            case 1: return "b";
            case 2: return ".";
            case 3: return "\\d";
            case 4: return "\\D";
            case 5: return "\\w";
            case 6: return "\\W";
            case 7: return "\\s";
            case 8: return "\\S";
            case 9: return "\\h";
            case 10: return "\\v";
            case 11: return "\\R";
            case 12: return "[abc]";
            case 13: return "[a-c]";
            case 14: return "[^a]";
            case 15: return "[[a-c]&&[^b]]";
            case 16: return (random(2) == 0 ? "\\p{" : "\\P{") + PROPS[random(PROPS.length)] + "}";
            case 17: return "\\t";
            case 18: return "\\a";
            case 19: return "\\e";
            case 20: return "\\cA";
            case 21: return "\\0141";
            case 22: return "\\Qab\\E";
            case 23: return "\\X";
            case 24: return "\\b{g}";
            case 25: {
                int g = ++groups[0];
                String inner = seq(depth + 1, groups, hasName);
                return "(" + inner + ")";
            }
            case 26: return "(?:" + seq(depth + 1, groups, hasName) + ")";
            case 27: return "(?>" + seq(depth + 1, groups, hasName) + ")";
            case 28: {
                if (!hasName[0]) {
                    hasName[0] = true;
                    groups[0]++;
                    return "(?<n>" + seq(depth + 1, groups, hasName) + ")";
                }
                return "\\k<n>";
            }
            case 29: return "(?=" + litChar() + ")";
            case 30: return "(?!" + litChar() + ")";
            case 31: return "(?<=" + litChar() + ")";
            case 32: return "(?<!" + litChar() + ")";
            case 33:
                if (groups[0] > 0 && random(2) == 0) return "\\1";
                return "(?i:" + litChar() + ")";
            default: return litChar();
        }
    }

    static String quant(String a, int depth) {
        // Avoid nested unbounded quantifiers to prevent exponential backtracking in both JDK and Qahwa.
        if (depth > 0 || a.startsWith("(") || a.startsWith("\\Q") || a.startsWith("\\b")) {
            switch (random(5)) {
                case 0: return a + "?";
                case 1: return a + "{1,2}";
                default: return a;
            }
        }
        switch (random(14)) {
            case 0: return a + "*";
            case 1: return a + "+";
            case 2: return a + "?";
            case 3: return a + "*?";
            case 4: return a + "+?";
            case 5: return a + "??";
            case 6: return a + "*+";
            case 7: return a + "++";
            case 8: return a + "?+";
            case 9: return a + "{0,2}";
            case 10: return a + "{1,2}?";
            case 11: return a + "{2}";
            case 12: return a + "{1,}";
            default: return a;
        }
    }

    static String seq(int depth, int[] groups, boolean[] hasName) {
        int n = 1 + random(depth > 0 ? 2 : 3);
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < n; i++) {
            String a = atom(depth, groups, hasName);
            b.append(quant(a, depth));
        }
        return b.toString();
    }

    static String pattern(int flags) {
        int[] groups = new int[1];
        boolean[] hasName = new boolean[1];
        StringBuilder b = new StringBuilder();
        if ((flags & Pattern.LITERAL) != 0) return text(random(4));
        if (random(8) == 0) {
            String[] pfx = { "^", "\\A", "\\b", "\\B", "\\G", "(?i)", "(?m)", "(?s)", "(?d)", "(?u)", "(?U)", "(?-i)" };
            b.append(pfx[random(pfx.length)]);
        }
        b.append(seq(0, groups, hasName));
        if (random(4) == 0) b.append("|").append(seq(0, groups, hasName));
        if (random(8) == 0) {
            String[] sfx = { "$", "\\z", "\\Z", "\\b", "\\B" };
            b.append(sfx[random(sfx.length)]);
        }
        if ((flags & Pattern.COMMENTS) != 0 && random(2) == 0) b.append(" # comment\n a");
        return b.toString();
    }

    static final String[] BAD = {
        "(", ")", "*", "+", "?", "\\", "[", "[z-a]", "a{2,1}", "a{1,", "a{1,a}", "a**",
        "\\0", "\\09", "\\c", "\\x{}", "\\x{110000}", "\\u12", "\\q",
        "(?<1a>x)", "(?<>x)", "(?<a_b>x)", "(?<n>a)(?<n>b)", "\\k<nope>",
        "\\p{}", "\\p", "\\p{NoSuchProp}", "(?<=\\w\\w+?)b", "(?q)a", "\\Q\\E*"
    };

    static String damage(String p) {
        if (random(2) == 0) return BAD[random(BAD.length)];
        if (p.length() == 0) return "(";
        int k = random(6);
        if (k == 0) return p + "(";
        if (k == 1) return p + ")";
        if (k == 2) return "*" + p;
        if (k == 3) return p + "\\";
        if (k == 4) return p + "[";
        return p.substring(0, random(p.length()));
    }

    static String esc(String s) {
        return s.replace("\\", "\\\\").replace("\n", "\\n").replace("\r", "\\r").replace("\0", "\\0");
    }

    static long hash = 17;
    static void add(String s) {
        int n = s.length();
        hash = hash * 31 + n;
        for (int i = 0; i < n; i++) hash = hash * 65599 + s.charAt(i);
    }

    static String runOne(String p, int flags, String t, int mode) {
        StringBuilder out = new StringBuilder();
        try {
            Pattern pat = Pattern.compile(p, flags);
            Matcher m = pat.matcher(t);
            if (mode == 0) {
                int n = 0;
                while (m.find() && n < 6) {
                    out.append('[').append(m.start()).append(',').append(m.end());
                    for (int g = 1; g <= m.groupCount(); g++) out.append(',').append(m.start(g)).append(':').append(m.end(g));
                    out.append(']');
                    n++;
                }
                out.append(" h=").append(m.hitEnd()).append(" r=").append(m.requireEnd());
            } else if (mode == 1) {
                out.append("m=").append(m.matches()).append(" h=").append(m.hitEnd()).append(" r=").append(m.requireEnd());
                m.reset(t);
                out.append(" l=").append(m.lookingAt()).append(" h=").append(m.hitEnd()).append(" r=").append(m.requireEnd());
            } else if (mode == 2) {
                int lim = random(5) - 1;
                out.append(Arrays.toString(pat.split(t, lim))).append('|').append(Arrays.toString(pat.splitWithDelimiters(t, lim)));
            } else if (mode == 3) {
                String r = REPLS[random(REPLS.length)];
                out.append(m.replaceAll(r));
            } else {
                int a = t.length() == 0 ? 0 : random(t.length());
                int b = t.length() == 0 ? 0 : a + random(t.length() - a + 1);
                m.region(a, b);
                m.useTransparentBounds(random(2) == 0);
                m.useAnchoringBounds(random(2) == 0);
                out.append(m.find()).append(' ').append(m.hitEnd()).append(' ').append(m.requireEnd()).append(' ').append(m.toString());
            }
        } catch (PatternSyntaxException e) {
            out.append("PSE ").append(e.getDescription()).append(" @").append(e.getIndex()).append(" | ").append(esc(e.getMessage()));
        } catch (Throwable e) {
            out.append(e.getClass().getSimpleName()).append(':').append(String.valueOf(e.getMessage()));
        }
        return out.toString();
    }

    public static void main(String[] args) {
        int count = args.length > 0 ? Integer.parseInt(args[0]) : DEFAULT_COUNT;
        boolean verbose = args.length > 1 && args[1].equals("-v");
        state = SEED * 0x9E3779B97F4A7C15L;
        for (int i = 0; i < count; i++) {
            int flags = random(3) == 0 ? FLAGS[random(FLAGS.length)] : 0;
            String p = i % 7 == 0 ? damage(pattern(flags)) : pattern(flags);
            String t = text(random(7));
            int mode = i % 5;
            String r = runOne(p, flags, t, mode);
            if (verbose) {
                System.out.println(i + " f=" + flags + " m=" + mode + " p=" + esc(p) + " t=" + esc(t) + " => " + esc(r));
            } else {
                add(r);
                if ((i + 1) % 10000 == 0 || i + 1 == count) {
                    System.out.println((i + 1) + " " + hash);
                }
            }
        }
    }
}
