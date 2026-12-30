import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class ExprEvaluator {
    sealed interface Expr permits Num, Var, Add, Sub, Mul, Div, Neg {
    }

    record Num(int value) implements Expr {
    }

    record Var(String name) implements Expr {
    }

    record Add(Expr left, Expr right) implements Expr {
    }

    record Sub(Expr left, Expr right) implements Expr {
    }

    record Mul(Expr left, Expr right) implements Expr {
    }

    record Div(Expr left, Expr right) implements Expr {
    }

    record Neg(Expr inner) implements Expr {
    }

    static class Parser {
        private final String text;
        private int pos;

        Parser(String text) {
            this.text = text;
        }

        Expr parse() {
            Expr result = parseSum();
            skip();
            if (pos != text.length()) {
                throw new IllegalArgumentException("unexpected '" + text.charAt(pos) + "' at " + pos);
            }
            return result;
        }

        private void skip() {
            while (pos < text.length() && Character.isWhitespace(text.charAt(pos))) {
                pos++;
            }
        }

        private boolean take(char ch) {
            skip();
            if (pos < text.length() && text.charAt(pos) == ch) {
                pos++;
                return true;
            }
            return false;
        }

        private Expr parseSum() {
            Expr left = parseProduct();
            while (true) {
                if (take('+')) {
                    left = new Add(left, parseProduct());
                } else if (take('-')) {
                    left = new Sub(left, parseProduct());
                } else {
                    return left;
                }
            }
        }

        private Expr parseProduct() {
            Expr left = parseUnary();
            while (true) {
                if (take('*')) {
                    left = new Mul(left, parseUnary());
                } else if (take('/')) {
                    left = new Div(left, parseUnary());
                } else {
                    return left;
                }
            }
        }

        private Expr parseUnary() {
            if (take('-')) {
                return new Neg(parseUnary());
            }
            return parsePrimary();
        }

        private Expr parsePrimary() {
            skip();
            if (take('(')) {
                Expr inner = parseSum();
                if (!take(')')) {
                    throw new IllegalArgumentException("missing ) at " + pos);
                }
                return inner;
            }
            if (pos >= text.length()) {
                throw new IllegalArgumentException("unexpected end");
            }
            char ch = text.charAt(pos);
            if (Character.isDigit(ch)) {
                int start = pos;
                while (pos < text.length() && Character.isDigit(text.charAt(pos))) {
                    pos++;
                }
                return new Num(Integer.parseInt(text.substring(start, pos)));
            }
            if (Character.isLetter(ch)) {
                int start = pos;
                while (pos < text.length() && (Character.isLetterOrDigit(text.charAt(pos)) || text.charAt(pos) == '_')) {
                    pos++;
                }
                return new Var(text.substring(start, pos));
            }
            throw new IllegalArgumentException("bad token '" + ch + "' at " + pos);
        }
    }

    static int eval(Expr expr, Map<String, Integer> env) {
        return switch (expr) {
            case Num(var value) -> value;
            case Var(var name) -> {
                Integer value = env.get(name);
                if (value == null) {
                    throw new IllegalArgumentException("unknown variable " + name);
                }
                yield value;
            }
            case Add(var left, var right) -> eval(left, env) + eval(right, env);
            case Sub(var left, var right) -> eval(left, env) - eval(right, env);
            case Mul(var left, var right) -> eval(left, env) * eval(right, env);
            case Div(var left, var right) -> {
                int divisor = eval(right, env);
                if (divisor == 0) {
                    throw new ArithmeticException("divide " + eval(left, env) + " by zero");
                }
                yield eval(left, env) / divisor;
            }
            case Neg(var inner) -> -eval(inner, env);
        };
    }

    static Expr fold(Expr expr) {
        return switch (expr) {
            case Add(Num(var a), Num(var b)) -> new Num(a + b);
            case Sub(Num(var a), Num(var b)) -> new Num(a - b);
            case Mul(Num(var a), Num(var b)) -> new Num(a * b);
            case Div(Num(var a), Num(var b)) when b != 0 && a % b == 0 -> new Num(a / b);
            case Neg(Num(var a)) -> new Num(-a);
            case Add(var l, var r) -> new Add(fold(l), fold(r));
            case Sub(var l, var r) -> new Sub(fold(l), fold(r));
            case Mul(var l, var r) -> new Mul(fold(l), fold(r));
            case Div(var l, var r) -> new Div(fold(l), fold(r));
            case Neg(var inner) -> new Neg(fold(inner));
            case Num n -> n;
            case Var v -> v;
        };
    }

    static Expr simplifyConstants(Expr expr) {
        Expr folded = fold(expr);
        return switch (folded) {
            case Add(var l, var r) -> {
                Expr left = simplifyConstants(l);
                Expr right = simplifyConstants(r);
                yield switch (left) {
                    case Num(var a) when a == 0 -> right;
                    default -> new Add(left, right);
                };
            }
            case Sub(var l, var r) -> {
                Expr left = simplifyConstants(l);
                Expr right = simplifyConstants(r);
                if (right instanceof Num(var b) && b == 0) {
                    yield left;
                }
                yield new Sub(left, right);
            }
            case Mul(var l, var r) -> {
                Expr left = simplifyConstants(l);
                Expr right = simplifyConstants(r);
                if (left instanceof Num(var a) && a == 0) {
                    yield new Num(0);
                }
                if (right instanceof Num(var b) && b == 0) {
                    yield new Num(0);
                }
                yield new Mul(left, right);
            }
            case Div d -> new Div(simplifyConstants(d.left()), simplifyConstants(d.right()));
            case Neg n -> new Neg(simplifyConstants(n.inner()));
            case Num n -> n;
            case Var v -> v;
        };
    }

    static String show(Expr expr) {
        return switch (expr) {
            case Num(var value) -> Integer.toString(value);
            case Var(var name) -> name;
            case Add(var l, var r) -> "(" + show(l) + " + " + show(r) + ")";
            case Sub(var l, var r) -> "(" + show(l) + " - " + show(r) + ")";
            case Mul(var l, var r) -> "(" + show(l) + " * " + show(r) + ")";
            case Div(var l, var r) -> "(" + show(l) + " / " + show(r) + ")";
            case Neg(var inner) -> "-" + show(inner);
        };
    }

    static int size(Expr expr) {
        return switch (expr) {
            case Num n -> 1;
            case Var v -> 1;
            case Add(var l, var r) -> 1 + size(l) + size(r);
            case Sub(var l, var r) -> 1 + size(l) + size(r);
            case Mul(var l, var r) -> 1 + size(l) + size(r);
            case Div(var l, var r) -> 1 + size(l) + size(r);
            case Neg(var inner) -> 1 + size(inner);
        };
    }

    public static void main(String[] args) {
        Map<String, Integer> env = new LinkedHashMap<>();
        env.put("x", 6);
        env.put("y", 3);
        env.put("z", 0);
        List<String> inputs = List.of(
                "2 + 3 * 4",
                "x * (y + 1) - 4 / 2",
                "-(x - y) * 2",
                "x / z + 1",
                "(x + 1",
                "2 + w * 3",
                "(2 + 3) * (4 + 5) - zero * 7");
        for (String input : inputs) {
            System.out.println("input: " + input);
            try {
                Expr parsed = new Parser(input).parse();
                Expr folded = fold(parsed);
                Expr simple = simplifyConstants(parsed);
                System.out.println("  parsed: " + show(parsed));
                System.out.println("  folded: " + show(folded) + " (size " + size(folded) + ")");
                if (!show(simple).equals(show(parsed))) {
                    System.out.println("  simple: " + show(simple));
                }
                System.out.println("  value:  " + eval(parsed, env));
            } catch (IllegalArgumentException e) {
                System.out.println("  error: " + e.getMessage());
            } catch (ArithmeticException e) {
                System.out.println("  arithmetic: " + e.getMessage());
            }
        }
        System.out.println("variables: " + env);
        System.out.println("expression classes: " + new Num(1).getClass().getSimpleName() + " "
                + (new Parser("1").parse() instanceof Num));
    }
}
