package java.util.stream;

// A stream of any kind: a source and the steps after it. Each method that adds a step makes a new stream, which
// takes the steps over, and the old one counts as used.
abstract class Pipe<T, S extends BaseStream<T, S>> implements BaseStream<T, S> {
    // What is known about the elements: their number, that they are in natural order, that all are different.
    static final int SIZED = 1, SORTED = 2, DISTINCT = 4, KNOWN = 7;
    // A step can have enough before the source is empty.
    static final int SHORT = 8;

    final Source source;
    Sink first, last;
    int flags;
    boolean used;

    Pipe(Source source) {
        this.source = source;
        flags = source.flags;
    }
    // The stream after one more step, with these flags lost and those won. A step that is null does nothing.
    Pipe(Pipe<?, ?> before, Sink step, int lost, int won) {
        before.take();
        source = before.source;
        first = before.first;
        last = before.last;
        if (step != null) {
            if (first == null) first = step;
            else last.down = step;
            last = step;
        }
        flags = before.flags & ~lost | won;
    }
    void check() {
        if (used) throw new IllegalStateException("stream has already been operated upon or closed");
    }
    // A step takes the stream over; the source is not read yet.
    void take() {
        check();
        used = true;
    }
    // A terminal operation starts.
    void use() {
        take();
        source.snapshot();
    }
    // Gives a number from its box, or an object, to a step.
    void send(Object x, Sink to) {
        to.accept(x);
    }

    // The number of elements at the end, or -1.
    long size() {
        if ((flags & SIZED) == 0) return -1;
        long n = source.size();
        for (Sink s = first; s != null; s = s.down) n = s.count(n);
        return n;
    }
    // Puts `end` behind the last step and returns the first.
    Sink link(Sink end, boolean shorts) {
        if (first == null) first = end;
        else last.down = end;
        for (Sink s = first; s != end; s = s.down) s.shorts = shorts;
        return first;
    }
    void start(Sink s) {
        s.begin((source.flags & SIZED) != 0 ? source.size() : -1);
    }
    // The same as `run` for a stream that is marked as used.
    void go(Sink end, int more) {
        boolean shorts = ((flags | more) & SHORT) != 0;
        Sink s = link(end, shorts);
        if (end instanceof Ends.Collect && source instanceof StreamSupport.FromSpliterator && (source.flags & SIZED) == 0)
            ((StreamSupport.FromSpliterator<?>) source).ask();
        start(s);
        if (shorts) {
            while (!s.cancelled() && source.one(s)) { }
        } else {
            source.all(s);
        }
        s.end();
    }
    // Runs the stream with this end.
    <E extends Sink> E run(E end, int more) {
        use();
        go(end, more);
        return end;
    }
    // Sends all elements to a step of another stream.
    void pass(Sink to, int more) {
        go(new Pass(to, more != 0), more);
    }
    private static class Pass extends Ends.End {
        boolean sent;

        Pass(Sink to, boolean shorts) {
            down = to;
            this.shorts = shorts;
        }
        boolean cancelled() {
            return sent && down.cancelled();
        }
        public void accept(Object x) {
            sent = true;
            if (!shorts || !down.cancelled()) down.accept(x);
        }
        public void accept(int x) {
            sent = true;
            if (!shorts || !down.cancelled()) down.accept(x);
        }
        public void accept(long x) {
            sent = true;
            if (!shorts || !down.cancelled()) down.accept(x);
        }
        public void accept(double x) {
            sent = true;
            if (!shorts || !down.cancelled()) down.accept(x);
        }
    }

    // forEach. The JDK looks at the function first only if there are steps.
    void each(Ends.Each end, Object action) {
        if (first != null) Objects.requireNonNull(action);
        use();
        Objects.requireNonNull(action);
        go(end, 0);
    }
    // count: runs nothing if the number is known.
    long number() {
        if ((flags & SIZED) == 0) return run(new Ends.Total(), 0).count;
        use();
        long n = size();
        if (n != -1) return n;
        Ends.Total end = new Ends.Total();
        go(end, 0);
        return end.count;
    }

    public Iterator<T> iterator() {
        take();
        return (Iterator<T>) (Object) new Pull(this, true);
    }
    // `boxed` if the compiler found that no box is needed.
    S same() {
        check();
        return (S) this;
    }
    public boolean isParallel() {
        return source.parallel;
    }
    public S sequential() {
        source.parallel = false;
        return (S) this;
    }
    public S parallel() {
        source.parallel = true;
        return (S) this;
    }
    public S unordered() {
        return (S) this;
    }
    public S onClose(Runnable closeHandler) {
        check();
        Objects.requireNonNull(closeHandler);
        Runnable before = source.closer;
        source.closer = before == null ? closeHandler : both(before, closeHandler);
        return (S) this;
    }
    static Runnable both(Runnable a, Runnable b) {
        return () -> {
            try {
                a.run();
            } catch (Throwable t) {
                try {
                    b.run();
                } catch (Throwable u) {
                    if (t != u) t.addSuppressed(u);
                }
                throw t;
            }
            b.run();
        };
    }
    public void close() {
        used = true;
        Runnable r = source.closer;
        source.closer = null;
        if (r != null) r.run();
    }
}
