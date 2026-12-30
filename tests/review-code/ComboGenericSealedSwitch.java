public class ComboGenericSealedSwitch {
    sealed interface Result<T> permits Ok, Err, Pending {}
    sealed interface Err<T> extends Result<T> permits NetErr, ParseErr {}
    record Ok<T>(T value) implements Result<T> {}
    record NetErr<T>(int code) implements Err<T> {}
    record ParseErr<T>(String msg) implements Err<T> {}
    enum PendingKind { WAIT, RETRY }
    record Pending<T>(PendingKind kind) implements Result<T> {}

    static <T> String show(Result<T> r) {
        return switch (r) {
            case Ok(var v) -> "OK:" + v;
            case NetErr(int c) -> "NET:" + c;
            case ParseErr(String m) -> "PARSE:" + m;
            case Pending(PendingKind k) -> switch (k) {
                case WAIT -> "WAIT";
                case RETRY -> "RETRY";
            };
        };
    }

    static <T> String showErr(Err<T> e) {
        return switch (e) {
            case NetErr(int c) when c >= 500 -> "SERVER:" + c;
            case NetErr(int c) -> "CLIENT:" + c;
            case ParseErr(var m) -> "P:" + m;
        };
    }

    static String showObj(Object o) {
        return switch (o) {
            case Pending(PendingKind k) when k == PendingKind.WAIT -> "wait-direct";
            case Err<?> e -> "err:" + showErr(e);
            case Ok<?> ok -> "ok:" + ok.value();
            case Pending<?> p -> "pend:" + p.kind();
            case null -> "null";
            default -> "other";
        };
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    public static void main(String[] args) {
        Result<String>[] rs = new Result[] {
            new Ok<>("data"),
            new NetErr<>(404),
            new NetErr<>(503),
            new ParseErr<>("bad"),
            new Pending<>(PendingKind.WAIT),
            new Pending<>(PendingKind.RETRY),
        };
        for (Result<String> r : rs) {
            System.out.println(show(r) + " | " + showObj(r));
        }
        System.out.println(showObj(null));
        System.out.println(showObj(123));
    }
}
