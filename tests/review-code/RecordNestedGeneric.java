public class RecordNestedGeneric {
    record Pair<A, B>(A first, B second) {
        <C> Pair<A, C> withSecond(C c) {
            return new Pair<>(first, c);
        }
        Pair<B, A> swap() {
            return new Pair<>(second, first);
        }
    }

    record Tree<T>(T value, Tree<T> left, Tree<T> right) {
        int sum(java.util.function.ToIntFunction<T> f) {
            return f.applyAsInt(value)
                + (left == null ? 0 : left.sum(f))
                + (right == null ? 0 : right.sum(f));
        }
    }

    static <T> String showPair(Pair<T, Pair<T, String>> p) {
        return switch (p) {
            case Pair(var a, Pair(var b, var s)) -> a + "|" + b + "|" + s;
        };
    }

    public static void main(String[] args) {
        Pair<String, Integer> p = new Pair<>("hi", 5);
        Pair<Integer, String> sw = p.swap();
        Pair<String, Boolean> wb = p.withSecond(true);
        System.out.println(p + " | " + sw + " | " + wb);

        Pair<Integer, Pair<Integer, String>> nested = new Pair<>(1, new Pair<>(2, "ok"));
        System.out.println(showPair(nested));
        System.out.println("eq=" + nested.equals(new Pair<>(1, new Pair<>(2, "ok"))));

        Tree<Integer> t = new Tree<>(10, new Tree<>(3, null, null), new Tree<>(7, new Tree<>(1, null, null), null));
        System.out.println("sum=" + t.sum(x -> x));
        System.out.println("ts=" + t);
        if (t instanceof Tree(Integer v, Tree(Integer lv, var ll, var lr), var r)) {
            System.out.println("pat=" + v + "," + lv + "," + ll + "," + lr + "," + (r != null));
        }
    }
}
