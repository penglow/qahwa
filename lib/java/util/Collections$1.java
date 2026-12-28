package java.util;

// What iterates over a `singletonList`.
class Collections$1<E> implements Iterator<E> {
    private final E e;
    private boolean more = true;

    Collections$1(E x) {
        e = x;
    }
    public boolean hasNext() {
        return more;
    }
    public E next() {
        if (!more) Fail.element(); //@5146
        more = false;
        return e;
    }
    public void remove() {
        Fail.unsupported(null); //@5149
    }
    public void forEachRemaining(Consumer<? super E> action) {
        Objects.requireNonNull(action); //@5153
        if (more) {
            more = false;
            action.accept(e); //@5156
        }
    }
}
