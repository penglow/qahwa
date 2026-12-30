public class BadGenericRecordInfer {
    sealed interface Expr<T> permits Wrap {}
    record Wrap<T extends Number>(T num) implements Expr<T> {}
    static <T> String show(Expr<T> e) {
        return switch (e) {
            case Wrap(var n) -> "" + n;
        };
    }
    public static void main(String[] args) {
        System.out.println(show(new Wrap<>(1)));
    }
}
