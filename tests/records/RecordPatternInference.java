// Type inference for generic record patterns (JLS 18.5.5, 14.30.1).
class RecordPatternInference {
    record Box<T>(T value) { }
    record Num<T extends Number>(T value) { }
    record Pair<A, B>(A first, B second) { }
    record Leaf(String name) { }

    static int lengthOfBox(Box<String> b) {
        if (b instanceof Box(var s)) return s == null ? -2 : s.length();
        return -1;
    }

    static String fromObject(Object o) {
        if (o instanceof Box(var s)) return "object box " + s;
        return "no box";
    }

    static String fromWild(Box<?> b) {
        if (b instanceof Box(var s)) return "wild " + (s == null ? "null" : s.getClass().getSimpleName() + ":" + s);
        return "no box";
    }

    static int fromExtendsNumber(Box<? extends Number> b) {
        if (b instanceof Box(var n)) return n.intValue();
        return -1;
    }

    static Object fromSuperInteger(Box<? super Integer> b) {
        if (b instanceof Box(var n)) return n;
        return "none";
    }

    static String fromRaw(Box b) {
        if (b instanceof Box(var s)) return "raw " + s;
        return "none";
    }

    static int boundedFromObject(Object o) {
        if (o instanceof Num(var n)) return n.intValue();
        return -1;
    }

    static int boundedWild(Num<?> n) {
        if (n instanceof Num(var value)) return value.intValue();
        return -1;
    }

    static <X extends Box<String>> int typeVariable(X x) {
        if (x instanceof Box(var s)) return s.length();
        return -1;
    }

    static int nested(Box<Box<String>> b) {
        if (b instanceof Box(Box(var s))) return s.length();
        return -1;
    }

    static int pair(Pair<Leaf, String> p) {
        if (p instanceof Pair(Leaf(String name), var text)) return name.length() + text.length();
        return -1;
    }

    static int arrayComponent(Box<String[]> b) {
        if (b instanceof Box(var data)) return data.length;
        return -1;
    }

    public static void main(String[] args) {
        Box<String> bs = new Box<>("hello");
        Box<Integer> bi = new Box<>(12);
        System.out.println(lengthOfBox(bs));
        System.out.println(lengthOfBox(new Box<String>(null)));
        System.out.println(fromObject(bs));
        System.out.println(fromObject("text"));
        System.out.println(fromWild(bs));
        System.out.println(fromWild(new Box<>(null)));
        System.out.println(fromExtendsNumber(new Box<>(Integer.valueOf(7))));
        System.out.println(fromExtendsNumber(new Box<>(3.9)));
        System.out.println(fromSuperInteger(new Box<Number>(Integer.valueOf(9))));
        System.out.println(fromSuperInteger(new Box<Object>("text")));
        System.out.println(fromRaw(bs));
        System.out.println(fromRaw(new Box<>(null)));
        Num<Integer> ni = new Num<>(5);
        Num<Double> nd = new Num<>(2.5);
        System.out.println(boundedFromObject(ni));
        System.out.println(boundedFromObject("none"));
        System.out.println(boundedWild(ni));
        System.out.println(boundedWild(nd));
        System.out.println(typeVariable(new Box<String>("abcd")));
        System.out.println(nested(new Box<>(new Box<>("inner"))));
        System.out.println(pair(new Pair<>(new Leaf("abc"), "de")));
        System.out.println(arrayComponent(new Box<>(new String[] { "a", "b", "c" })));
        System.out.println(bs instanceof Box<String>(var s) ? s : "no");
        System.out.println(bs instanceof Box<String>(String s) ? s.length() : -1);
        Object raw = new Box<>("rawtext");
        System.out.println(raw instanceof Box(var s) ? s : "no");
        System.out.println(bi instanceof Box(var n) ? n + 1 : -1);
    }
}
