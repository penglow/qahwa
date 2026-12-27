import java.util.function.*;

/** JLS 15.27.3: void-compatible and value-compatible lambda bodies. */
class LambdaStatements {
    interface ArrAct { void run(int[] a); }
    interface Make { Object make(); }
    interface MakeInt { int make(); }
    static class Holder {
        final String s;
        Holder(String s) { this.s = s; System.out.println("made " + s); }
    }
    public static void main(String[] args) {
        int[] cell = {1};
        ArrAct assign = a -> a[0] = 5;
        ArrAct compound = a -> a[0] += 2;
        ArrAct increment = a -> a[0]++;
        ArrAct create = a -> new Object();
        ArrAct invoke = a -> String.valueOf(a[0]);
        assign.run(cell);
        System.out.println("after assign " + cell[0]);
        compound.run(cell);
        System.out.println("after compound " + cell[0]);
        increment.run(cell);
        System.out.println("after increment " + cell[0]);
        create.run(cell);
        invoke.run(cell);
        Consumer<String> builder = s -> new StringBuilder(s);
        Consumer<String> holder = s -> new Holder(s);
        builder.accept("abc");
        holder.accept("h1");
        Supplier<String> valueHolder = () -> new Holder("h2").s;
        System.out.println("supplied " + valueHolder.get());
        Make makeObject = () -> new Object();
        MakeInt boom = () -> { throw new IllegalStateException("nope"); };
        MakeInt boomChecked = () -> { throw new RuntimeException("also"); };
        System.out.println("object " + (makeObject.make() != null));
        Runnable empty = () -> {};
        Runnable returns = () -> { return; };
        empty.run();
        returns.run();
        try {
            boom.make();
        } catch (RuntimeException e) {
            System.out.println("caught " + e.getMessage());
        }
        try {
            boomChecked.make();
        } catch (RuntimeException e) {
            System.out.println("caught " + e.getMessage());
        }
        Function<String, String> trim = s -> s.trim();
        Consumer<String> trimVoid = s -> s.trim();
        Supplier<String> block = () -> { return "block"; };
        Supplier<String> blockExpr = () -> "expr";
        System.out.println(trim.apply(" a ") + "|" + block.get() + "|" + blockExpr.get());
        trimVoid.accept(" b ");
        TryBody tryBody = value -> {
            try {
                return value + 1;
            } catch (RuntimeException e) {
                return -1;
            }
        };
        System.out.println(tryBody.f(4));
    }
    interface TryBody { int f(int x); }
}
