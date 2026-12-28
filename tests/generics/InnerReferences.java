import java.util.function.*;

/** References to the constructors of inner classes of a generic class, and wildcards that are the bound of others. */
class InnerReferences {
    static class Outer<T> {
        T value;
        Outer(T value) { this.value = value; }
        class Inner {
            T get() { return value; }
        }
        class Two<U> {
            U u;
            T get() { return value; }
        }
        Supplier<Inner> make = Inner::new;
        Supplier<Outer<T>.Inner> same = Outer.Inner::new;
        Supplier<Two<String>> two = Two::new;
    }

    static class Pair<T, U extends T> {
        T t;
        U u;
        Pair(T t, U u) { this.t = t; this.u = u; }
    }

    static Pair<? super Integer, Integer> p = new Pair<Number, Integer>(2.5, 3);
    static Pair<? super Integer, ? extends Number> q = new Pair<Number, Double>(1, 1.5);

    public static void main(String[] args) {
        Outer<String> o = new Outer<>("deep");
        System.out.println(o.make.get().get().length() + o.same.get().get() + o.two.get().get().charAt(0));
        o.value = "changed";
        System.out.println(o.make.get().get());
        System.out.println(p.t + " " + p.u + " " + q.t + " " + q.u.intValue());
    }
}
