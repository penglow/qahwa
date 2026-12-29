package java.util.stream;

// A stream of `int`. The methods are in IntStream.
final class Ints extends Pipe<Integer, IntStream> implements IntStream {
    Ints(Source source) {
        super(source);
    }
    Ints(Object before, Sink step, int lost, int won) {
        super((Pipe<?, ?>) before, step, lost, won);
    }
    void send(Object x, Sink to) {
        to.accept(((Integer) x).intValue());
    }
    public PrimitiveIterator.OfInt iterator() {
        return new Boxes(super.iterator());
    }
    static class Boxes implements PrimitiveIterator.OfInt {
        final Iterator<Integer> all;

        Boxes(Iterator<Integer> all) {
            this.all = all;
        }
        public boolean hasNext() {
            return all.hasNext();
        }
        public int nextInt() {
            return all.next().intValue();
        }
    }
}
