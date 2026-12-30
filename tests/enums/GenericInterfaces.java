// An enum implementing generic interfaces with a different implementation per constant.
interface Transformer<T> {
    T apply(T input);
    default T twice(T input) {
        return apply(apply(input));
    }
}
interface PairMaker<X, Y> {
    String pair(X x, Y y);
}
interface NumberOp<T extends Number> {
    T combine(T a, T b);
}

class GenericInterfaces {
    enum StringOps implements Transformer<String>, PairMaker<String, Integer> {
        UPPER {
            public String apply(String s) {
                return s.toUpperCase();
            }
            public String pair(String s, Integer n) {
                return s + ":" + n;
            }
        },
        REVERSE {
            public String apply(String s) {
                return new StringBuilder(s).reverse().toString();
            }
            public String pair(String s, Integer n) {
                return n + ":" + s;
            }
        },
        REPEAT {
            public String apply(String s) {
                return s.repeat(2);
            }
            public String pair(String s, Integer n) {
                return s + "!" + n;
            }
        };
    }

    enum IntOps implements NumberOp<Integer> {
        SUM {
            public Integer combine(Integer a, Integer b) {
                return a + b;
            }
        },
        MAX {
            public Integer combine(Integer a, Integer b) {
                return Math.max(a, b);
            }
        };
    }

    static <T> T applyTwice(Transformer<T> transformer, T value) {
        return transformer.apply(transformer.apply(value));
    }

    static <T extends Transformer<String>> String useBounded(T transformer, String s) {
        return transformer.apply(s);
    }

    public static void main(String[] args) {
        for (StringOps op : StringOps.values()) {
            System.out.println(op.name() + " " + op.apply("ab") + " twice=" + op.twice("ab")
                    + " pair=" + op.pair("ab", 7));
        }
        Transformer<String> transformer = StringOps.REVERSE;
        System.out.println("interface call " + transformer.apply("java"));
        System.out.println("generic method " + applyTwice(StringOps.REPEAT, "x"));
        System.out.println("bounded " + useBounded(StringOps.UPPER, "ok"));
        for (IntOps op : IntOps.values()) {
            System.out.println(op.name() + " " + op.combine(4, 9) + " " + op.combine(10, 3));
        }
        NumberOp<Integer> numberOp = IntOps.MAX;
        System.out.println("number interface " + numberOp.combine(2, 8));
        PairMaker<String, Integer> pairMaker = StringOps.UPPER;
        System.out.println("pair interface " + pairMaker.pair("k", 5));
        System.out.println("counts " + StringOps.values().length + " " + IntOps.values().length);
        System.out.println("classes " + StringOps.UPPER.getClass().getName() + " " + IntOps.SUM.getClass().getName());
    }
}
