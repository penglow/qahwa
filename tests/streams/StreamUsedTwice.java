import java.util.*;
import java.util.stream.*;

/** A stream can be consumed once; failed arguments leave it usable. */
class StreamUsedTwice {
    static void run(String name, Runnable r) {
        System.out.print(name + ": ");
        try {
            r.run();
            System.out.println();
        } catch (Throwable e) {
            System.out.println(e);
        }
    }

    public static void main(String[] args) {
        run("used twice intermediate", () -> {
            Stream<Integer> s = Stream.of(1, 2, 3).map(x -> x);
            s.map(x -> x);
            s.map(x -> x);
        });
        run("terminal then terminal", () -> {
            Stream<Integer> s = Stream.of(1, 2);
            System.out.print(s.count() + " ");
            s.toList();
        });
        run("terminal then intermediate", () -> {
            Stream<Integer> s = Stream.of(1, 2);
            System.out.print(s.count() + " ");
            s.filter(x -> true);
        });
        run("count then onClose", () -> {
            Stream<Integer> s = Stream.of(1, 2);
            s.count();
            s.onClose(() -> { });
        });
        run("count then unordered", () -> {
            Stream<Integer> s = Stream.of(1, 2);
            s.count();
            s.unordered();
            System.out.print("allowed");
        });
        run("iterator twice", () -> {
            Stream<Integer> s = Stream.of(1, 2);
            s.iterator();
            s.iterator();
        });
        run("concat used stream", () -> {
            Stream<Integer> s = Stream.of(1);
            Stream.concat(s, s);
        });
        run("close then use", () -> {
            Stream<Integer> s = Stream.of(1);
            s.close();
            s.count();
        });
        run("sequential after terminal", () -> {
            Stream<Integer> s = Stream.of(1);
            System.out.print(s.count() + " ");
            s.sequential();
            s.parallel();
            System.out.print(s.isParallel());
        });
        run("isParallel after terminal", () -> {
            Stream<Integer> s = Stream.of(1);
            s.count();
            System.out.print(s.isParallel());
        });

        run("map null stays usable", () -> {
            Stream<Integer> s = Stream.of(1);
            try {
                s.map(null);
            } catch (NullPointerException e) {
                System.out.print(e + " ");
            }
            System.out.print(s.count());
        });
        run("limit negative stays usable", () -> {
            Stream<Integer> s = Stream.of(1);
            try {
                s.limit(-1);
            } catch (IllegalArgumentException e) {
                System.out.print(e + " ");
            }
            System.out.print(s.count());
        });
        run("skip negative stays usable", () -> {
            Stream<Integer> s = Stream.of(1);
            try {
                s.skip(-2);
            } catch (IllegalArgumentException e) {
                System.out.print(e + " ");
            }
            System.out.print(s.toList());
        });
    }
}
