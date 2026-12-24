// Uses: sealed interfaces, records, pattern matching switch
public class SealedExpr {
    sealed interface Expr permits Num, Add, Mul, Neg {}
    record Num(int v) implements Expr {}
    record Add(Expr l, Expr r) implements Expr {}
    record Mul(Expr l, Expr r) implements Expr {}
    record Neg(Expr e) implements Expr {}
    static int eval(Expr e) {
        return switch (e) {
            case Num n -> n.v();
            case Add(Expr l, Expr r) -> eval(l) + eval(r);
            case Mul(var l, var r) -> eval(l) * eval(r);
            case Neg(Expr x) -> -eval(x);
        };
    }
    static String show(Expr e) {
        return switch (e) {
            case Num n when n.v() < 0 -> "(" + n.v() + ")";
            case Num n -> Integer.toString(n.v());
            case Add a -> "(" + show(a.l()) + "+" + show(a.r()) + ")";
            case Mul m -> show(m.l()) + "*" + show(m.r());
            case Neg n -> "-" + show(n.e());
        };
    }
    public static void main(String[] args) {
        Expr e = new Mul(new Add(new Num(2), new Num(-3)), new Neg(new Add(new Num(4), new Num(5))));
        System.out.println(show(e) + " = " + eval(e));
        System.out.println(e);
    }
}
