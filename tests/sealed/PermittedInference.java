// Sealed types without a permits clause infer direct subclasses from the compilation unit.
sealed interface Expr {
    int eval();
}

record Lit(int value) implements Expr {
    public int eval() { return value; }
}

record Add(Expr left, Expr right) implements Expr {
    public int eval() { return left.eval() + right.eval(); }
}

final class Neg implements Expr {
    private final Expr inner;
    Neg(Expr inner) { this.inner = inner; }
    public int eval() { return -inner.eval(); }
}

class PermittedInference {
    static sealed interface Token {}
    static record Word(String text) implements Token {}
    enum Punct implements Token { COMMA, DOT, BANG }

    static sealed class Base {
        final String tag;
        Base(String tag) { this.tag = tag; }
    }
    static final class Left extends Base {
        Left() { super("left"); }
    }
    static final class Right extends Base {
        Right() { super("right"); }
    }

    static String tokenName(Token token) {
        if (token instanceof Word word) return "word " + word.text().length();
        if (token instanceof Punct punct) return "punct " + punct;
        return "token";
    }

    static String baseName(Base base) {
        if (base instanceof Left) return "L:" + base.tag;
        if (base instanceof Right) return "R:" + base.tag;
        return base.tag;
    }

    public static void main(String[] args) {
        Expr expr = new Add(new Lit(3), new Neg(new Lit(4)));
        System.out.println("expr=" + expr.eval());
        System.out.println("lit=" + new Lit(9).eval());
        Expr[] all = { new Lit(1), new Add(new Lit(2), new Lit(5)), new Neg(new Lit(7)) };
        int sum = 0;
        for (Expr e : all) {
            sum += e.eval();
            System.out.println(e.getClass().getSimpleName() + " " + e.eval());
        }
        System.out.println("sum=" + sum);
        Token[] tokens = { new Word("hello"), Punct.DOT, new Word("x"), Punct.COMMA };
        for (Token token : tokens) {
            System.out.println(tokenName(token));
        }
        Base[] bases = { new Left(), new Right(), new Left() };
        for (Base base : bases) {
            System.out.println(baseName(base));
        }
        Base base = bases[0];
        Left left = (Left) base;
        System.out.println("left=" + left.tag + " isBase=" + (left instanceof Base));
    }
}
