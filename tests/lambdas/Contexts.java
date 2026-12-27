/** JLS 15.27: lambdas in every expression context of the language. */
class Contexts {
    interface Op { String apply(String s); }
    static Op staticField = s -> "static field " + s;
    Op instanceField = s -> "instance field " + s;
    static Op staticInit;
    static {
        staticInit = s -> "static init " + s;
    }
    Op instanceInit;
    {
        instanceInit = s -> "instance init " + s;
    }
    static class Base {
        final String got;
        Base(Op op) { got = op.apply("base"); }
    }
    static class Sub extends Base {
        final String fromThis;
        Sub() {
            this(s -> "this arg " + s);
        }
        Sub(Op op) {
            super(op);
            fromThis = "from op " + op.apply("sub");
        }
        Sub(int x) {
            super(s -> "super direct " + x + s);
            fromThis = "x" + x;
        }
    }
    static class Holder {
        final String got;
        Holder(Op op) { got = op.apply("ctor"); }
    }
    static Op make(String prefix) {
        return s -> prefix + s;
    }
    static String useBoth(Op a, Op b) { return a.apply("1") + " " + b.apply("2"); }
    static String varargs(Op... ops) {
        StringBuilder sb = new StringBuilder();
        for (Op op : ops) sb.append(op.apply("v")).append("|");
        return sb.toString();
    }

    public static void main(String[] args) {
        Op assigned = s -> "assigned " + s;
        System.out.println(assigned.apply("x"));
        System.out.println(make("made ").apply("y"));
        Op[] arr = { s -> "arr0 " + s, s -> "arr1 " + s };
        System.out.println(arr[0].apply("a") + " " + arr[1].apply("b"));
        Op[][] grid = { { s -> "grid " + s }, { s -> "row " + s } };
        System.out.println(grid[0][0].apply("c") + " " + grid[1][0].apply("d"));
        Object obj = (Op) s -> "cast " + s;
        System.out.println(((Op) obj).apply("e"));
        System.out.println(((Op) (s -> "inline " + s)).apply("f"));
        boolean flag = args.length == 0;
        Op cond = flag ? s -> "yes " + s : s -> "no " + s;
        System.out.println(cond.apply("g"));
        System.out.println((flag ? (Op) (s -> "t " + s) : (Op) (s -> "f " + s)).apply("h"));
        System.out.println(useBoth(flag ? s -> "T" + s : s -> "F" + s, s -> "Z" + s));
        for (String k : new String[]{"a", "b", "c"}) {
            Op sw = switch (k) {
                case "a" -> s -> "sw-a " + s;
                case "b" -> { Op t = s -> "sw-b " + s; yield t; }
                default -> s -> "sw-other " + s;
            };
            System.out.println(sw.apply(k));
        }
        System.out.println(varargs(s -> "p" + s, s -> "q" + s));
        Op[] explicit = { s -> "r" + s, s -> "s" + s };
        System.out.println(varargs(explicit));
        System.out.println("empty:" + varargs());
        System.out.println(new Holder(s -> "h " + s).got);
        Contexts c = new Contexts();
        System.out.println(staticField.apply("i") + " | " + c.instanceField.apply("j")
                + " | " + staticInit.apply("k") + " | " + c.instanceInit.apply("l"));
        Sub s1 = new Sub();
        System.out.println(s1.got + " | " + s1.fromThis);
        Sub s2 = new Sub(7);
        System.out.println(s2.got + " | " + s2.fromThis);
        System.out.println(((Op) (s -> "nested " + s)).apply("m"));
    }
}
