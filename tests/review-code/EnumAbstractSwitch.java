import java.util.*;

public class EnumAbstractSwitch {
    enum Op {
        ADD {
            int apply(int a, int b) { return a + b; }
        },
        SUB {
            int apply(int a, int b) { return a - b; }
        },
        MUL {
            int apply(int a, int b) { return a * b; }
        },
        DIV {
            int apply(int a, int b) { return a / b; }
        };
        abstract int apply(int a, int b);
    }

    static String describe(Op op) {
        return switch (op) {
            case ADD -> "+";
            case SUB -> "-";
            case MUL -> "*";
            case DIV -> "/";
        };
    }

    static String matchObj(Object o) {
        return switch (o) {
            case Op.ADD -> "add";
            case Op.DIV -> "div";
            case Op other -> "other:" + other.name();
            default -> "not-op";
        };
    }

    public static void main(String[] args) {
        for (Op op : Op.values()) {
            System.out.println(op.name() + "(" + describe(op) + "): " + op.apply(12, 3) + " | " + matchObj(op));
        }
        System.out.println("str: " + matchObj("x"));
        EnumSet<Op> es = EnumSet.allOf(Op.class);
        System.out.println("all=" + es);
        EnumMap<Op, String> em = new EnumMap<>(Op.class);
        for (Op op : Op.values()) em.put(op, describe(op));
        System.out.println("em=" + em);
    }
}
