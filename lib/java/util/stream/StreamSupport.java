package java.util.stream;

public final class StreamSupport {
    private StreamSupport() { }

    public static <T> Stream<T> stream(Spliterator<T> spliterator, boolean parallel) {
        Objects.requireNonNull(spliterator);
        return new Ref<T>(new FromSpliterator<T>(spliterator, parallel));
    }

    static class FromSpliterator<T> extends Source {
        final Spliterator<T> spliterator;
        boolean asked;

        FromSpliterator(Spliterator<T> spliterator, boolean parallel) {
            this.spliterator = spliterator;
            this.parallel = parallel;
            int c = spliterator.characteristics();
            if ((c & Spliterator.DISTINCT) != 0) flags |= Pipe.DISTINCT;
            if ((c & Spliterator.SORTED) != 0 && spliterator.getComparator() == null) flags |= Pipe.SORTED;
            if ((c & Spliterator.SIZED) != 0) flags |= Pipe.SIZED;
        }
        private void ask() {
            if (!asked) {
                asked = true;
                spliterator.getExactSizeIfKnown();
            }
        }
        long size() {
            return spliterator.getExactSizeIfKnown();
        }
        boolean one(Sink to) {
            if ((flags & Pipe.SIZED) == 0 && !(to instanceof Pull)) ask();
            return spliterator.tryAdvance(to);
        }
        void all(Sink to) {
            if ((flags & Pipe.SIZED) == 0 && !(to instanceof Ends.Each)) ask();
            spliterator.forEachRemaining(to);
        }
    }
}
