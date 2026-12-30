// A generic sealed interface with generic records and a non-generic final implementation.
sealed interface Box<T> permits One, Many, Fixed {
    T first();
    int size();
}

record One<T>(T value) implements Box<T> {
    public T first() { return value; }
    public int size() { return 1; }
}

record Many<T>(T first, T second) implements Box<T> {
    public int size() { return 2; }
}

final class Fixed implements Box<Integer> {
    private final int value;
    Fixed(int value) { this.value = value; }
    public Integer first() { return value; }
    public int size() { return 1; }
}

class GenericSealed {
    static <T> String describe(Box<T> box) {
        String shape = box instanceof One<?> ? "one" : box instanceof Many<?> ? "many" : "fixed";
        return shape + " size=" + box.size() + " first=" + box.first();
    }

    static <T extends Box<String>> String head(T box) {
        return box.first().toUpperCase();
    }

    static int sum(Box<Integer> box) {
        if (box instanceof Many<Integer> many) {
            return many.first() + many.second();
        }
        return box.first();
    }

    public static void main(String[] args) {
        Box<String> one = new One<>("alpha");
        Box<String> many = new Many<>("beta", "gamma");
        Box<Integer> fixed = new Fixed(9);
        Box<Integer> numbers = new Many<>(4, 6);
        System.out.println(describe(one));
        System.out.println(describe(many));
        System.out.println(describe(fixed));
        System.out.println(describe(numbers));
        System.out.println("head=" + head(one));
        System.out.println("head=" + head(new Many<>("x", "y")));
        System.out.println("sum fixed=" + sum(fixed));
        System.out.println("sum many=" + sum(numbers));
        Box<?> wild = many;
        System.out.println("wild first=" + wild.first() + " size=" + wild.size());
        System.out.println("wild is One=" + (wild instanceof One<?>));
        System.out.println("wild is Many=" + (wild instanceof Many<?>));
    }
}
