// The left operand of instanceof is evaluated exactly once (JLS 15.20.2).
class SideEffects {
    static Object[] queue;
    static int at;
    static int calls;

    static void reset(Object... items) {
        queue = items;
        at = 0;
        calls = 0;
    }

    static Object next() {
        calls++;
        return queue[at++];
    }

    static String inIf() {
        reset("abc");
        String out = "no";
        if (next() instanceof String s && s.length() == 3 && s.charAt(0) == 'a') {
            out = "yes:" + s;
        }
        return out + " calls=" + calls;
    }

    static String shortCircuit() {
        reset(Integer.valueOf(9));
        String out = "no";
        if (!(next() instanceof String s) || s.isEmpty()) {
            out = "early";
        }
        return out + " calls=" + calls;
    }

    static String inOr() {
        reset("");
        String out = "no";
        if (!(next() instanceof String s) || s.isEmpty()) {
            out = "empty";
        }
        return out + " calls=" + calls;
    }

    static String inTernary() {
        reset("xy");
        String out = next() instanceof String s ? s + "!" : "none";
        return out + " calls=" + calls;
    }

    static String inWhile() {
        reset(Integer.valueOf(1), Integer.valueOf(2), "done");
        int loops = 0;
        while (!(next() instanceof String s)) {
            loops++;
        }
        return loops + ":done calls=" + calls;
    }

    static String inFor() {
        reset("ab", Integer.valueOf(0));
        int n = 0;
        for (; next() instanceof String s; ) {
            n += s.length();
            if (n > 2) {
                break;
            }
        }
        return n + " calls=" + calls;
    }

    static String withNull() {
        reset((Object) null);
        String out;
        if (next() instanceof String s) {
            out = "matched:" + s;
        } else {
            out = "null-false";
        }
        return out + " calls=" + calls;
    }

    static int id(int x) { return x; }

    static String inArgument() {
        reset("abcd");
        int n = id(next() instanceof String s ? s.length() : 0);
        return n + " calls=" + calls;
    }

    public static void main(String[] args) {
        System.out.println(inIf());
        System.out.println(shortCircuit() + " / " + inOr());
        System.out.println(inTernary());
        System.out.println(inWhile());
        System.out.println(inFor());
        System.out.println(withNull());
        System.out.println(inArgument());
    }
}
