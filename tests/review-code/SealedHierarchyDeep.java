public class SealedHierarchyDeep {
    sealed interface Animal permits Mammal, Bird {}
    abstract sealed static class Mammal implements Animal permits Dog, Cat, WildMammal {}
    static final class Dog extends Mammal { String bark() { return "woof"; } }
    static final class Cat extends Mammal { String meow() { return "meow"; } }
    static non-sealed class WildMammal extends Mammal {}
    static class Wolf extends WildMammal {}
    sealed interface Bird extends Animal permits Sparrow, Penguin {}
    record Sparrow(int speed) implements Bird {}
    static final class Penguin implements Bird {}

    static String speak(Animal a) {
        return switch (a) {
            case Dog d -> d.bark();
            case Cat c -> c.meow();
            case Wolf w -> "howl";
            case WildMammal wm -> "wild";
            case Sparrow(int sp) -> "chirp:" + sp;
            case Penguin p -> "honk";
        };
    }

    static String speakMammal(Mammal m) {
        return switch (m) {
            case Dog d -> "D";
            case Cat c -> "C";
            case WildMammal wm -> "W";
        };
    }

    static String speakBird(Bird b) {
        return switch (b) {
            case Sparrow(var s) -> "S:" + s;
            case Penguin p -> "P";
        };
    }

    public static void main(String[] args) {
        Animal[] animals = { new Dog(), new Cat(), new WildMammal(), new Wolf(), new Sparrow(12), new Penguin() };
        for (Animal a : animals) {
            System.out.println(a.getClass().getSimpleName() + ": " + speak(a));
            if (a instanceof Mammal m) System.out.println("  mammal=" + speakMammal(m));
            if (a instanceof Bird b) System.out.println("  bird=" + speakBird(b));
        }
    }
}
