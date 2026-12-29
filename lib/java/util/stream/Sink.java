package java.util.stream;

// One step of a stream. It gets the elements one at a time and gives what it makes of them to the next step.
// Each step has only the `accept` for the elements that can come.
abstract class Sink implements Consumer<Object>, IntConsumer, LongConsumer, DoubleConsumer {
    Sink down;
    // Can some step or the end of the chain have enough before the source is empty?
    boolean shorts;

    // Before the first element, with the number of elements or -1.
    void begin(long n) {
        down.begin(n);
    }
    void end() {
        down.end();
    }
    // Is it of no use to send more?
    boolean cancelled() {
        return down.cancelled();
    }
    // How many elements come out if `n` go in, for steps that keep the size known.
    long count(long n) {
        return n;
    }
    public void accept(Object x) {
        down.accept(x);
    }
    public void accept(int x) {
        down.accept(x);
    }
    public void accept(long x) {
        down.accept(x);
    }
    public void accept(double x) {
        down.accept(x);
    }
}
