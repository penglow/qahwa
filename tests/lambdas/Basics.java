import java.util.function.IntUnaryOperator;

/** JLS 15.27: the forms of lambda parameters and bodies. */
class Basics {
    interface None { String get(); }
    interface One { int apply(int x); }
    interface Two { String join(String a, int b); }
    interface Act { void run(String s); }
    interface ArrAct { void run(int[] a); }
    interface Box { int get(); }
    int field = 100;

    int withField() {
        int y = 3;
        IntUnaryOperator f = x -> x + y + this.field;
        return f.applyAsInt(1);
    }

    public static void main(String[] args) {
        None none = () -> "zero";
        None noneBlock = () -> { return "zero block"; };
        System.out.println(none.get() + " / " + noneBlock.get());
        One sq = (int x) -> x * x;
        One inc = x -> x + 1;
        One block = x -> { int y = x * 2; return y + 1; };
        One varOne = (var x) -> x * 3;
        One annotated = (@SuppressWarnings("unused") final int x) -> x - 1;
        System.out.println(sq.apply(5) + " " + inc.apply(5) + " " + block.apply(5)
                + " " + varOne.apply(5) + " " + annotated.apply(5));
        Two two = (String a, int b) -> a + b;
        Two finals = (final String a, @SuppressWarnings("unused") int b) -> a + ":" + b;
        Two vars = (var a, var b) -> a + "=" + b;
        Two inferred = (a, b) -> a + "#" + b;
        System.out.println(two.join("a", 1) + " " + finals.join("b", 2)
                + " " + vars.join("c", 3) + " " + inferred.join("d", 4));
        Act act = (String s) -> { System.out.println("act " + s); };
        Act expr = s -> System.out.println("expr " + s);
        Act empty = s -> {};
        Act multi = s -> {
            String t = s + s;
            System.out.println("multi " + t);
            int n = t.length();
            System.out.println("n " + n);
        };
        act.run("one");
        expr.run("two");
        empty.run("three");
        multi.run("four");
        ArrAct bump = a -> a[0]++;
        int[] cell = {4};
        bump.run(cell);
        System.out.println("cell " + cell[0]);
        Box box = () -> { return 7; };
        Box boxExpr = () -> 8;
        System.out.println(box.get() + boxExpr.get());
        var fromCast = (One) (int x) -> x - 1;
        System.out.println(fromCast.apply(10));
        System.out.println(new Basics().withField());
    }
}
