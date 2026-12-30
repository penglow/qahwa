public class SwitchGenericRecord {
    sealed interface Expr<T> permits Lit, Pair {}
    record Lit<T>(T value) implements Expr<T> {}
    record Pair<A, B>(A first, B second) implements Expr<A> {}

    record Box<T>(T item) {}

    static <T> String showExpr(Expr<T> e) {
        return switch (e) {
            case Lit(var v) -> "Lit:" + (v == null ? "null" : v.getClass().getSimpleName() + "=" + v);
            case Pair<?, ?>(var a, var b) -> "Pair:" + a + "," + b;
        };
    }

    static String matchBoxString(Box<String> b) {
        return switch (b) {
            case Box(var s) when s != null && s.isEmpty() -> "empty";
            case Box(String s) -> "str:" + s;
        };
    }

    static String matchBoxObj(Box<Object> b) {
        return switch (b) {
            case Box(String s) -> "S:" + s;
            case Box(Integer i) -> "I:" + i;
            case Box(Box(var inner)) -> "BB:" + inner;
            case Box(Object o) -> "O:" + o;
        };
    }

    static String matchRaw(Box<?> b) {
        return switch (b) {
            case Box(String s) -> "RS:" + s;
            case Box(var x) -> "RX:" + x;
        };
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    static String matchPolluted() {
        Box raw = new Box(123);
        Box<String> bs = raw;
        try {
            return switch (bs) {
                case Box(String s) -> "S:" + s;
            };
        } catch (ClassCastException e) {
            return "CCE";
        }
    }

    public static void main(String[] args) {
        System.out.println(showExpr(new Lit<>("abc")));
        System.out.println(showExpr(new Lit<>(null)));
        System.out.println(showExpr(new Pair<>(1, "two")));
        System.out.println(matchBoxString(new Box<>("")));
        System.out.println(matchBoxString(new Box<>("x")));
        System.out.println(matchBoxString(new Box<>(null)));
        System.out.println(matchBoxObj(new Box<>("s")));
        System.out.println(matchBoxObj(new Box<>(7)));
        System.out.println(matchBoxObj(new Box<>(new Box<>("deep"))));
        System.out.println(matchBoxObj(new Box<>(null)));
        System.out.println(matchRaw(new Box<>("r")));
        System.out.println(matchRaw(new Box<>(9)));
        System.out.println(matchPolluted());
    }
}
