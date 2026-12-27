import java.util.*;
import java.util.function.*;

/** A lazy list pipeline built from map, filter, limit and reduce. */
class Pipeline<T> {
    interface Cursor<A> {
        boolean hasNext();
        A next();
    }
    private final Supplier<Cursor<T>> open;
    private Pipeline(Supplier<Cursor<T>> open) { this.open = open; }

    static <T> Pipeline<T> from(List<T> list) {
        return new Pipeline<>(() -> {
            Iterator<T> it = list.iterator();
            return new Cursor<T>() {
                public boolean hasNext() { return it.hasNext(); }
                public T next() { return it.next(); }
            };
        });
    }
    <R> Pipeline<R> map(Function<? super T, ? extends R> f, String name) {
        return new Pipeline<>(() -> {
            Cursor<T> src = open.get();
            return new Cursor<R>() {
                public boolean hasNext() { return src.hasNext(); }
                public R next() {
                    T x = src.next();
                    System.out.print(name + "(" + x + ") ");
                    return f.apply(x);
                }
            };
        });
    }
    Pipeline<T> filter(Predicate<? super T> p, String name) {
        return new Pipeline<>(() -> {
            Cursor<T> src = open.get();
            return new Cursor<T>() {
                boolean ready;
                T value;
                public boolean hasNext() {
                    while (!ready && src.hasNext()) {
                        T x = src.next();
                        System.out.print(name + "(" + x + ") ");
                        if (p.test(x)) {
                            value = x;
                            ready = true;
                        }
                    }
                    return ready;
                }
                public T next() {
                    if (!hasNext()) throw new NoSuchElementException();
                    ready = false;
                    return value;
                }
            };
        });
    }
    Pipeline<T> limit(int n) {
        return new Pipeline<>(() -> {
            Cursor<T> src = open.get();
            return new Cursor<T>() {
                int left = n;
                public boolean hasNext() { return left > 0 && src.hasNext(); }
                public T next() {
                    if (!hasNext()) throw new NoSuchElementException();
                    left--;
                    return src.next();
                }
            };
        });
    }
    <R> R reduce(R init, BiFunction<R, ? super T, R> f) {
        Cursor<T> c = open.get();
        R acc = init;
        while (c.hasNext()) acc = f.apply(acc, c.next());
        return acc;
    }
    List<T> toList() {
        List<T> out = new ArrayList<>();
        Cursor<T> c = open.get();
        while (c.hasNext()) out.add(c.next());
        return out;
    }
    void forEach(Consumer<? super T> action) {
        Cursor<T> c = open.get();
        while (c.hasNext()) action.accept(c.next());
    }

    public static void main(String[] args) {
        List<Integer> nums = List.of(1, 2, 3, 4, 5, 6);
        Pipeline<Integer> base = Pipeline.from(nums);
        Pipeline<Integer> pipe = base
            .filter(n -> n % 2 == 0, "even")
            .map(n -> n * 10, "times");
        System.out.println("built");
        System.out.println("list " + pipe.toList());
        System.out.println("sum " + pipe.reduce(0, (a, b) -> a + b));
        Pipeline<Integer> limited = base.filter(n -> n > 2, "gt2").map(n -> n + 100, "add").limit(2);
        limited.forEach(v -> System.out.print("out " + v + "; "));
        System.out.println();
        int total = base.map(n -> n * n, "sq").filter(n -> n > 10, "big").reduce(0, (a, b) -> a + b);
        System.out.println("total " + total);
        List<String> words = List.of("a", "bb", "ccc", "dddd");
        String joined = Pipeline.from(words).map(s -> s.length(), "len").filter(n -> n % 2 == 0, "isEven").reduce("", (acc, n) -> acc + n);
        System.out.println("joined " + joined);
        List<Integer> none = List.of();
        Pipeline<Integer> emptyPipe = Pipeline.from(none).map(n -> n + 1, "m");
        System.out.println("empty " + emptyPipe.toList() + " " + emptyPipe.reduce(42, (a, b) -> a + b));
        try {
            Pipeline.from(nums).limit(0).forEach(v -> System.out.print("never " + v));
            Pipeline.from(nums).limit(1).limit(1).forEach(v -> System.out.print("one " + v));
            System.out.println();
            Pipeline.from(nums).map(n -> n, "id").limit(2).filter(n -> n < 0, "neg").toList();
            System.out.println("no match done");
        } catch (RuntimeException e) {
            System.out.println("caught " + e.getClass().getSimpleName());
        }
    }
}
