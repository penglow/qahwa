// `instanceof` and casts with classes, interfaces, arrays and null (JLS 15.20.2, 15.16).
class CastsAndTypeTests {
    interface Walks { }
    interface Swims { }
    static class Animal { }
    static class Dog extends Animal implements Walks { }
    static class Duck extends Animal implements Walks, Swims { }
    static class Rock { }

    static void test(Object o) {
        System.out.println((o instanceof Animal) + " " + (o instanceof Dog) + " " + (o instanceof Walks) + " " + (o instanceof Swims)
            + " " + (o instanceof Object) + " " + (o instanceof String) + " " + (o instanceof Object[]) + " " + (o instanceof Animal[])
            + " " + (o instanceof Walks[]) + " " + (o instanceof int[]) + " " + (o instanceof int[][]));
    }

    public static void main(String[] args) {
        test(new Animal());
        test(new Dog());
        test(new Duck());
        test(new Rock());
        test("text");
        test(null);
        test(new Object[0]);
        test(new Animal[0]);
        test(new Dog[0]);
        test(new Dog[0][0]);
        test(new int[0]);
        test(new int[0][0]);
        Object o = new Duck();
        Swims s = (Swims) o;
        Animal a = (Animal) s;
        Duck d = (Duck) a;
        System.out.println(d == o && a == s);
        System.out.println((String) null);
    }
}
