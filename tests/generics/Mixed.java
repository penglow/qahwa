/** JLS 4.9, 4.10.4: values whose type is a mix of several. */
class Mixed {
    interface Walks { default String walk() { return name() + " walks"; } String name(); }
    interface Swims { default String swim() { return "swims" + depth(); } default int depth() { return 1; } }
    static class Duck implements Walks, Swims { public String name() { return "duck"; } }
    static class Dog implements Walks, Swims { public String name() { return "dog"; } public int depth() { return 2; } }
    static abstract class Base { int legs = 4; }
    static class Cat extends Base implements Walks { public String name() { return "cat"; } }
    static class Cow extends Base implements Walks { public String name() { return "cow"; } }
    static <T extends Walks & Swims> String both(T t) { return t.walk() + t.swim(); }
    static <T> T one(T a, T b) { return b; }
    static String w(Walks w) { return "w" + w.name(); }
    static String s(Swims s) { return "s" + s.depth(); }

    public static void main(String[] args) {
        boolean yes = args.length == 0;
        var x = yes ? new Duck() : new Dog();
        System.out.println(x.walk() + ", " + x.swim() + ", " + w(x) + s(x));
        x = new Dog();
        System.out.println(both(x));
        System.out.println(one(new Duck(), new Dog()).swim());
        var y = one(new Cat(), new Cow());
        System.out.println(y.legs + y.walk());
        System.out.println((yes ? new Cat() : new Cow()).name());
        Object o = new Dog();
        var z = (Walks & Swims) o;
        System.out.println(z.walk() + z.depth());
        Swims plain = (Walks & Swims) o;
        System.out.println(plain.swim());
        var all = new Walks[] {new Cat(), new Duck()};
        for (var a : all) System.out.println(a.name());
        int n = one(1, 2.5).intValue();
        System.out.println(n + " " + one(1, 'c').hashCode() + " " + one(1, "s").equals("s"));
    }
}
