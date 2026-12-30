// Generic records: type parameters, bounds, wildcards, nesting and equality across type arguments (JLS 8.10).
class RecordGenerics {
    record Box<T>(T value) { }

    record Pair<A, B>(A first, B second) { }

    record Bounded<T extends Comparable<T>>(T value) {
        boolean biggerThan(T other) {
            return value.compareTo(other) > 0;
        }
    }

    record Holder<T>(Box<T> box, T[] items, int count) { }

    record Empty() { }

    static <T> Box<T> boxOf(T value) {
        return new Box<>(value);
    }

    static <T> T firstOf(Box<T> box) {
        return box.value();
    }

    static <T extends Comparable<T>> T largest(T a, T b) {
        return a.compareTo(b) >= 0 ? a : b;
    }

    public static void main(String[] args) {
        Box<String> s = new Box<>("text");
        Box<Integer> i = new Box<>(42);
        Box<Object> o = new Box<>("text");
        Box<Empty> e = new Box<>(new Empty());
        System.out.println(s + " " + i + " " + o + " " + e);
        System.out.println(s.value().length() + " " + (i.value() + 1));
        System.out.println(s.equals(new Box<>("text")));
        System.out.println(s.equals(o));
        System.out.println(s.equals(i));
        System.out.println(s.hashCode() == new Box<>("text").hashCode());
        System.out.println(s.hashCode() == new Box<>("other").hashCode());
        Pair<String, Integer> p1 = new Pair<>("a", 1);
        Pair<String, Integer> p2 = new Pair<>("a", 1);
        Pair<Integer, String> p3 = new Pair<>(1, "a");
        System.out.println(p1 + " " + p2 + " " + p3);
        System.out.println(p1.equals(p2) + " " + p1.equals(p3));
        System.out.println(p1.hashCode() + " " + p2.hashCode() + " " + p3.hashCode());
        Bounded<Integer> b1 = new Bounded<>(10);
        Bounded<Integer> b2 = new Bounded<>(3);
        System.out.println(b1 + " bigger " + b1.biggerThan(b2.value()));
        System.out.println(b2.biggerThan(b1.value()));
        System.out.println(b1.equals(new Bounded<>(10)) + " " + b1.hashCode());
        Bounded<String> bs = new Bounded<>("pear");
        System.out.println(bs.biggerThan("apple") + " " + (bs.value().compareTo("zebra") < 0));
        Box<Box<String>> nested = new Box<>(new Box<>("inside"));
        System.out.println(nested + " " + nested.value().value().toUpperCase());
        String[] words = { "a", "b" };
        Holder<String> h = new Holder<>(s, words, 2);
        System.out.println(h.box().value() + " " + h.items().length + " " + h.count());
        System.out.println(h.equals(new Holder<>(s, words, 2)));
        System.out.println(h.box() == s);
        System.out.println(h.items().length + " " + h.items()[1]);
        Box<? extends Number> wild = new Box<>(Integer.valueOf(5));
        Number n = wild.value();
        System.out.println(n.intValue());
        Box<? super Integer> sink = new Box<Object>(Integer.valueOf(7));
        System.out.println(sink.value());
        System.out.println(boxOf("made").value() + " " + firstOf(i));
        System.out.println(largest("a", "b") + " " + largest(3, 9));
        Box raw = s;
        System.out.println(raw.value());
        Object erased = i;
        if (erased instanceof Box<?> caught) {
            System.out.println(caught.value());
        }
    }
}
