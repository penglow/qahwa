import java.util.ArrayList;
import java.util.List;

public class BadEnumConstantArgs {
    enum Operation {
        ADD("+", 2),
        SUB("-", 2),
        MUL("*", 2),
        DIV("/", 2),
        NEG("-");

        final String symbol;
        final int arity;

        Operation(String symbol, int arity) {
            this.symbol = symbol;
            this.arity = arity;
        }

        boolean binary() {
            return arity == 2;
        }

        String render() {
            return symbol + " (arity " + arity + ")";
        }
    }

    record Expression(Operation op, int left, int right) {
        Expression {
            if (op == null) {
                throw new IllegalArgumentException("operation required");
            }
        }

        int apply() {
            return switch (op) {
                case ADD -> left + right;
                case SUB -> left - right;
                case MUL -> left * right;
                case DIV -> right == 0 ? 0 : left / right;
                case NEG -> -left;
            };
        }

        String render() {
            return op.binary() ? left + " " + op.symbol + " " + right : op.symbol + left;
        }
    }

    static int evaluateAll(List<Expression> expressions) {
        int sum = 0;
        for (Expression expression : expressions) {
            int value = expression.apply();
            sum += value;
            System.out.println("  " + expression.render() + " = " + value);
        }
        return sum;
    }

    public static void main(String[] args) {
        List<Expression> expressions = new ArrayList<>(List.of(
                new Expression(Operation.ADD, 5, 3),
                new Expression(Operation.SUB, 9, 4),
                new Expression(Operation.MUL, 6, 7),
                new Expression(Operation.DIV, 20, 5),
                new Expression(Operation.NEG, 8, 0)));
        System.out.println("operations: " + List.of(Operation.values()));
        for (Operation operation : Operation.values()) {
            System.out.println("  " + operation + " -> " + operation.render() + " binary=" + operation.binary());
        }
        System.out.println("sum of results: " + evaluateAll(expressions));
        try {
            new Expression(null, 1, 2);
        } catch (IllegalArgumentException e) {
            System.out.println("rejected: " + e.getMessage());
        }
        System.out.println("valueOf compare: " + Operation.valueOf("MUL").compareTo(Operation.ADD));
        System.out.println("division by zero: " + new Expression(Operation.DIV, 5, 0).apply());
    }
}
