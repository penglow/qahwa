public class InstanceofFlowLoops {
    record Box(Object v) {}
    record Pair(int a, int b) {}

    static String testAndOr(Object o, boolean flag) {
        String out = "";
        if (o instanceof String s && s.length() > 2) {
            out += "long:" + s;
        } else if (o instanceof String s) {
            out += "short:" + s;
        }
        if (!(o instanceof Integer i) || i < 0) {
            out += ";nonpos";
        } else {
            out += ";pos:" + i;
        }
        if (flag && o instanceof Box(Integer n) && n % 2 == 0) {
            out += ";even:" + n;
        }
        return out;
    }

    static String testEarlyReturn(Object o) {
        if (!(o instanceof String s)) {
            return "not-str";
        }
        if (s.isEmpty()) return "empty";
        return "str:" + s.toUpperCase();
    }

    static int testForLoop(Object[] items) {
        int sum = 0;
        for (int i = 0; i < items.length && items[i] instanceof Pair(int a, int b); i++) {
            sum += a + b;
        }
        return sum;
    }

    static int testDoWhile(Object[] items) {
        int i = 0, last = -1;
        Object cur;
        do {
            cur = items[i++];
        } while (cur instanceof Integer n && (last = n) < 10 && i < items.length);
        return last;
    }

    static String testTernary(Object o) {
        return o instanceof String s && !s.isEmpty() ? "yes:" + s : "no";
    }

    static String testReusedName(Object a, Object b) {
        String r = "";
        if (a instanceof String s) r += s;
        if (b instanceof String s) r += "+" + s;
        return r;
    }

    public static void main(String[] args) {
        for (Object o : new Object[] { "hello", "hi", 5, -3, new Box(4), new Box(3), null }) {
            System.out.println(o + " => " + testAndOr(o, true) + " | " + testEarlyReturn(o) + " | " + testTernary(o));
        }
        System.out.println("for1=" + testForLoop(new Object[] { new Pair(1, 2), new Pair(3, 4), "stop", new Pair(5, 6) }));
        System.out.println("for2=" + testForLoop(new Object[] { null, new Pair(1, 1) }));
        System.out.println("do1=" + testDoWhile(new Object[] { 2, 5, 12, 3 }));
        System.out.println("do2=" + testDoWhile(new Object[] { "x", 5 }));
        System.out.println("reuse=" + testReusedName("aa", "bb") + "," + testReusedName(1, "bb"));
    }
}
