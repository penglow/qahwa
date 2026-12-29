package java.util.stream;

// A stream of objects. The methods are in Stream.
final class Ref<T> extends Pipe<T, Stream<T>> implements Stream<T> {
    Ref(Source source) {
        super(source);
    }
    Ref(Object before, Sink step, int lost, int won) {
        super((Pipe<?, ?>) before, step, lost, won);
    }
}
