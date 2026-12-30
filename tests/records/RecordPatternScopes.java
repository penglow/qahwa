// Scope of variables introduced inside record patterns (JLS 6.3, 14.30).
class RecordPatternScopes {
    record R(int x, String s) { }
    record Pair(int a, int b) { }
    int x = 50;

    static int inThen(Object o) {
        if (o instanceof R(int x, String s)) {
            return x + s.length();
        }
        return -1;
    }
    static int inElse(Object o) {
        if (o instanceof R(var x, var s)) {
            return x * 10;
        } else {
            return -2;
        }
    }

    static boolean inAnd(Object o) {
        return o instanceof R(int x, String s) && x > 0 && s.length() > 1;
    }

    static boolean inOr(Object o) {
        return !(o instanceof R(int x, String s)) || x > 10 || s.equals("hi");
    }

    static boolean inOrFalseBranch(Object o) {
        return !(o instanceof Pair(var a, var b)) || a + b < 0;
    }

    static int inTernary(Object o) {
        return o instanceof R(int x, String s) ? x + s.length() : -1;
    }

    static int inNegatedTernary(Object o) {
        return !(o instanceof R(int x, String s)) ? -1 : x + s.length();
    }

    static int inWhile(Object o) {
        while (o instanceof Pair(int a, int b) && a < b) {
            return a + b;
        }
        return -1;
    }

    static int inLoop(Object[] values) {
        int total = 0;
        for (Object o : values) {
            if (o instanceof R(int a, String s) && s != null) {
                total += a + s.length();
            }
        }
        return total;
    }

    static int reuseAfterIf(Object o) {
        if (o instanceof R(int x, String s)) {
            return x + s.length();
        }
        int x = 7;
        String s = "local";
        return x + s.length();
    }

    int shadowField(Object o) {
        if (o instanceof R(int x, String s)) {
            return x + s.length();
        }
        return x;
    }
    static int shadowFieldThis(Object o) {
        RecordPatternScopes scope = new RecordPatternScopes();
        if (o instanceof R(int x, String s)) {
            return x + scope.x + s.length();
        }
        return scope.x;
    }

    static int nestedScope(Object o, Object p) {
        if (o instanceof Pair(int a, var b)) {
            if (p instanceof R(var a2, var b2)) {
                return a + b + a2 + b2.length();
            }
            return a + b;
        }
        return 0;
    }

    public static void main(String[] args) {
        Object r = new R(3, "abc");
        Object other = "not a record";
        Object big = new R(12, "hi");
        Object pair = new Pair(2, 5);
        Object[] all = { r, other, big, pair, new R(-1, "") };
        System.out.println("then " + inThen(r) + " " + inThen(other));
        System.out.println("else " + inElse(r) + " " + inElse(other));
        System.out.println("and " + inAnd(r) + " " + inAnd(other) + " " + inAnd(new R(1, "a")));
        System.out.println("or " + inOr(r) + " " + inOr(other) + " " + inOr(big));
        System.out.println("or false " + inOrFalseBranch(pair) + " " + inOrFalseBranch(other));
        System.out.println("ternary " + inTernary(r) + " " + inTernary(other));
        System.out.println("neg ternary " + inNegatedTernary(r) + " " + inNegatedTernary(other));
        System.out.println("while " + inWhile(pair) + " " + inWhile(new Pair(5, 2)));
        System.out.println("loop " + inLoop(all));
        System.out.println("reuse " + reuseAfterIf(r) + " " + reuseAfterIf(other));
        RecordPatternScopes scope = new RecordPatternScopes();
        System.out.println("shadow " + scope.shadowField(r) + " " + scope.shadowField(other));
        System.out.println("shadow this " + shadowFieldThis(r) + " " + shadowFieldThis(other));
        System.out.println("nested " + nestedScope(pair, r) + " " + nestedScope(pair, other));
        System.out.println("field " + scope.x);
        int x = 100;
        if (r instanceof R(int innerX, String innerS)) {
            System.out.println("inner " + innerX + " " + innerS + " outer " + x);
        }
        System.out.println("reused local " + x);
    }
}
