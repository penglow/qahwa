// JLS 4.9, 4.10.4: the members of a value whose type is an intersection come from every part.
class Members {
    interface Walks { default String walk() { return name() + " walks"; } String name(); }
    interface Swims { default String swim() { return "swims@" + depth(); } default int depth() { return 1; } }
    interface Named { default String label() { return "named"; } }
    static abstract class Base { int legs = 4; String base() { return "base" + legs; } }
    static class Duck extends Base implements Walks, Swims, Named {
        Duck() { legs = 2; }
        public String name() { return "duck"; }
        public int depth() { return 3; }
    }
    static class Dog extends Base implements Walks, Swims {
        public String name() { return "dog"; }
        public int depth() { return 2; }
    }
    static String two(Walks w, Swims s) { return w.name() + "/" + s.depth(); }
    public static void main(String[] args) {
        boolean f = args.length == 0;
        var x = f ? new Duck() : new Dog();
        System.out.println(x.walk() + " " + x.swim() + " " + x.legs + " " + x.base());
        Walks w = x;
        Swims s = x;
        System.out.println(two(x, x) + " " + w.name() + " " + s.depth());
        var y = f ? new Duck() : (Named & Walks) new Duck();
        System.out.println(y.label() + " " + y.walk());
        System.out.println((f ? new Duck() : new Dog()).getClass().getSimpleName());
    }
}
