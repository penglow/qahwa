// Nested conditions and several pattern variables in one expression (JLS 6.3.1.1-6.3.1.4).
class Nested {
    static String combine(Object a, Object b, Object c) {
        String out = "";
        if (a instanceof String s && b instanceof Integer n && n > s.length() && c instanceof String t) {
            out += "all:" + s + ":" + n + ":" + t + " ";
        }
        if (a instanceof Integer x) {
            if (b instanceof Integer y) {
                if (c instanceof Integer z) {
                    out += "sum=" + (x + y + z) + " ";
                }
            }
        }
        if (a instanceof String s) {
            if (b instanceof String t && !t.equals(s)) {
                out += "diff:" + s + t + " ";
            } else if (b instanceof String t) {
                out += "same:" + s + " ";
            }
        }
        return out;
    }

    static String orChain(Object a, Object b) {
        if (!(a instanceof String s) || !(b instanceof Integer n) || n < s.length()) {
            return "short";
        }
        return s + ":" + n;
    }

    static String ternaryChain(Object a, Object b) {
        String r = a instanceof String s
            ? (b instanceof Integer n && n > 0 ? s + n : s)
            : (b instanceof String t ? t : "none");
        return r;
    }

    static String parenChain(Object a, Object b) {
        if ((a instanceof String s) && ((b instanceof String t) && (s.length() == t.length()))) {
            return "same-length:" + s + t;
        }
        if ((a instanceof CharSequence c) && (c.length() > 0) && (a instanceof String s) && s.length() == c.length()) {
            return "charseq:" + s;
        }
        return "no";
    }

    static String several(Object o, Object p) {
        if (o instanceof String s && s.length() > 0 && p instanceof Integer n && n > 0
            && s.length() + n > 3 && p instanceof Integer m && m == n) {
            return "several:" + s + ":" + n;
        }
        return "fewer";
    }

    public static void main(String[] args) {
        System.out.println(combine("abc", Integer.valueOf(5), "z"));
        System.out.println(combine("abc", Integer.valueOf(2), "z"));
        System.out.println(combine(Integer.valueOf(1), Integer.valueOf(2), Integer.valueOf(3)));
        System.out.println(combine("same", "same", "x"));
        System.out.println(combine("a", "b", "x"));
        System.out.println(orChain("abcd", Integer.valueOf(2)));
        System.out.println(orChain("ab", Integer.valueOf(5)));
        System.out.println(orChain(Integer.valueOf(1), Integer.valueOf(2)));
        System.out.println(ternaryChain("s", Integer.valueOf(3)));
        System.out.println(ternaryChain("s", Integer.valueOf(-1)));
        System.out.println(ternaryChain(Integer.valueOf(1), "t"));
        System.out.println(ternaryChain(null, null));
        System.out.println(parenChain("ab", "cd"));
        System.out.println(parenChain("ab", "c"));
        System.out.println(several("ab", Integer.valueOf(4)));
        System.out.println(several("ab", Integer.valueOf(1)));
    }
}
