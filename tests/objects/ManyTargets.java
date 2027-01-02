// Calls that reach many methods, with the same and with other types of parameters and results.
import java.util.ArrayList;
import java.util.List;
import java.util.function.IntUnaryOperator;

public class ManyTargets {
    interface Named {
        default String name() {
            return "default of " + getClass().getSimpleName();
        }
        long size(int times);
        Object self();
    }
    static abstract class Shape implements Named {
        int sides() {
            return -1;
        }
        int corners() {
            return sides();
        }
        void grow(double by) {
            System.out.print("no ");
        }
        public long size(int times) {
            return (long) sides() * times;
        }
        public Shape self() {
            return this;
        }
    }
    static class Dot extends Shape {
        int sides() { return 0; }
        public String name() { return "dot"; }
    }
    static class Line extends Shape {
        int sides() { return 1; }
        int corners() { return 2; }
        void grow(double by) { System.out.print("line" + by + " "); }
    }
    static class Angle extends Line {
        int sides() { return 2; }
        public Angle self() { return new Angle(); }
        public String toString() { return "angle"; }
    }
    static class Three extends Shape {
        int sides() { return 3; }
        void grow(double by) { System.out.print("three" + by * 3 + " "); }
        public boolean equals(Object x) { return x instanceof Three; }
        public int hashCode() { return 3; }
        public String toString() { return "three"; }
    }
    static class Four extends Shape {
        int sides() { return 4; }
        public long size(int times) { return Long.MAX_VALUE / times; }
        public boolean equals(Object x) { return x instanceof Four; }
        public int hashCode() { return 4; }
        public String toString() { return "four"; }
    }
    static class Five extends Shape {
        int sides() { return 5; }
        int corners() { throw new IllegalStateException("corners of five"); }
        public String toString() { return "five"; }
    }
    static class Six extends Five {
        int sides() { return 10 / (super.sides() - 5); }
        int corners() { return 6; }
        public String toString() { return "six"; }
    }
    enum Flat implements Named {
        ONE { public long size(int times) { return times; } },
        TWO { public long size(int times) { return -times; } public String name2() { return "zwei"; } };
        public String name2() { return "eins"; }
        public Object self() { return name2(); }
    }
    record Pair(int a, long b) implements Named {
        public long size(int times) { return a * b * times; }
        public Integer self() { return a; }
    }

    static String all(Named x) {
        return x.size(3) + " " + x.self().equals(x) + " " + (x instanceof Flat f ? f.name2() : x.name());
    }
    static void corners(Shape s) {
        System.out.println(s.corners());
    }

    public static void main(String[] args) {
        Shape[] shapes = {new Dot(), new Line(), new Angle(), new Three(), new Four(), new Five(), new Six()};
        List<Named> named = new ArrayList<>(List.of(shapes));
        named.add(Flat.ONE);
        named.add(Flat.TWO);
        named.add(new Pair(2, 1L << 40));
        named.add(new Named() {
            public long size(int times) { return 7; }
            public Object self() { return "anonymous"; }
            public String name() { return "none"; }
        });
        for (Named x : named) {
            try {
                System.out.println(all(x));
            } catch (ArithmeticException e) {
                System.out.println(e.getMessage() + " " + e.getStackTrace()[0].getMethodName() + " " + e.getStackTrace()[1].getMethodName());
            }
        }
        for (Shape s : shapes) s.grow(0.5);
        System.out.println();

        IntUnaryOperator[] steps = {x -> x + 1, x -> x * 2, x -> x - 3, x -> -x, x -> x ^ 5, x -> x % 7, Math::abs, Integer::bitCount};
        int value = 1;
        for (int i = 0; i < 20_000; i++) value = steps[i % steps.length].applyAsInt(value) + i;
        System.out.println(value);
        // The same place first has one class for a long time, and then others.
        long sum = 0;
        for (int i = 0; i < 30_000; i++) sum += shapes[i < 20_000 ? 3 : i % 5].corners();
        System.out.println(sum);
        Object[] mixed = {"text", 5, 5L, 'c', new Three(), new Four(), 2.5, List.of(1), Flat.ONE, new Pair(1, 2)};
        int hash = 0;
        for (Object x : mixed) {
            if (!(x instanceof Flat)) hash = hash * 31 + x.hashCode();
            System.out.print(x + " " + x.equals(mixed[1]) + " ");
        }
        System.out.println(hash);

        for (Shape s : new Shape[] {shapes[5], null}) {
            try {
                corners(s);
            } catch (RuntimeException e) {
                System.out.println(e);
            }
        }
        corners(shapes[6]);
        corners(shapes[5]);
    }
}
