package java.util.stream;

// A stream of `long`. The methods are in LongStream.
final class Longs extends Pipe<Long, LongStream> implements LongStream {
    Longs(Source source) {
        super(source);
    }
    Longs(Object before, Sink step, int lost, int won) {
        super((Pipe<?, ?>) before, step, lost, won);
    }
    void send(Object x, Sink to) {
        to.accept(((Long) x).longValue());
    }
    public PrimitiveIterator.OfLong iterator() {
        return new Boxes(super.iterator());
    }
    static class Boxes implements PrimitiveIterator.OfLong {
        final Iterator<Long> all;

        Boxes(Iterator<Long> all) {
            this.all = all;
        }
        public boolean hasNext() {
            return all.hasNext();
        }
        public long nextLong() {
            return all.next().longValue();
        }
    }
}
