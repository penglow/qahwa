package java.util.stream;

final class Building<T> implements Stream.Builder<T> {
    private ArrayList<T> all = new ArrayList<T>();

    public void accept(T t) {
        if (all == null) Fail.state();
        all.add(t);
    }
    public Stream<T> build() {
        if (all == null) Fail.state();
        Stream<T> s = all.stream();
        all = null;
        return s;
    }
}
