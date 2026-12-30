/**
 * Random strings through every method of String and StringBuilder that does not fail for them. Prints a sum for each
 * method after every block, so that the output of two Javas can be compared. Arguments: the seed and the number of strings;
 * with the number of a method as the third, everything that it got and gave.
 */
class Strings {
    static long state;
    static long[] sums = new long[128];

    static int random(int n) {
        state = state * 6364136223846793005L + 1442695040888963407L;
        return (int) ((state >>> 33) % n);
    }

    static final String[] ODD = {
        "\u00df", "\u0130", "\u0131", "\u03a3", "\u03c3", "\u03c2", "\u0149", "\ufb03", "\u1f80", "\u1fb7", "\u01c5", "\u0345", "\u00b5", "\u00ff",
        "\ud83d\ude00", "\ud801\udc00", "\ud801\udc28", "\ud800", "\udc00", "\u0000", "\u2028", "\u00a0", "\u2003", "\u0301", "\u212a", "\u0660", "'", "-", "\u1e9e"
    };

    static char unit(int kind) {
        return switch (kind) {
            case 0 -> (char) ('a' + random(2));
            case 1 -> (char) (32 + random(95));
            case 2 -> (char) random(256);
            case 3 -> (char) random(65536);
            case 4 -> (char) (0x370 + random(0x200));
            case 5 -> (char) ('0' + random(10));
            case 6 -> " \t\n,;.x\r".charAt(random(8));
            default -> (char) ((random(2) == 0 ? 'a' : 'A') + random(26));
        };
    }

    static String string(int most) {
        int n = random(most), kind = random(8);
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < n; i++) {
            if (random(12) == 0) b.append(ODD[random(ODD.length)]); else b.append(unit(kind));
            if (random(10) == 0) kind = random(8);
        }
        return b.toString();
    }

    static int watch = -1;
    static String one = "", two = "";

    static String shown(String s) {
        StringBuilder b = new StringBuilder("\"");
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c >= 32 && c < 127) b.append(c); else b.append('{').append(Integer.toHexString(c)).append('}');
        }
        return b.append('"').toString();
    }

    static void add(int method, long x) {
        if (method == watch) System.out.println(shown(one) + " " + shown(two) + " " + x);
        sums[method] = sums[method] * 31 + x;
    }

    static void add(int method, boolean x) {
        add(method, x ? 1L : 0L);
    }

    static void add(int method, String s) {
        if (method == watch || method > 60 && watch == 60) System.out.println(method + shown(s));
        long h = s.length();
        for (int i = 0; i < s.length(); i++) h = h * 65599 + s.charAt(i);
        add(method, h);
    }

    static void add(int method, String[] a) {
        add(method, a.length);
        for (String s : a) add(method, s);
    }

    static final String[] PATTERNS = {
        ",", " ", "", "\\s+", "\\s*,\\s*", "[,;. ]", "a", "ab", "a|b", "[^a-z]+", "(ab)+", "\\.", "\\d+", "\\W", "\\w+", "a*", "b??", "(?=a)", "(?<=b)", "(?!a)",
        "\\b", "[a-cx]{2,3}", "a{2}", "^a", "b$", ".", "..", "(a|ab)(b|a)", "(a*)*b", "(?:a|b)*?a", "[\\s\\d]", "\\u0061", "\\|", "x|", "|x", "(a?b?)+", "[^\\s]", "\\B", "$",
        "(?<!a)b", "[-a]", "[a\\-z]", "a+?b*", "\\t|\\n", "(|a)*b"
    };

    static final String[] GROUPS = {
        "(a)(b)", "(a|b)+", "(a(b)?)+", "(a*)*", "(a)?b", "(a)|(b)", "(?=(a))a?", "((a)|(b))*", "(ab|a)(b?)", "(a|aa)+", "(a|aa)+?",
        "((a)*)*", "(a?)+", "(a|)*", "(a|ab)*?", "((a)(b))", "()", "(?<=(a))b", "(?!(x))a?", "([a-c])(x?)", "(\\R)", "(\\R)(\\R)",
        "(\\R|a)+", "(a)(b)?(?=(a?))", "(?i)(a)(B)", "(?i)([a-c]+)", "([^a-z]*)(.*)"
    };

    static final String[] REPLACEMENTS = {
        "$1", "$2", "<$1:$2>", "$12", "$21", "$01", "$001", "$0$0", "\\$1", "\\\\$1", "x$1y", "$1\\$2", "$3", "$9", "$", "\\", "$x",
        "$2$1", "$08", "$12$21", "a$1", "$000", "\\q$1", "$1$2$0", "$012"
    };

    static final String[] BREAKS = {
        "\\R", "\\R\\R", "\\R+", "\\R*", "\\R+?", "\\R??", "(\\R)", "\\R?\\R", "^\\R", "\\R$", "\\R|a", "(?:(\\R)|a)+", "\\Q\\R\\E", "\\R\\n", "\\r\\R",
        "\\R{2}", "\\R+\\n", "\\R*\\n", "\\R?\\n", "\\R{1,2}?\\n", "(?:a?\\R)+\\n"
    };

    static String repl(String s, String re, String by, boolean all) {
        try {
            return all ? s.replaceAll(re, by) : s.replaceFirst(re, by);
        } catch (RuntimeException e) {
            return e.getClass().getName() + ": " + e.getMessage();
        }
    }

    static void test(String s, String t) {
        one = s;
        two = t;
        int n = s.length(), m = t.length();
        int from = random(n + 1), to = from + random(n - from + 1), any = random(n + 6) - 3;
        int c = n > 0 && random(3) > 0 ? s.codePointAt(random(n)) : random(4) == 0 ? random(0x110000) : unit(random(8));
        String part = random(2) == 0 ? s.substring(from, Math.min(to, from + 3)) : t;
        for (int i = 0; i < n; i++) add(0, s.charAt(i));
        for (int i = 0; i < n; i++) add(1, s.codePointAt(i));
        add(2, s.compareTo(t));
        add(2, s.compareTo(s.substring(0, to)));
        add(3, s.compareToIgnoreCase(t));
        add(3, s.compareToIgnoreCase(s.toUpperCase()));
        add(4, s.concat(t));
        add(5, s.contains(part));
        add(6, s.contentEquals(t) | s.contentEquals(new StringBuilder(s)));
        add(7, s.endsWith(part));
        add(8, s.equals(t));
        add(8, s.equals(new String(s.toCharArray())));
        add(9, s.equalsIgnoreCase(t));
        add(9, s.equalsIgnoreCase(s.toLowerCase()));
        char[] room = new char[n + 2];
        s.getChars(from, to, room, 1);
        add(10, new String(room));
        add(11, s.hashCode());
        add(12, s.indexOf(part));
        add(13, s.indexOf(part, any));
        add(14, s.indexOf(part, from, to));
        add(15, s.indexOf(c));
        add(16, s.indexOf(c, any));
        add(17, s.indexOf(c, from, to));
        add(18, (s + "").intern() == s.intern());
        add(19, s.isBlank());
        add(20, s.isEmpty());
        add(21, String.join(t, s, part, "x", null));
        add(22, s.lastIndexOf(part));
        add(23, s.lastIndexOf(part, any));
        add(24, s.lastIndexOf(c));
        add(25, s.lastIndexOf(c, any));
        int other = random(m + 4) - 2, count = random(5) - 1;
        add(26, s.regionMatches(any, t, other, count));
        add(27, s.regionMatches(true, any, t, other, count));
        add(27, s.regionMatches(true, from, s.toUpperCase(), from, count));
        add(28, s.repeat(random(4)));
        add(29, s.replace(part, t));
        add(29, s.replace("", "-"));
        add(29, s.replace("a", part));
        add(30, s.replace((char) c, unit(1)));
        add(30, s.replace((char) c, unit(1)) == s);
        String pattern = PATTERNS[random(PATTERNS.length)];
        // Known gap: the JDK's word boundaries also know the marks that go on top of a letter.
        for (int i = 0; i < n; i++) if (s.charAt(i) >= 0x300 && pattern.equalsIgnoreCase("\\b")) pattern = "a";
        if (watch == 31 || watch == 32) System.out.println(pattern);
        add(31, s.split(pattern));
        add(31, s.replaceAll(pattern, "<$0>") + s.replaceFirst(pattern, "") + s.matches(pattern));
        add(32, s.split(pattern, random(5) - 1));
        String group = GROUPS[random(GROUPS.length)], by = REPLACEMENTS[random(REPLACEMENTS.length)];
        add(120, repl(s, group, by, true));
        add(121, repl(s, group, by, false));
        String brk = BREAKS[random(BREAKS.length)];
        add(122, repl(s, brk, "<$0>", true));
        add(123, repl(s, brk, "[$0]", false));
        add(124, s.split(brk));
        add(125, s.matches(brk) ? 1L : 0L);
        add(33, s.startsWith(part));
        add(34, s.startsWith(part, any));
        add(35, s.strip());
        add(36, s.stripLeading());
        add(37, s.stripTrailing());
        add(38, s.subSequence(from, to).toString());
        add(39, s.substring(from));
        add(40, s.substring(from, to));
        add(41, new String(s.toCharArray(), from, to - from));
        // Known gap: the end of a word next to a sigma, where the JDK knows more about Asian and rare scripts.
        boolean known = true;
        for (int i = 0; i < n; i++) known &= s.charAt(i) < 0x300 || s.charAt(i) == 0x3a3;
        if (known || s.indexOf('\u03a3') < 0) add(42, s.toLowerCase());
        add(42, s.toLowerCase() == s);
        add(43, s.toUpperCase());
        add(43, s.toUpperCase() == s);
        add(44, s.trim());
        add(45, String.valueOf(s.toCharArray()) + String.valueOf(s.toCharArray(), from, to - from) + String.copyValueOf(s.toCharArray(), from, to - from));
        int[] points = new int[n];
        byte[] bytes = new byte[n];
        for (int i = 0; i < n; i++) {
            points[i] = s.codePointAt(i);
            bytes[i] = (byte) (random(2) == 0 ? s.charAt(i) : random(3) == 0 ? 0xE0 + random(32) : 0x80 + random(64));
        }
        add(46, new String(points, from, to - from));
        add(47, new String(bytes));
        add(48, new String(bytes, from, to - from));
        add(49, new String(new StringBuilder(s)));
        add(50, s + t + c + (char) c + from * 0.37 + (from > 3) + null + (long) c * c * c * c);
        add(51, new String(bytes, from));

        // Known gap: the capacity after a character above 255, and what depends on it.
        boolean narrow = c < 256;
        for (int i = 0; i < n + m; i++) narrow &= (i < n ? s.charAt(i) : t.charAt(i - n)) < 256;
        StringBuilder b = new StringBuilder(random(2) == 0 ? s : "");
        add(60, b.capacity());
        for (int i = random(12); i > 0; i--) {
            int length = b.length(), at = random(length + 1), end = at + random(length - at + 3), what = random(44);
            switch (what) {
                case 0 -> b.append(t);
                case 1 -> b.append((char) c);
                case 2 -> b.append(c);
                case 3 -> b.append((long) c << 40);
                case 4 -> b.append(c / 7.0);
                case 5 -> b.append(c / 7f);
                case 6 -> b.append(c > 100);
                case 7 -> b.append((Object) null);
                case 8 -> b.append((CharSequence) t, 0, m);
                case 9 -> b.append(new StringBuilder(t));
                case 10 -> b.append(s, from, to);
                case 11 -> b.append(t.toCharArray());
                case 12 -> b.append(s.toCharArray(), from, to - from);
                case 13 -> b.appendCodePoint(c);
                case 14 -> b.delete(at, end);
                case 15 -> { if (at < length) b.deleteCharAt(at); }
                case 16 -> b.insert(at, t);
                case 17 -> b.insert(at, (char) c);
                case 18 -> b.insert(at, c);
                case 19 -> b.insert(at, (long) c << 40);
                case 20 -> b.insert(at, c / 3.0);
                case 21 -> b.insert(at, c / 3f);
                case 22 -> b.insert(at, c > 100);
                case 23 -> b.insert(at, (Object) t);
                case 24 -> b.insert(at, (CharSequence) s, from, to);
                case 25 -> b.insert(at, s.toCharArray());
                case 26 -> b.insert(at, s.toCharArray(), from, to - from);
                case 27 -> b.replace(at, end, t);
                case 28, 29 -> b.reverse();
                case 30 -> { if (at < length) b.setCharAt(at, (char) c); }
                case 31 -> b.setLength(random(40));
                case 32 -> b.ensureCapacity(random(60) - 5);
                case 33 -> b.repeat(c, random(3));
                case 34 -> b.repeat(t, random(3));
                case 35 -> b.append(b);
                case 36 -> { if (narrow) b.insert(at, b); }
                case 37 -> b.append((String) null);
                case 38 -> b.insert(at, (String) null);
                case 39 -> b.insert(at, new StringBuilder(t));
                default -> b.append(part);
            }
            add(61 + what, b.toString());
            add(110, b.length());
            if (narrow) add(111, b.capacity());
            if (length > 200) break;
        }
        int length = b.length();
        add(112, b.indexOf(part) + 100 * b.lastIndexOf(part) + 10000 * b.indexOf(part, any) + 1000000 * b.lastIndexOf(part, any));
        for (int i = 0; i < length; i++) add(113, b.charAt(i) + b.codePointAt(i));
        add(114, b.compareTo(new StringBuilder(s)));
        int start = random(length + 1);
        add(115, b.substring(start) + b.substring(start / 2, start) + b.subSequence(start / 3, start));
        add(116, b.isEmpty());
    }

    public static void main(String[] args) {
        state = Long.parseLong(args[0]);
        int count = Integer.parseInt(args[1]);
        if (args.length > 2) watch = Integer.parseInt(args[2]);
        String last = "";
        for (int i = 1; i <= count; i++) {
            String s = string(i % 100 == 0 ? 200 : 16);
            test(s, random(3) == 0 ? last : string(5));
            last = s;
            if (i % 10000 == 0 || i == count) {
                System.out.println("after " + i);
                for (int j = 0; j < sums.length; j++) System.out.println(j + " " + sums[j]);
            }
        }
    }
}
