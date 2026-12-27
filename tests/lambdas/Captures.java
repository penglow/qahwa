import java.util.*;
import java.util.function.*;

/** JLS 15.27.2, 4.12.4: captured parameters, locals, fields and construction order. */
class Captures {
    int field = 10;
    static int staticField = 20;
    interface Get { String get(); }
    static class Base {
        final String from;
        Base(String s) { from = s; System.out.println("Base " + s); }
    }
    static class Child extends Base {
        int f = 5;
        Child(int x, String s) {
            super(make(() -> "arg " + x + " " + s + " " + staticField));
            int local = x * 2;
            Get after = () -> x + " " + local + " " + f + " " + from;
            System.out.println(after.get());
        }
        static String make(Supplier<String> p) { return p.get(); }
    }
    class Inner {
        int field = 30;
        Get show() {
            return () -> field + " " + this.field + " " + Captures.this.field + " " + staticField;
        }
    }
    static class Nested {
        String tag = "N";
        Get show() {
            int local = 1;
            return () -> tag + local + Captures.staticField + new Captures().field;
        }
    }
    interface F1 { int f(int x); }

    Get fromParam(int p) { return () -> "p" + p; }
    Get fromThis() { return () -> "f" + field + this.field; }
    Get arrayCapture() {
        int[] box = {1};
        Get g = () -> "v" + box[0];
        box[0] = 9;
        return g;
    }
    static Get allPrimitives(byte b, short s, char c, int i, long l, float f, double d, boolean z) {
        final int fin = 3;
        int eff = 4;
        return () -> "" + b + s + c + i + l + f + d + z + fin + eff;
    }
    static IntFunction<IntFunction<IntUnaryOperator>> deep() {
        return a -> {
            int b2 = a * 2;
            return b -> {
                int c2 = b2 + b;
                return c -> a + b + c2 + c;
            };
        };
    }
    static Get threeBlocks(int a) {
        int b = a * 2;
        return () -> {
            int c = b + 3;
            Get inner = () -> "a" + a + "b" + b + "c" + c;
            return inner.get() + "!";
        };
    }

    public static void main(String[] args) {
        System.out.println(new Captures().fromParam(7).get());
        System.out.println(new Captures().fromThis().get());
        System.out.println(new Captures().new Inner().show().get());
        System.out.println(new Nested().show().get());
        System.out.println(new Captures().arrayCapture().get());
        int[] count = {0};
        Runnable inc = () -> count[0]++;
        inc.run();
        inc.run();
        System.out.println("count " + count[0]);
        System.out.println(allPrimitives((byte) 1, (short) 2, 'c', 4, 5L, 6.5f, 7.25, true).get());
        int late;
        if (args.length == 0) late = 4; else late = 5;
        Get lateGet = () -> "late" + late;
        System.out.println(lateGet.get());
        List<Get> each = new ArrayList<>();
        for (String word : List.of("a", "bb", "ccc")) each.add(() -> word + word.length());
        for (Get g : each) System.out.print(g.get() + " ");
        System.out.println();
        List<Get> classic = new ArrayList<>();
        for (int i = 0; i < 3; i++) {
            int j = i * i;
            classic.add(() -> "" + j);
        }
        for (Get g : classic) System.out.print(g.get() + " ");
        System.out.println();
        System.out.println(deep().apply(1).apply(2).applyAsInt(3) + " " + threeBlocks(4).get());
        new Child(3, "s");
        Get captureArray = () -> "" + count[0];
        count[0] = 5;
        System.out.println(captureArray.get());
    }
}
