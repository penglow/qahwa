// Pattern variables in field initializers, initializers and constructors (JLS 6.3, 8.3.2, 8.6, 8.7, 16.9).
class Initializers {
    static Object pick(String s) {
        return s;
    }

    static Object pick(int n) {
        return Integer.valueOf(n);
    }

    static final int SIZE;
    static String STATIC_BLOCK;
    static int STATIC_LEN = pick("static") instanceof String s ? s.length() : -1;
    static String STATIC_TEXT = pick(7) instanceof String s ? s : "not-string";

    static {
        Object o = pick("block");
        if (!(o instanceof String s)) {
            throw new IllegalStateException("bad static");
        }
        STATIC_BLOCK = s.toUpperCase();
        SIZE = s.length();
    }

    int len = pick("instance") instanceof String s ? s.length() : -1;
    String text = pick("hello") instanceof String s && s.startsWith("h") ? s.toUpperCase() : "no";
    String block;
    final String built;

    {
        Object o = pick("init");
        if (o instanceof String s && s.length() == 4) {
            block = "init:" + s;
        } else {
            block = "bad";
        }
    }

    Initializers(Object o) {
        if (!(o instanceof String s)) {
            built = "none";
        } else {
            built = s + ":" + s.length();
        }
    }

    Initializers(Object o, int n) {
        if (o instanceof String s) {
            built = n + ":" + s;
        } else {
            throw new IllegalArgumentException("not string");
        }
    }

    static String localInStatic(Object o) {
        if (o instanceof String s) {
            return "static:" + s;
        }
        return "none";
    }

    public static void main(String[] args) {
        System.out.println(SIZE + " " + STATIC_BLOCK + " " + STATIC_LEN + " " + STATIC_TEXT);
        Initializers a = new Initializers("abc");
        System.out.println(a.len + " " + a.text + " " + a.block + " " + a.built);
        Initializers b = new Initializers(Integer.valueOf(1));
        System.out.println(b.built);
        Initializers c = new Initializers("xy", 3);
        System.out.println(c.built);
        try {
            new Initializers(null, 1);
        } catch (IllegalArgumentException e) {
            System.out.println("caught " + e.getMessage());
        }
        System.out.println(localInStatic("q"));
    }
}
