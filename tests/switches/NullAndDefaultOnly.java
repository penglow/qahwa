// A `switch` that has only `case null` and `default`, as statement and as expression.
public class NullAndDefaultOnly {
    record P(int x) { }
    static String a(Object o) { return switch (o) { case null -> "null"; default -> "other " + o; }; }
    static String c(Object o) { return switch (o) { case null, default -> "any " + o; }; }
    static String d(P p) {
        String s = "";
        switch (p) { case null: s += "null "; default: s += "after "; }
        switch (p) { case null -> s += "n"; default -> { s += "d" + p.x(); } }
        return s;
    }
    static int e(CharSequence t) { switch (t) { case null: return -1; default: } return t.length(); }
    static String f(int[] all) { return switch (all) { case null -> "none"; default -> { int n = 0; for (int i : all) n += i; yield "sum " + n; } }; }
    static String g(Integer i) { return switch (i) { case null -> "null"; default -> "int " + (i + 1); }; }
    static String h(String s) { return switch (s) { case null -> "null"; default -> s + "!"; }; }

    public static void main(String[] args) {
        System.out.println(a(1) + a(null) + c(2) + c(null));
        System.out.println(d(new P(3)) + d(null) + e("four") + e(null) + f(new int[] { 1, 2 }) + f(null) + g(6) + g(null) + h("s") + h(null));
    }
}
