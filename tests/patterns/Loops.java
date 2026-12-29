// Pattern variables in while, do, for and enhanced for statements (JLS 6.3.2.3-6.3.2.5).
class Loops {
    static String whileTrue(Object o) {
        int n = 0;
        while (o instanceof String s) {
            n += s.length();
            o = n > 3 ? null : "ab";
        }
        return "iterations:" + n;
    }

    static String whileFalse(Object o) {
        int n = 0;
        while (!(o instanceof String s)) {
            n++;
            o = "value" + n;
        }
        return n + ":" + s;
    }

    static String doFalse(Object o) {
        int n = 0;
        do {
            n++;
            if (!(o instanceof String)) {
                o = "v" + n;
            }
        } while (!(o instanceof String s));
        return n + ":" + s;
    }

    static String doBreak(Object o) {
        int n = 0;
        do {
            n++;
            if (n > 2) {
                break;
            }
            o = "loop";
        } while (!(o instanceof String s));
        return "stopped:" + n + ":" + o;
    }

    static String forParts(Object o) {
        String out = "";
        int n = 0;
        for (Object v = o; v instanceof String s; v = s.length() > 3 ? null : s + "x") {
            n++;
            out += s + ",";
            if (n > 3) {
                break;
            }
        }
        return n + ":" + out;
    }

    static String forFalse(Object o) {
        Object v = o;
        int n = 0;
        for (int i = 0; !(v instanceof String s); i++) {
            n++;
            v = "v" + i;
        }
        return n + ":" + s;
    }

    static int forContinue(Object[] items) {
        int total = 0;
        for (int i = 0; i < items.length; i++) {
            if (!(items[i] instanceof String s)) {
                continue;
            }
            total += s.length();
        }
        return total;
    }

    static String forEachTest(Object[] items) {
        String out = "";
        for (Object item : items) {
            if (item instanceof String s && !s.isEmpty()) {
                out += s.toUpperCase();
            } else if (item instanceof Integer n) {
                out += "[" + n + "]";
            }
        }
        return out;
    }

    public static void main(String[] args) {
        System.out.println(whileTrue("ab") + " " + whileTrue("abcd"));
        System.out.println(whileFalse(Integer.valueOf(0)));
        System.out.println(doFalse(null) + " " + doFalse("ok"));
        System.out.println(doBreak("ok"));
        System.out.println(forParts("xy") + " " + forParts("abcd"));
        System.out.println(forFalse(Integer.valueOf(0)) + " " + forFalse("start"));
        System.out.println(forContinue(new Object[]{"a", Integer.valueOf(2), "bcd"}));
        System.out.println(forEachTest(new Object[]{"hi", Integer.valueOf(3), "", null, "x"}));
    }
}
