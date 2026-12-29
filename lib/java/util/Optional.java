package java.util;

public final class Optional<T> {
    private static final Optional<?> EMPTY = new Optional<Object>(null);
    private final T value;

    private Optional(T value) {
        this.value = value;
    }

    public static <T> Optional<T> empty() {
        return (Optional<T>) EMPTY;
    }

    public static <T> Optional<T> of(T value) {
        return new Optional<T>(Objects.requireNonNull(value)); //@113
    }

    public static <T> Optional<T> ofNullable(T value) {
        return value == null ? empty() : new Optional<T>(value);
    }

    public T get() {
        if (value == null) throw new NoSuchElementException("No value present"); //@143
        return value;
    }

    public boolean isPresent() {
        return value != null;
    }

    public boolean isEmpty() {
        return value == null;
    }

    public void ifPresent(Consumer<? super T> action) {
        if (value != null) action.accept(value); //@178
    }

    public void ifPresentOrElse(Consumer<? super T> action, Runnable emptyAction) {
        if (value != null) action.accept(value); //@196
        else emptyAction.run(); //@198
    }

    public Optional<T> filter(Predicate<? super T> predicate) {
        Objects.requireNonNull(predicate); //@214
        if (value == null) return this;
        return predicate.test(value) ? this : empty(); //@218
    }

    public <U> Optional<U> map(Function<? super T, ? extends U> mapper) {
        Objects.requireNonNull(mapper); //@256
        if (value == null) return empty();
        return Optional.ofNullable(mapper.apply(value)); //@260
    }

    public <U> Optional<U> flatMap(Function<? super T, ? extends Optional<? extends U>> mapper) {
        Objects.requireNonNull(mapper); //@284
        if (value == null) return empty();
        return (Optional<U>) Objects.requireNonNull(mapper.apply(value)); //@290
    }

    public Optional<T> or(Supplier<? extends Optional<? extends T>> supplier) {
        Objects.requireNonNull(supplier); //@308
        if (value != null) return this;
        return (Optional<T>) Objects.requireNonNull(supplier.get()); //@314
    }

    public Stream<T> stream() {
        return Stream.ofNullable(value);
    }

    public T orElse(T other) {
        return value != null ? value : other;
    }

    public T orElseGet(Supplier<? extends T> supplier) {
        return value != null ? value : supplier.get(); //@364
    }

    public T orElseThrow() {
        if (value != null) return value;
        throw new NoSuchElementException("No value present"); //@377
    }

    public <X extends Throwable> T orElseThrow(Supplier<? extends X> exceptionSupplier) throws X {
        if (value != null) return value;
        throw exceptionSupplier.get(); //@403
    }

    public boolean equals(Object obj) {
        if (this == obj) return true;
        if (!(obj instanceof Optional)) return false;
        Optional<?> other = (Optional<?>) obj;
        return Objects.equals(value, other.value);
    }

    public int hashCode() {
        return Objects.hashCode(value);
    }

    public String toString() {
        return value != null ? "Optional[" + value + "]" : "Optional.empty";
    }
}
