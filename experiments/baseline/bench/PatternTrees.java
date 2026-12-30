// Works out and simplifies trees of sealed records again and again.
public class PatternTrees {
    sealed interface Expr permits Num, Var, Add, Mul, Neg { }
    record Num(int value) implements Expr { }
    record Var(int index) implements Expr { }
    record Add(Expr left, Expr right) implements Expr { }
    record Mul(Expr left, Expr right) implements Expr { }
    record Neg(Expr of) implements Expr { }

    static int eval(Expr e, int[] vars) {
        return switch (e) {
            case Num(int value) -> value;
            case Var(int index) -> vars[index];
            case Add(Expr left, Expr right) -> eval(left, vars) + eval(right, vars);
            case Mul(Expr left, Expr right) -> eval(left, vars) * eval(right, vars);
            case Neg(Expr of) -> -eval(of, vars);
        };
    }

    static Expr simplify(Expr e) {
        return switch (e) {
            case Add(Num(int a), Num(int b)) -> new Num(a + b);
            case Add(Num(int a), Expr right) when a == 0 -> simplify(right);
            case Add(Expr left, Expr right) -> new Add(simplify(left), simplify(right));
            case Mul(Num(int a), Expr right) when a == 1 -> simplify(right);
            case Mul(Expr left, Expr right) -> new Mul(simplify(left), simplify(right));
            case Neg(Neg(Expr of)) -> simplify(of);
            case Neg(Expr of) -> new Neg(simplify(of));
            case Num n -> n;
            case Var v -> v;
        };
    }

    static Expr build(int depth, int seed) {
        if (depth == 0) return seed % 3 == 0 ? new Num(seed & 3) : new Var(seed & 7);
        return switch (seed % 4) {
            case 0 -> new Add(build(depth - 1, seed * 5 + 1 & 1023), build(depth - 1, seed * 3 + 2 & 1023));
            case 1 -> new Mul(build(depth - 1, seed * 7 + 3 & 1023), build(depth - 1, seed + 5 & 1023));
            default -> new Neg(new Add(build(depth - 1, seed * 3 + 1 & 1023), build(depth - 1, seed + 9 & 1023)));
        };
    }

    public static void main(String[] args) {
        Expr e = build(12, 1);
        int[] vars = { 1, 2, 3, 4, 5, 6, 7, 8 };
        int sum = 0;
        for (int i = 0; i < 1500; i++) {
            vars[i & 7] = i;
            sum += eval(e, vars);
            if (i % 10 == 0) sum += eval(simplify(e), vars);
        }
        System.out.println(sum);
    }
}
