// JLS 4.10.4, 5.1.10: lub of parameterized types, arrays and captured wildcards.
import java.util.*;
class WildcardLub {
    static class Animal { }
    static class Cat extends Animal { }
    static class Dog extends Animal { }
    static <T> List<T> make(T a, T b) { return List.of(a, b); }
    public static void main(String[] args) {
        boolean f = args.length == 0;
        var a = f ? List.of("s") : List.of(1);
        System.out.println(a.size() + " " + a.get(0).getClass().getSimpleName());
        var b = f ? new ArrayList<String>() : new ArrayList<Integer>();
        System.out.println(b.size());
        var c = f ? new ArrayList<Cat>() : new ArrayList<Dog>();
        System.out.println(c.size());
        var d = make(new Cat(), new Dog());
        System.out.println(d.get(0).getClass().getSimpleName());
        var e = f ? new Cat[] {new Cat()} : new Dog[] {new Dog()};
        e[0] = new Animal();
        System.out.println(e.getClass().getName());
        try {
            System.out.println(e[1]);
        } catch (ArrayStoreException x) {
            System.out.println("ase " + x.getMessage());
        }
        var p = f ? new String[0] : new Integer[0];
        Object[] q = p;
        System.out.println(q.length + " " + p.getClass().getName());
        var g = f ? new int[0] : new long[0];
        System.out.println(g.getClass().getName());
        var map = f ? Map.<String, Cat>of() : Map.<String, Dog>of();
        System.out.println(map.size());
        var opt = f ? Optional.of("s") : Optional.of(1);
        System.out.println(opt.get().getClass().getSimpleName());
    }
}
