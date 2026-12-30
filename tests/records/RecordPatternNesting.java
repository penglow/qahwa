// Nested record patterns: arbitrary depth, mixed with type patterns and match-all (JLS 14.30.1, 14.30.2).
class RecordPatternNesting {
    record Leaf(int v) { }

    record Branch(Leaf left, Leaf right) { }

    record Tree(Branch branch, String tag) { }

    record Wrapper(Object inner) { }

    record Pair(Leaf a, Leaf b) { }

    record Box<T>(T value) { }

    record Empty() { }

    static String classify(Object o) {
        if (o instanceof Tree(Branch(Leaf(int a), Leaf(int b)), String tag)) {
            return "tree " + a + "," + b + " " + tag;
        }
        if (o instanceof Tree(Branch(Leaf(var a), Leaf(var b)), _)) {
            return "tree var " + a + "," + b;
        }
        if (o instanceof Tree(Branch(_, _), var tag)) {
            return "bare " + tag;
        }
        if (o instanceof Wrapper(Leaf(int v))) {
            return "wrapped leaf " + v;
        }
        if (o instanceof Wrapper(Leaf(_))) {
            return "any leaf";
        }
        if (o instanceof Pair(Leaf(int a), Leaf(int b))) {
            return "pair " + (a + b);
        }
        if (o instanceof Empty()) {
            return "empty";
        }
        return "none";
    }

    public static void main(String[] args) {
        Object t1 = new Tree(new Branch(new Leaf(1), new Leaf(2)), "top");
        Object t2 = new Tree(new Branch(new Leaf(3), null), "broken");
        Object t3 = new Tree(null, "empty");
        Object w1 = new Wrapper(new Leaf(4));
        Object w2 = new Wrapper("string");
        Object pair = new Pair(new Leaf(5), new Leaf(6));
        Object pairNull = new Pair(new Leaf(5), null);
        Box<Box<Leaf>> boxBox = new Box<>(new Box<>(new Leaf(7)));
        System.out.println(classify(t1));
        System.out.println(classify(t2));
        System.out.println(classify(t3));
        System.out.println(classify(w1));
        System.out.println(classify(w2));
        System.out.println(classify(pair));
        System.out.println(classify(pairNull));
        System.out.println(classify(new Empty()));
        System.out.println(boxBox instanceof Box(Box(Leaf(int v))) ? v : -1);
        System.out.println(boxBox instanceof Box(Box(Leaf(var v))) ? v + 1 : -1);
        System.out.println(boxBox instanceof Box(Box(_)));
        System.out.println(t1 instanceof Tree(Branch(Leaf(int a), _), _) ? a : -1);
        System.out.println(t1 instanceof Tree(Branch(_, Leaf(int b)), String tag) ? b + tag.length() : -1);
        System.out.println(t1 instanceof Tree(Branch(Leaf(int a), Leaf(int b)), var tag) ? a + b + tag.length() : -1);
        System.out.println(w1 instanceof Wrapper(Leaf(int v)) ? v : -1);
        System.out.println(w2 instanceof Wrapper(Leaf(int v)) ? v : -1);
        System.out.println(w2 instanceof Wrapper(Object x) ? x.getClass().getSimpleName() : "none");
        System.out.println(pair instanceof Pair(Leaf(int a), Leaf(int b)) ? a * b : -1);
        System.out.println(pair instanceof Pair(Leaf(int a), _) ? a : -1);
        System.out.println(pairNull instanceof Pair(Leaf(int a), Leaf(int b)));
        System.out.println(pairNull instanceof Pair(Leaf(int a), _) ? a : -1);
        Box<Wrapper> deep = new Box<>(new Wrapper(new Pair(new Leaf(8), new Leaf(9))));
        System.out.println(deep instanceof Box(Wrapper(Pair(Leaf(int a), Leaf(int b)))) ? a + b : -1);
    }
}
