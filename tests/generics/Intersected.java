/** A value stored as its first bound is checked where another bound is used. */
class Intersected {
    static abstract class Animal { abstract String name(); }
    interface Pet { String owner(); }
    static class Dog extends Animal implements Pet { String name() { return "rex"; } public String owner() { return "ann"; } }
    static class Wolf extends Animal { String name() { return "wolf"; } }
    static <T extends Animal & Pet> String show(T t) { System.out.println(t.name()); return t.owner(); }
    @SuppressWarnings("unchecked") static <T extends Animal & Pet> T force(Animal a) { return (T) a; }
    public static void main(String[] args) {
        System.out.println(show(new Dog()));
        System.out.println(Intersected.<Dog>force(new Dog()).owner());
        Animal a = force(new Wolf());
        System.out.println(a.name());
        System.out.println(show(force(new Wolf())));
    }
}
