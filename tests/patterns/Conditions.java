// Pattern variables in boolean expressions: &&, ||, !, ?: and parentheses (JLS 6.3.1).
class Conditions {
    static String andTest(Object o) {
        if (o instanceof String s && s.length() > 1) {
            return "long:" + s;
        }
        return "no";
    }

    static String orTest(Object o) {
        if (!(o instanceof String s) || s.isEmpty()) {
            return "missing-or-empty";
        }
        return "word:" + s;
    }

    static String notTest(Object o) {
        if (!(o instanceof String s)) {
            return "not";
        } else {
            return "yes:" + s;
        }
    }

    static String parenTest(Object o) {
        if (!((o instanceof String p))) {
            return "none";
        }
        if (((o instanceof String s) && (s.length() > 2))) {
            return "paren:" + s;
        }
        return "short:" + p;
    }

    static String chooseTest(Object o, Object p) {
        String first = o instanceof String s ? s.toUpperCase() : "none";
        String second = !(o instanceof String s) ? "none" : s.toLowerCase();
        String third = o instanceof String s ? s : p instanceof Integer n ? "int:" + n : "other";
        return first + "|" + second + "|" + third;
    }

    static String pairTest(Object o, Object p) {
        if (o instanceof String s && p instanceof Integer n && n > s.length()) {
            return s + "/" + n;
        }
        if (o instanceof String s || p instanceof Integer n) {
            String first = o instanceof String s2 ? s2 : "?";
            String second = p instanceof Integer n2 ? "" + n2 : "?";
            return "one:" + first + "/" + second;
        }
        return "neither";
    }

    public static void main(String[] args) {
        Object[] values = {"hello", "a", "", null, Integer.valueOf(7)};
        for (int i = 0; i < values.length; i++) {
            Object o = values[i];
            System.out.println(andTest(o) + " " + orTest(o) + " " + notTest(o) + " " + parenTest(o));
        }
        System.out.println(chooseTest("Abc", Integer.valueOf(3)));
        System.out.println(chooseTest(Integer.valueOf(4), Integer.valueOf(3)));
        System.out.println(chooseTest(null, null));
        System.out.println(pairTest("abc", Integer.valueOf(4)));
        System.out.println(pairTest("abc", Integer.valueOf(2)));
        System.out.println(pairTest(Integer.valueOf(1), Integer.valueOf(2)));
        System.out.println(pairTest(null, null));
    }
}
