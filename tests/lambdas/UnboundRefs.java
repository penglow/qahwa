import java.util.*;
import java.util.function.*;

/** JLS 15.13.1: unbound method references take the receiver as first parameter. */
class UnboundRefs {
    interface Named { String name(); }
    interface Greeter {
        String id();
        default String greet(String s) { return "hi " + s + " from " + id(); }
    }
    interface G2 { String g(Greeter recv, String s); }
    static class A implements Named { public String name() { return "A"; } }
    static class B extends A { @Override public String name() { return "B"; } }
    static abstract class Animal { abstract String sound(); }
    static class Dog extends Animal { String sound() { return "woof"; } }
    static class Cat extends Animal { String sound() { return "meow"; } }
    static class Box<T> {
        final T v;
        Box(T v) { this.v = v; }
        T get() { return v; }
        T orElse(T other) { return v != null ? v : other; }
    }
    static class Num {
        final int v;
        Num(int v) { this.v = v; }
        int addTo(int x, int y) { return v + x + y; }
        String describe() { return "num" + v; }
    }
    interface Three { int f(Num r, int x, int y); }
    static class GreetImpl implements Greeter {
        public String id() { return "I"; }
    }

    public static void main(String[] args) {
        Function<String, Integer> len = String::length;
        System.out.println(len.apply("abcd"));
        try {
            System.out.println(len.apply(null));
        } catch (NullPointerException e) {
            System.out.println("npe on null receiver");
        }
        Function<String, String> up = String::toUpperCase;
        System.out.println(up.apply("ab"));
        Function<Named, String> named = Named::name;
        Named a = new A();
        Named b = new B();
        System.out.println(named.apply(a) + named.apply(b));
        G2 g2 = Greeter::greet;
        Greeter gi = new GreetImpl();
        System.out.println(g2.g(gi, "you"));
        List<Animal> zoo = List.of(new Dog(), new Cat(), new Dog());
        Function<Animal, String> sound = Animal::sound;
        for (Animal an : zoo) System.out.print(sound.apply(an) + " ");
        System.out.println();
        Function<Box<String>, String> get = Box::get;
        Function<Box<Integer>, Integer> getInt = Box::get;
        System.out.println(get.apply(new Box<>("x")) + " " + getInt.apply(new Box<>(3)));
        try {
            get.apply(null);
        } catch (NullPointerException e) {
            System.out.println("npe unbound call");
        }
        Function<Box<String>, String> getExplicit = Box<String>::get;
        System.out.println(getExplicit.apply(new Box<>("y")));
        BiFunction<String, Integer, Character> at = String::charAt;
        System.out.println(at.apply("hello", 1));
        BiFunction<String, String, String> concat = String::concat;
        System.out.println(concat.apply("ab", "cd"));
        BiFunction<Box<String>, String, String> orElse = Box::orElse;
        System.out.println(orElse.apply(new Box<>(null), "fallback") + " " + orElse.apply(new Box<>("has"), "fallback"));
        Three three = Num::addTo;
        System.out.println(three.f(new Num(10), 2, 3));
        Function<Num, String> desc = Num::describe;
        System.out.println(desc.apply(new Num(7)));
        try {
            desc.apply(null);
        } catch (NullPointerException e) {
            System.out.println("npe own null");
        }
        Function<B, String> inherited = A::name;
        System.out.println(inherited.apply(new B()));
        UnaryOperator<String> op = String::trim;
        System.out.println("[" + op.apply("  t  ") + "]");
        BiFunction<String, String, Boolean> starts = String::startsWith;
        System.out.println(starts.apply("prefix", "pre") + " " + starts.apply("prefix", "x"));
    }
}
