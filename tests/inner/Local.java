/** JLS 14.3: local classes, captured variables, local classes in static methods and in blocks. */
class Local {
    static int s = 100;
    int f = 10;
    int run(int p) {
        int k = p * 2;
        final String t = "t";
        class Add {
            int own;
            Add(int own) { this.own = own; }
            int sum() { return own + k + p + f + s + t.length(); }
            Add next() { return new Add(own + 1); }
        }
        f++;
        class Twice extends Add {
            Twice() { super(k); }
            int sum() { return 2 * super.sum(); }
        }
        return new Add(1).next().sum() * 1000 + new Twice().next().sum() + new Twice().sum();
    }
    static String each(String[] all) {
        String out = "";
        for (String x : all) {
            class Show { String show() { return x + all.length; } }
            Show w = new Show();
            out += w.show();
        }
        for (int i = 0; i < 2; i++) {
            int j = i;
            class Show { int show() { return j * j; } }
            out += new Show().show();
        }
        return out;
    }
    static int fib(int n) {
        class Fib { int of(int x) { return x < 2 ? x : new Fib().of(x - 1) + of(x - 2); } }
        return new Fib().of(n);
    }
    public static void main(String[] args) {
        System.out.println(new Local().run(3));
        System.out.println(each(new String[] {"a", "b"}) + " " + fib(10));
        abstract class Shape { abstract double area(); public String toString() { return "area " + area(); } }
        final class Square extends Shape { final double a; Square(double a) { this.a = a; } double area() { return a * a; } }
        Shape q = new Square(1.5);
        System.out.println(q + " " + q.getClass().getName() + " " + q.getClass().getSimpleName());
        class Gen<T> { T v; Gen(T v) { this.v = v; } <U> Gen<U> to(U u) { return new Gen<>(u); } }
        System.out.println(new Gen<>("x").to(5).v + 1);
        class Counter { static int c; int id = ++c; }
        new Counter();
        System.out.println(new Counter().id + Counter.c);
    }
}
