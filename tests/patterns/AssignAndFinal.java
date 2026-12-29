// Pattern variables are assignable locals; final ones are not (JLS 14.30.1, 4.12.4, 16).
class AssignAndFinal {
    static String assign(Object o) {
        if (o instanceof String s) {
            s = s + "!";
            s += "?";
            return s;
        }
        return "none";
    }

    static String assignNull(Object o) {
        if (o instanceof String s) {
            s = null;
            return s == null ? "null now" : s;
        }
        return "none";
    }

    static String assignOther(Object o) {
        if (o instanceof CharSequence c) {
            c = "replaced";
            return c + ":" + c.length();
        }
        return "none";
    }

    static String finalPattern(Object o) {
        if (o instanceof final String s) {
            return s.toUpperCase() + ":" + s.length();
        }
        return "none";
    }

    static String captured(Object o) {
        if (o instanceof String s) {
            java.util.function.Supplier<String> get = () -> s + "!";
            return get.get();
        }
        return "none";
    }

    static String capturedFinal(Object o) {
        if (o instanceof final String s) {
            java.util.function.Supplier<String> get = () -> s.toUpperCase();
            return get.get();
        }
        return "none";
    }

    static int definite(Object a, Object b) {
        final int n;
        if (a instanceof String s) {
            n = s.length();
        } else {
            n = 0;
        }
        int m;
        if (a instanceof String s && (m = s.length()) > 1) {
            m++;
        } else {
            m = -1;
        }
        int total = n + m;
        int after = total;
        if (b instanceof String s) {
            after += s.length();
        }
        return after;
    }

    public static void main(String[] args) {
        System.out.println(assign("ab"));
        System.out.println(assign(Integer.valueOf(1)));
        System.out.println(assignNull("x"));
        System.out.println(assignOther("abc"));
        System.out.println(finalPattern("xy"));
        System.out.println(finalPattern(null));
        System.out.println(captured("hi"));
        System.out.println(capturedFinal("hi"));
        System.out.println(definite("abc", "de"));
        System.out.println(definite("a", Integer.valueOf(2)));
        System.out.println(definite(Integer.valueOf(1), "zzz"));
    }
}
