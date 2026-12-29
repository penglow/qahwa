package java.util.stream;

// A stream from which the elements are taken one by one. One element of the source goes through all steps, and
// what comes out waits here. Numbers wait in boxes.
class Pull extends Sink implements Iterator<Object> {
    private final Pipe<?, ?> stream;
    private final boolean snapshot;
    private Sink first;
    private Object[] waiting = new Object[1];
    private int from, to;
    private boolean finished;
    // What next() will give.
    private Object ready;
    private boolean has;

    // The stream is marked as used. Its source is looked at when the first element is asked for.
    Pull(Pipe<?, ?> stream, boolean snapshot) {
        this.snapshot = snapshot;
        this.stream = stream;
    }
    void begin(long n) { }
    void end() { }
    boolean cancelled() {
        return false;
    }
    public void accept(Object x) {
        if (to == waiting.length) waiting = Copy.part(waiting, 0, to, to * 2);
        waiting[to++] = x;
    }
    public void accept(int x) {
        accept(Integer.valueOf(x));
    }
    public void accept(long x) {
        accept(Long.valueOf(x));
    }
    public void accept(double x) {
        accept(Double.valueOf(x));
    }

    private boolean more() {
        if (first == null) {
            if (snapshot && !(stream.source instanceof StreamSupport.FromSpliterator)) stream.source.snapshot();
            first = stream.link(this, true);
            if (first != this) stream.start(first);
        }
        while (from == to) {
            if (finished) return false;
            from = to = 0;
            if (first.cancelled() || !stream.source.one(first)) {
                finished = true;
                first.end();
            }
        }
        return true;
    }
    private Object take() {
        Object x = waiting[from];
        waiting[from++] = null;
        return x;
    }
    // Sends one element on.
    boolean one(Sink s) {
        if (stream.first == null) return stream.source.one(s);
        if (!more()) return false;
        stream.send(take(), s);
        return true;
    }
    public boolean hasNext() {
        if (!has && more()) {
            ready = take();
            has = true;
        }
        return has;
    }
    public Object next() {
        if (!has && !hasNext()) throw new NoSuchElementException();
        has = false;
        Object x = ready;
        ready = null;
        return x;
    }
}
