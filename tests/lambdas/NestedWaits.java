import java.util.*;
import java.util.function.*;

/** Lambdas in one call, of which one gives what another one needs. */
class NestedWaits {
    static <T, R> R let(T t, Function<T, R> f) {
        return f.apply(t);
    }

    static <T> List<T> filter(List<T> l, Predicate<T> p) {
        List<T> all = new ArrayList<>();
        for (T t : l) if (p.test(t)) all.add(t);
        return all;
    }

    static <T> T first(List<? extends T> l, Supplier<T> s) {
        return l.isEmpty() ? s.get() : l.get(0);
    }

    public static void main(String[] args) {
        List<String> l = new ArrayList<>(List.of("bbb", "a", "cc"));
        l.sort(Comparator.comparing(s -> let(s, x -> x.length()), (p, q) -> p - q));
        System.out.println(l);
        l.sort(Comparator.comparing(s -> let(s, x -> let(x, y -> -y.length())), (p, q) -> p - q));
        System.out.println(l);
        System.out.println(first(filter(new ArrayList<>(), x -> true), () -> let(" a", v -> v)).trim());
        System.out.println(first(filter(l, x -> x.length() < 3), () -> let(" a", v -> v)).trim());
    }
}
