// Exhaustiveness of switches over records and products of sealed types.
class RecordExhaustive {
    sealed interface I permits A, B, C {}
    static final class A implements I {}
    static final class B implements I {}
    static final class C implements I {}
    record Box(I item) {}
    record Pair(I left, I right) {}
    record Test<X>(Object value, X other) {}

    static String boxed(Box box) {
        return switch (box) {
            case Box(A a) -> "A";
            case Box(B b) -> "B";
            case Box(C c) -> "C";
        };
    }

    static String allPairs(Pair pair) {
        return switch (pair) {
            case Pair(A a, A b) -> "AA";
            case Pair(A a, B b) -> "AB";
            case Pair(A a, C c) -> "AC";
            case Pair(B b, A a) -> "BA";
            case Pair(B b, B c) -> "BB";
            case Pair(B b, C c) -> "BC";
            case Pair(C c, A a) -> "CA";
            case Pair(C c, B b) -> "CB";
            case Pair(C c, C d) -> "CC";
        };
    }

    static String rewritten(Pair pair) {
        return switch (pair) {
            case Pair(A a, I right) -> "left A";
            case Pair(B b, I right) -> "left B";
            case Pair(C c, I right) -> "left C";
        };
    }

    static String generic(Test<String> test) {
        return switch (test) {
            case Test<String>(Object value, String s) -> "v=" + value + " s=" + s;
        };
    }

    public static void main(String[] args) {
        I[] items = { new A(), new B(), new C() };
        for (I item : items) {
            Pair pair = new Pair(item, new A());
            System.out.println(boxed(new Box(item)) + " " + allPairs(pair) + " " + rewritten(pair));
        }
        System.out.println(generic(new Test<>(42, "text")));
        System.out.println(allPairs(new Pair(new C(), new B())));
        System.out.println(rewritten(new Pair(new B(), new C())));
    }
}
