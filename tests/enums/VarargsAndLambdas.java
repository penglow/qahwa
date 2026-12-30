// Varargs constructors, lambda arguments and method references of enum members.
import java.util.function.BiFunction;
import java.util.function.Function;
import java.util.function.Supplier;

class VarargsAndLambdas {
    enum Args {
        NONE,
        ONE(1),
        TWO(1, 2),
        ARRAY(new int[] { 3, 4 }),
        NULL((int[]) null);
        final String description;
        Args() {
            description = "no arguments";
        }
        Args(int... values) {
            description = values == null ? "null array" : values.length + " values";
        }
    }

    enum OnlyVar {
        EMPTY,
        SINGLE("a"),
        DOUBLE("a", "b");
        final String joined;
        OnlyVar(String... parts) {
            joined = String.join("-", parts);
        }
    }

    enum Op {
        ADD((a, b) -> a + b),
        MULTIPLY((a, b) -> a * b),
        MAX((a, b) -> Math.max(a, b));
        final BiFunction<Integer, Integer, Integer> function;
        Op(BiFunction<Integer, Integer, Integer> function) {
            this.function = function;
        }
        int run(int a, int b) {
            return function.apply(a, b);
        }
    }

    enum Task {
        FIRST(() -> decorate("first")),
        SECOND(() -> decorate("second"));
        final Supplier<String> supplier;
        Task(Supplier<String> supplier) {
            this.supplier = supplier;
        }
        String call() {
            return supplier.get();
        }
    }

    enum Color { RED, GREEN, BLUE }

    enum Overloaded {
        X;
        static Overloaded[] values(int count) {
            Overloaded[] result = new Overloaded[count];
            for (int i = 0; i < count; i++) {
                result[i] = X;
            }
            return result;
        }
        static Overloaded valueOf(String name, int extra) {
            return X;
        }
    }

    static String decorate(String s) {
        return "[" + s + "]";
    }

    public static void main(String[] args) {
        for (Args a : Args.values()) {
            System.out.println("args " + a.name() + " " + a.description);
        }
        for (OnlyVar v : OnlyVar.values()) {
            System.out.println("only " + v.name() + " '" + v.joined + "'");
        }
        for (Op op : Op.values()) {
            System.out.println("op " + op.name() + " " + op.run(6, 4) + " " + op.run(-3, 5));
        }
        for (Task t : Task.values()) {
            System.out.println("task " + t.name() + " " + t.call());
        }
        Function<String, Color> byName = Color::valueOf;
        Supplier<Color[]> all = Color::values;
        System.out.println("method refs " + byName.apply("GREEN") + " " + all.get().length);
        System.out.println("fresh " + (all.get() == Color.values()));
        System.out.println("overload " + Overloaded.values().length + " " + Overloaded.values(3).length
                + " " + Overloaded.valueOf("X") + " " + Overloaded.valueOf("anything", 2));
        System.out.println("task fresh lambda calls " + Task.FIRST.call() + " " + Task.SECOND.call());
    }
}
