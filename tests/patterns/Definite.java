// Pattern variables and definite assignment of other locals (JLS 16.1.2, 16.1.8, 16.2.7).
class Definite {
    static String assignedInCondition(Object o) {
        int q;
        if (o instanceof String s && (q = s.length()) > 2) {
            q++;
        } else {
            q = -1;
        }
        return "q=" + q;
    }

    static String blankFinal(Object o) {
        final int r;
        if (o instanceof String s) {
            r = s.length();
        } else {
            r = 0;
        }
        int t = r + 1;
        return "r=" + r + " t=" + t;
    }

    static String afterGuard(Object o) {
        if (!(o instanceof String s)) {
            return "none";
        }
        int q2 = s.length();
        q2 += 2;
        return "q2=" + q2;
    }

    static String finalInExpression(Object o) {
        final int f = o instanceof String s ? s.length() : 0;
        final String name = o instanceof String s ? s.toUpperCase() : "NONE";
        return f + ":" + name;
    }

    static int lambdaCapture(Object o) {
        int base;
        if (o instanceof String s) {
            base = s.length();
        } else {
            base = 1;
        }
        java.util.function.IntSupplier f = () -> base + 1;
        return f.getAsInt();
    }

    static int loopAssigned(Object o) {
        int n = 0;
        Object v = o;
        for (int i = 0; !(v instanceof String s); i++) {
            n++;
            v = "v" + i;
        }
        int extra = n + s.length();
        if (o instanceof String t) {
            extra += t.length();
        }
        return extra;
    }

    static int blankAssignedTwiceBranch(Object o, boolean flag) {
        final int x;
        if (o instanceof String s) {
            x = s.length();
        } else if (flag) {
            x = 1;
        } else {
            x = 2;
        }
        return x;
    }

    static String reuseAfterBlock(Object o) {
        String out = "";
        if (!(o instanceof String s)) {
            out = "no";
        } else {
            out = s;
        }
        int s = 4;
        return out + ":" + s;
    }

    public static void main(String[] args) {
        System.out.println(assignedInCondition("abcd") + " " + assignedInCondition("a"));
        System.out.println(assignedInCondition(Integer.valueOf(1)));
        System.out.println(blankFinal("xyz") + " " + blankFinal(null));
        System.out.println(afterGuard("hi") + " " + afterGuard(Integer.valueOf(1)));
        System.out.println(finalInExpression("ab") + " " + finalInExpression(Integer.valueOf(1)));
        System.out.println(lambdaCapture("abc") + " " + lambdaCapture(null));
        System.out.println(loopAssigned(Integer.valueOf(0)) + " " + loopAssigned("hi"));
        System.out.println(blankAssignedTwiceBranch("abcd", true));
        System.out.println(blankAssignedTwiceBranch(null, true));
        System.out.println(blankAssignedTwiceBranch(null, false));
        System.out.println(reuseAfterBlock("ok") + " " + reuseAfterBlock(null));
    }
}
