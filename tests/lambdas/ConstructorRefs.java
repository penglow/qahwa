import java.util.*;
import java.util.function.*;

/** JLS 15.13.1, 15.9.1: constructor references of classes, inner classes and local classes. */
class ConstructorRefs {
    static class P {
        final String s;
        P() { s = "empty"; }
        P(int x) { s = "int" + x; }
        P(String x) { s = "str" + x; }
        P(String a, int b) { s = a + ":" + b; }
        @Override public String toString() { return "P(" + s + ")"; }
    }
    static class Box<T> {
        final T v;
        Box() { v = null; }
        Box(T v) { this.v = v; System.out.println("box " + v); }
        @Override public String toString() { return "Box(" + v + ")"; }
    }
    static class Nested {
        final String s;
        Nested(String s) { this.s = s; System.out.println("Nested " + s); }
        @Override public String toString() { return "N(" + s + ")"; }
    }
    abstract static class Shape {
        final int size;
        Shape(int size) { this.size = size; }
        abstract String kind();
        @Override public String toString() { return kind() + size; }
    }
    static class Circle extends Shape {
        Circle(int r) { super(r); System.out.println("Circle " + r); }
        String kind() { return "circle"; }
    }
    static class Square extends Shape {
        Square(int r) { super(r); }
        String kind() { return "square"; }
    }
    interface ShapeMaker { Shape make(int r); }
    interface Factory { <T> List<T> make(); }
    class Inner {
        final int x;
        final ConstructorRefs owner = ConstructorRefs.this;
        Inner(int x) { this.x = x; System.out.println("Inner " + x); }
        @Override public String toString() { return "Inner(" + x + ")"; }
    }
    interface InnerMaker { Inner make(int x); }
    InnerMaker innerMaker() { return Inner::new; }
    static class Outer2 {
        final String tag;
        Outer2(String tag) { this.tag = tag; }
        interface Maker { Inner2 make(int x); }
        class Inner2 {
            final int x;
            Inner2(int x) { this.x = x; System.out.println("Inner2 " + tag + " " + x); }
            @Override public String toString() { return tag + x; }
        }
        Maker maker() { return Inner2::new; }
    }
    static IntFunction<String> localMaker(int base) {
        class Local {
            final int v;
            Local(int x) { v = base + x; System.out.println("Local " + v); }
            @Override public String toString() { return "L" + v; }
        }
        IntFunction<Local> f = Local::new;
        System.out.println(f.apply(5));
        return x -> f.apply(x).toString();
    }

    public static void main(String[] args) {
        Supplier<P> p0 = P::new;
        IntFunction<P> p1 = P::new;
        Function<String, P> p2 = P::new;
        BiFunction<String, Integer, P> p3 = P::new;
        Function<Integer, P> p4 = P::new;
        System.out.println(p0.get() + " " + p1.apply(3) + " " + p2.apply("a") + " " + p3.apply("b", 4) + " " + p4.apply(5));
        Supplier<ArrayList<String>> al1 = ArrayList::new;
        Supplier<ArrayList<String>> al2 = ArrayList<String>::new;
        ArrayList<String> l1 = al1.get();
        l1.add("x");
        ArrayList<String> l2 = al2.get();
        l2.add("y");
        System.out.println(l1 + " " + l2);
        Function<String, Box<String>> box = Box::new;
        Supplier<Box<String>> emptyBox = Box::new;
        Supplier<Box<String>> box2 = Box<String>::new;
        System.out.println(box.apply("v") + " " + emptyBox.get() + " " + box2.get());
        Function<String, Nested> nested = Nested::new;
        System.out.println(nested.apply("n"));
        ShapeMaker circles = Circle::new;
        ShapeMaker squares = Square::new;
        Shape s1 = circles.make(2);
        System.out.println(s1 + " " + squares.make(3));
        ConstructorRefs outer = new ConstructorRefs();
        ConstructorRefs other = new ConstructorRefs();
        InnerMaker im = outer.innerMaker();
        Inner in = im.make(7);
        Inner in2 = other.innerMaker().make(9);
        System.out.println(in + " " + (in.owner == outer) + " " + (in2.owner == other) + " " + (in2.owner == outer));
        Outer2 o2 = new Outer2("T");
        Outer2.Maker om = o2.maker();
        System.out.println(om.make(8));
        System.out.println(localMaker(10).apply(2));
        Supplier<List<String>> list = ArrayList::new;
        List<String> ls = list.get();
        ls.add("q");
        System.out.println(ls);
        Factory factory = ArrayList::new;
        List<String> fs = factory.make();
        fs.add("g");
        List<Integer> fi = factory.make();
        fi.add(7);
        System.out.println(fs + " " + fi);
        Supplier<CharSequence> cs = StringBuilder::new;
        System.out.println(cs.get().length());
    }
}
