import java.util.*;
import java.util.function.*;
import java.util.stream.*;

/** A program's own Spliterator and Iterable with StreamSupport. */
class OwnSpliterator {
    static String log;

    static void note(String call) {
        log += call + " ";
    }

    static String names(int c) {
        String[] names = {"DISTINCT", "SORTED", "ORDERED", "SIZED", "NONNULL", "IMMUTABLE", "CONCURRENT", "SUBSIZED"};
        int[] bits = {1, 4, 16, 64, 256, 1024, 4096, 16384};
        StringBuilder text = new StringBuilder();
        for (int i = 0; i < bits.length; i++) {
            if ((c & bits[i]) != 0) text.append(names[i]).append(' ');
        }
        return text.toString();
    }

    static class Spy implements Spliterator<String> {
        final List<String> data;
        final int characteristics;
        final long estimate;
        int at;

        Spy(List<String> data, int characteristics, long estimate) {
            this.data = data;
            this.characteristics = characteristics;
            this.estimate = estimate;
        }
        public boolean tryAdvance(Consumer<? super String> action) {
            note("tryAdvance");
            if (at >= data.size()) return false;
            action.accept(data.get(at++));
            return true;
        }
        public Spliterator<String> trySplit() {
            note("trySplit");
            return null;
        }
        public long estimateSize() {
            note("estimateSize");
            return estimate - at;
        }
        public int characteristics() {
            note("characteristics");
            return characteristics;
        }
        public void forEachRemaining(Consumer<? super String> action) {
            note("forEachRemaining");
            while (at < data.size()) action.accept(data.get(at++));
        }
        public long getExactSizeIfKnown() {
            note("getExactSizeIfKnown");
            return (characteristics & SIZED) == 0 ? -1 : estimate - at;
        }
        public Comparator<? super String> getComparator() {
            note("getComparator");
            return null;
        }
    }

    interface Op {
        Object run(Stream<String> stream);
    }

    static void run(String name, int characteristics, long estimate, Op op) {
        Spy spy = new Spy(new ArrayList<>(List.of("c", "a", "b")), characteristics, estimate);
        log = "";
        Stream<String> stream = StreamSupport.stream(spy, false);
        log += "| ";
        Object result;
        try {
            result = op.run(stream);
        } catch (RuntimeException ex) {
            result = ex.getClass().getSimpleName();
        }
        if (result instanceof Object[]) result = Arrays.toString((Object[]) result);
        System.out.println(name + ": " + log + "=> " + result);
    }

    static class Numbers implements Iterable<Integer> {
        public Iterator<Integer> iterator() {
            note("iterator");
            return new Iterator<Integer>() {
                int next = 1;
                public boolean hasNext() {
                    note("hasNext");
                    return next <= 3;
                }
                public Integer next() {
                    note("next");
                    return next++;
                }
            };
        }
    }

    public static void main(String[] args) {
        int sized = Spliterator.SIZED | Spliterator.SUBSIZED | Spliterator.ORDERED;
        int unsized = Spliterator.ORDERED;
        run("collect sized", sized, 3, s -> s.collect(Collectors.toList()));
        run("collect unsized", unsized, 3, s -> s.collect(Collectors.toList()));
        run("count sized", sized, 3, s -> s.count());
        run("count unsized", unsized, 3, s -> s.count());
        run("toArray sized", sized, 3, s -> s.toArray());
        run("toArray unsized", unsized, 3, s -> s.toArray());
        run("limit sized", sized, 3, s -> s.limit(2).toList());
        run("limit unsized", unsized, 3, s -> s.limit(2).toList());
        run("iterator sized", sized, 3, s -> {
            Iterator<String> it = s.iterator();
            return it.next() + " " + it.hasNext();
        });
        run("iterator unsized", unsized, 3, s -> {
            Iterator<String> it = s.iterator();
            return it.next() + " " + it.hasNext();
        });
        run("findFirst sized", sized, 3, s -> s.findFirst());
        run("findFirst unsized", unsized, 3, s -> s.findFirst());
        run("sorted sized", sized, 3, s -> s.sorted().toList());
        run("sorted unsized", unsized, 3, s -> s.sorted().toList());
        run("sorted flag", Spliterator.SORTED | sized, 3, s -> s.collect(Collectors.toList()));
        run("distinct flag", Spliterator.DISTINCT | sized, 3, s -> s.collect(Collectors.toList()));
        run("parallel flag", sized, 3, s -> StreamSupport.stream(new Spy(new ArrayList<>(List.of("c", "a", "b")), sized, 3), true).isParallel());

        log = "";
        Spliterator<Integer> own = new Numbers().spliterator();
        System.out.println("iterable spliterator: " + names(own.characteristics()) + " " + log + "est=" + own.estimateSize() + " " + log);
        log = "";
        List<Integer> fromOwn = StreamSupport.stream(new Numbers().spliterator(), false).map(x -> x * 2).toList();
        System.out.println("iterable stream: " + fromOwn + " calls: " + log);
        log = "";
        Spliterator<Integer> again = new Numbers().spliterator();
        System.out.println("iterable advance: " + again.tryAdvance(x -> note("accept" + x)) + " " + log);
        again.forEachRemaining(x -> note("accept" + x));
        System.out.println("iterable rest: " + log);

        System.out.println("ArrayList " + names(new ArrayList<>(List.of("a")).spliterator().characteristics()));
    }
}
