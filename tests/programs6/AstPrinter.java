import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class AstPrinter {
    sealed interface Expr permits Lit, Var, Binary, Unary, Let {
    }

    record Lit(int value) implements Expr {
    }

    record Var(String name) implements Expr {
    }

    record Binary(String op, Expr left, Expr right) implements Expr {
        Binary {
            if (!List.of("+", "-", "*", "/", "%").contains(op)) {
                throw new IllegalArgumentException("bad operator " + op);
            }
        }
    }

    record Unary(String op, Expr inner) implements Expr {
        Unary {
            if (!op.equals("-") && !op.equals("!")) {
                throw new IllegalArgumentException("bad unary " + op);
            }
        }
    }

    record Let(String name, Expr value, Expr body) implements Expr {
        Let {
            if (name == null || name.isBlank()) {
                throw new IllegalArgumentException("let needs a name");
            }
        }
    }

    record Eval(int value, int steps) {
    }

    static int precedence(String op) {
        return switch (op) {
            case "+", "-" -> 1;
            case "*", "/", "%" -> 2;
            default -> 3;
        };
    }

    static String wrap(Expr expr, int minPrec) {
        if (expr instanceof Binary binary && precedence(binary.op()) < minPrec) {
            return "(" + pretty(expr) + ")";
        }
        return pretty(expr);
    }

    static String pretty(Expr expr) {
        return switch (expr) {
            case Lit(var value) -> Integer.toString(value);
            case Var(var name) -> name;
            case Binary(var op, var left, var right) -> {
                int p = precedence(op);
                yield wrap(left, p) + " " + op + " " + wrap(right, p + 1);
            }
            case Unary(var op, var inner) -> op + wrap(inner, 3);
            case Let(var name, var value, var body) -> "let " + name + " = " + pretty(value) + " in " + pretty(body);
        };
    }

    static Eval evaluate(Expr expr, Map<String, Integer> env) {
        return switch (expr) {
            case Lit(var value) -> new Eval(value, 1);
            case Var(var name) -> {
                Integer value = env.get(name);
                if (value == null) {
                    throw new IllegalArgumentException("unknown name " + name);
                }
                yield new Eval(value, 1);
            }
            case Unary(var op, var inner) -> {
                Eval e = evaluate(inner, env);
                if (op.equals("-")) {
                    yield new Eval(-e.value(), e.steps() + 1);
                }
                yield new Eval(e.value() == 0 ? 1 : 0, e.steps() + 1);
            }
            case Binary(var op, var left, var right) -> {
                Eval a = evaluate(left, env);
                Eval b = evaluate(right, env);
                int result = switch (op) {
                    case "+" -> a.value() + b.value();
                    case "-" -> a.value() - b.value();
                    case "*" -> a.value() * b.value();
                    case "/" -> {
                        if (b.value() == 0) {
                            throw new ArithmeticException("divide by zero");
                        }
                        yield a.value() / b.value();
                    }
                    case "%" -> {
                        if (b.value() == 0) {
                            throw new ArithmeticException("modulo by zero");
                        }
                        yield a.value() % b.value();
                    }
                    default -> throw new IllegalStateException("unexpected operator " + op);
                };
                yield new Eval(result, a.steps() + b.steps() + 1);
            }
            case Let(var name, var value, var body) -> {
                Eval v = evaluate(value, env);
                Map<String, Integer> inner = new LinkedHashMap<>(env);
                inner.put(name, v.value());
                Eval b = evaluate(body, inner);
                yield new Eval(b.value(), v.steps() + b.steps() + 1);
            }
        };
    }

    static Expr fold(Expr expr) {
        return switch (expr) {
            case Lit l -> l;
            case Var v -> v;
            case Unary(var op, var inner) -> {
                Expr folded = fold(inner);
                if (folded instanceof Lit(var value)) {
                    yield new Lit(op.equals("-") ? -value : (value == 0 ? 1 : 0));
                }
                yield new Unary(op, folded);
            }
            case Binary(var op, var left, var right) -> {
                Expr a = fold(left);
                Expr b = fold(right);
                if (a instanceof Lit(var x) && b instanceof Lit(var y)) {
                    if (op.equals("+")) {
                        yield new Lit(x + y);
                    }
                    if (op.equals("-")) {
                        yield new Lit(x - y);
                    }
                    if (op.equals("*")) {
                        yield new Lit(x * y);
                    }
                    if (op.equals("/") && y != 0 && x % y == 0) {
                        yield new Lit(x / y);
                    }
                    if (op.equals("%") && y != 0) {
                        yield new Lit(x % y);
                    }
                }
                yield new Binary(op, a, b);
            }
            case Let(var name, var value, var body) -> new Let(name, fold(value), fold(body));
        };
    }

    static int countNodes(Expr expr) {
        return switch (expr) {
            case Lit l -> 1;
            case Var v -> 1;
            case Unary(var op, var inner) -> 1 + countNodes(inner);
            case Binary(var op, var left, var right) -> 1 + countNodes(left) + countNodes(right);
            case Let(var name, var value, var body) -> 1 + countNodes(value) + countNodes(body);
        };
    }

    public static void main(String[] args) {
        Map<String, Integer> env = new LinkedHashMap<>();
        env.put("x", 4);
        env.put("y", 3);
        env.put("limit", 10);
        List<Expr> expressions = List.of(
                new Binary("+", new Lit(2), new Binary("*", new Lit(3), new Lit(4))),
                new Binary("*", new Binary("+", new Lit(2), new Lit(3)), new Lit(4)),
                new Binary("-", new Binary("-", new Var("x"), new Lit(1)), new Lit(2)),
                new Unary("-", new Binary("+", new Lit(5), new Lit(7))),
                new Let("total", new Binary("+", new Var("x"), new Var("y")),
                        new Binary("*", new Var("total"), new Lit(2))),
                new Let("limit", new Lit(20), new Binary("-", new Var("limit"), new Var("y"))),
                new Binary("/", new Var("x"), new Lit(0)),
                new Binary("%", new Binary("+", new Var("x"), new Lit(8)), new Lit(3)));
        System.out.println("expression types: Lit, Binary, Let");
        int index = 1;
        for (Expr expr : expressions) {
            String printed = pretty(expr);
            System.out.printf("%d. %s%n", index++, printed);
            Expr folded = fold(expr);
            System.out.println("   folded: " + pretty(folded) + " nodes=" + countNodes(expr)
                    + "->" + countNodes(folded));
            try {
                Eval value = evaluate(expr, env);
                System.out.println("   value: " + value.value() + " in " + value.steps() + " steps");
            } catch (ArithmeticException e) {
                System.out.println("   arithmetic: " + e.getMessage());
            } catch (IllegalArgumentException e) {
                System.out.println("   error: " + e.getMessage());
            }
        }
        Expr bad = new Binary("+", new Var("missing"), new Lit(1));
        try {
            evaluate(bad, env);
        } catch (IllegalArgumentException e) {
            System.out.println("missing name test: " + e.getMessage() + " in " + pretty(bad));
        }
        Expr big = new Let("z", new Binary("*", new Lit(6), new Lit(7)),
                new Binary("+", new Var("z"), new Var("x")));
        System.out.println("big: " + pretty(big) + " = " + evaluate(big, env).value());
        System.out.println("folded big: " + pretty(fold(big)));
        System.out.println("env after lets: " + env);
    }
}
