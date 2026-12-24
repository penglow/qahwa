// Uses: interfaces, default method, static method
public class AnimalInterface {
    interface Animal {
        String sound();
        String name();
        default String speak() { return name() + " says " + sound(); }
        static int count(Animal[] a) { return a.length; }
    }
    static class Dog implements Animal {
        public String sound() { return "Woof"; }
        public String name() { return "Rex"; }
    }
    static class Cat implements Animal {
        public String sound() { return "Meow"; }
        public String name() { return "Tom"; }
        public String speak() { return "(purr) " + Animal.super.speak(); }
    }
    public static void main(String[] args) {
        Animal[] zoo = { new Dog(), new Cat(), new Dog() };
        for (Animal a : zoo) {
            System.out.println(a.speak());
        }
        System.out.println("count: " + Animal.count(zoo));
    }
}
