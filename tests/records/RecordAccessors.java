// Hand-written accessors: checks, overloads, modifiers and what pattern matching calls (JLS 8.10.3).
class RecordAccessors {
    record Shifted(int x) {
        public int x() {
            return x + 10;
        }
    }

    record Named(String name) {
        public String name() {
            return name == null ? "unknown" : name.toUpperCase();
        }
    }

    record Box<T>(T value) {
        public T value() {
            return value;
        }
    }

    record Overloaded(int x) {
        public int x(int y) {
            return this.x * y;
        }

        public int x(int y, int z) {
            return this.x * y + z;
        }
    }

    record Sync(int x) { public synchronized int x() { return x * 2; } }

    record Strict(int x) { public strictfp int x() { return x; } }

    record Partial(int a, int b) { public int a() { return -a; } }

    record Half(int a, int b) { public int b() { int inner = a + b; return inner; } }

    interface Described {
        String describe();
    }

    record Pair(int a, int b) implements Described {
        public String describe() {
            return "Pair(" + a + "," + b + ")";
        }
    }

    record Throwing(int x) {
        public int x() { if (x < 0) throw new IllegalArgumentException("negative"); return x; }
    }

    record Counted(int x) {
        static int calls = 0;
        public int x() { calls++; return x; }
    }

    public static void main(String[] args) {
        Shifted s = new Shifted(5);
        System.out.println(s + " " + s.x() + " " + s.hashCode() + " " + s.equals(new Shifted(5)));
        Named n = new Named("ada");
        System.out.println(n + " " + n.name() + " " + new Named(null).name());
        Box<String> bs = new Box<>("hi");
        Box<Integer> bi = new Box<>(3);
        System.out.println(bs.value().length() + " " + bi.value());
        Overloaded o = new Overloaded(4);
        System.out.println(o.x() + " " + o.x(3) + " " + o.x(3, 2));
        System.out.println(new Sync(6).x() + " " + new Strict(7).x());
        Partial p = new Partial(2, 3);
        System.out.println(p + " " + p.a() + " " + p.b());
        Half h = new Half(2, 3);
        System.out.println(h + " " + h.a() + " " + h.b());
        Pair pair = new Pair(1, 2);
        System.out.println(pair + " " + pair.describe());
        Described d = pair;
        System.out.println(d.describe());
        try {
            System.out.println(new Throwing(-1).x());
        } catch (IllegalArgumentException e) {
            System.out.println("caught " + e.getMessage());
        }
        System.out.println(new Throwing(4).x());
        Counted c = new Counted(8);
        int total = c.x() + c.x();
        System.out.println(total + " calls=" + Counted.calls);
        Object obj = new Shifted(5);
        if (obj instanceof Shifted(int value)) {
            System.out.println("pattern sees accessor " + value);
        }
        if (obj instanceof Shifted(var value)) {
            System.out.println("var sees accessor " + value);
        }
        System.out.println(obj instanceof Shifted(int value) ? "matched " + value : "no");
        Object named = new Named("ada");
        if (named instanceof Named(String value)) {
            System.out.println("named pattern " + value);
        }
        Box<String> box = new Box<>("text");
        if (box instanceof Box(var value)) {
            System.out.println("box length " + value.length());
        }
        System.out.println(new Shifted(5).equals(new Shifted(5)) + " " + (new Shifted(5).hashCode() == 5));
        System.out.println(new Named("ada").hashCode() == "ada".hashCode());
    }
}
