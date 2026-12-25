/** JLS 15.9.5: anonymous classes of classes, interfaces and generic types. */
class Anonymous {
    interface Fun<A, B> { B on(A a); default Fun<A, B> self() { return this; } }
    static abstract class Task { final int id; Task(int id) { this.id = id; } abstract int run(int x); int both() { return run(1) + run(2); } }
    static class Point { int x, y; Point(int x, int y) { this.x = x; this.y = y; } Point() { this(7, 8); } }
    int base = 1000;
    Fun<Integer, Integer> add(int k) { return new Fun<>() { public Integer on(Integer x) { return x + k + base; } }; }
    static <A, B, C> Fun<A, C> then(Fun<A, B> f, Fun<? super B, ? extends C> g) {
        return new Fun<A, C>() { public C on(A a) { return g.on(f.on(a)); } };
    }
    static Task field = new Task(4) { int run(int x) { return x * id; } };
    Task own = new Task(5) { int seen = base; int run(int x) { return seen++ + x; } };

    public static void main(String[] args) {
        int k = 3;
        Task t = new Task(k + 1) {
            int calls;
            { calls = 10; }
            int run(int x) { return ++calls * x * k + id; }
        };
        System.out.println(t.both() + " " + field.both() + " " + new Anonymous().own.both());
        System.out.println(new Anonymous().add(5).self().on(1));
        Fun<String, Integer> len = new Fun<String, Integer>() { public Integer on(String s) { return s.length(); } };
        System.out.println(then(len, new Fun<Number, String>() { public String on(Number n) { return "<" + n.intValue() + ">"; } }).on("four"));
        Point p = new Point() { int z = 9; public String toString() { return x + "," + y + "," + z; } };
        System.out.println(p);
        var more = new Object() { int hidden = 3; int twice() { return hidden * 2; } };
        more.hidden++;
        System.out.println(more.twice());
        System.out.println(new Object() { String hi() { return "hi" + k; } }.hi());
        Object plain = new Object() { };
        System.out.println(plain.getClass().getName() + "|" + plain.getClass().getSimpleName() + "|" + t.getClass().getName());
        System.out.println(new Point(1, 2) { int sum() { return x + y; } }.sum());
    }
}
