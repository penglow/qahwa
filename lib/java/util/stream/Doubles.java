package java.util.stream;

// A stream of `double`. The methods are in DoubleStream.
final class Doubles extends Pipe<Double, DoubleStream> implements DoubleStream {
    Doubles(Source source) {
        super(source);
    }
    Doubles(Object before, Sink step, int lost, int won) {
        super((Pipe<?, ?>) before, step, lost, won);
    }
    void send(Object x, Sink to) {
        to.accept(((Double) x).doubleValue());
    }
    public PrimitiveIterator.OfDouble iterator() {
        return new Boxes(super.iterator());
    }
    static class Boxes implements PrimitiveIterator.OfDouble {
        final Iterator<Double> all;

        Boxes(Iterator<Double> all) {
            this.all = all;
        }
        public boolean hasNext() {
            return all.hasNext();
        }
        public double nextDouble() {
            return all.next().doubleValue();
        }
    }
}
