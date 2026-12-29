import java.util.function.Function;
import java.util.function.Supplier;

class VoidClass {
    static Void nothing(String s) {
        System.out.println(s);
        return null;
    }

    static <T> T twice(Function<String, T> f) {
        f.apply("one");
        return f.apply("two");
    }

    public static void main(String[] args) {
        Void v = twice(VoidClass::nothing);
        System.out.println(v);
        Function<Integer, Void> f = x -> {
            System.out.println(x + 1);
            return null;
        };
        System.out.println(f.apply(4));
        Supplier<Void> c = () -> nothing("call");
        System.out.println(c.get() == null);
        Object o = "text";
        System.out.println(o instanceof Void);
    }
}
