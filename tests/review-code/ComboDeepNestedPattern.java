public class ComboDeepNestedPattern {
    record A(B b, int n) {}
    record B(C c, String s) {}
    record C(D d, boolean flag) {}
    record D(Object v) {}

    static String match(Object o) {
        return switch (o) {
            case A(B(C(D(String s), boolean f), var bs), int n) when f && s.length() > 1 && n > 0 ->
                "DEEP_STR:" + s + ":" + bs + ":" + n;
            case A(B(C(D(Integer i), var f), String bs), int n) ->
                "DEEP_INT:" + i + ":" + f + ":" + bs + ":" + n;
            case A(B(C(D(var x), var f), var bs), var n) ->
                "DEEP_ANY:" + x + ":" + f + ":" + bs + ":" + n;
            case A(B(C(var d, var f), var bs), var n) when d == null ->
                "NULL_D:" + f;
            case A(B(var c, var bs), var n) when c == null ->
                "NULL_C:" + bs;
            case A(var b, var n) when b == null ->
                "NULL_B:" + n;
            case null -> "NULL";
            default -> "OTHER";
        };
    }

    public static void main(String[] args) {
        Object[] items = {
            new A(new B(new C(new D("hi"), true), "b"), 3),
            new A(new B(new C(new D("h"), true), "b"), 3),
            new A(new B(new C(new D(7), false), "b"), 2),
            new A(new B(new C(new D(null), true), null), 1),
            new A(new B(new C(null, false), "x"), 0),
            new A(new B(null, "y"), 5),
            new A(null, 8),
            null,
            "nope",
        };
        for (Object it : items) {
            System.out.println(match(it));
        }
    }
}
