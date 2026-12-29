package java.util;

public final class OptionalLong {
    private static final OptionalLong EMPTY = new OptionalLong();
    private final boolean isPresent;
    private final long value;

    private OptionalLong() {
        isPresent = false;
        value = 0L;
    }

    private OptionalLong(long value) {
        isPresent = true;
        this.value = value;
    }

    public static OptionalLong empty() { return EMPTY; }
    public static OptionalLong of(long value) { return new OptionalLong(value); }
    public long getAsLong() { if (!isPresent) throw new NoSuchElementException("No value present"); return value; } //@130
    public boolean isPresent() { return isPresent; }
    public boolean isEmpty() { return !isPresent; }
    public void ifPresent(LongConsumer action) { if (isPresent) action.accept(value); } //@165
    public void ifPresentOrElse(LongConsumer action, Runnable emptyAction) {
        if (isPresent) action.accept(value); //@183
        else emptyAction.run(); //@185
    }
    public long orElse(long other) { return isPresent ? value : other; }
    public long orElseGet(LongSupplier supplier) { return isPresent ? value : supplier.getAsLong(); } //@234
    public long orElseThrow() { if (!isPresent) throw new NoSuchElementException("No value present"); return value; } //@247
    public <X extends Throwable> long orElseThrow(Supplier<? extends X> exceptionSupplier) throws X { if (isPresent) return value; throw exceptionSupplier.get(); } //@273
    public LongStream stream() { return isPresent ? LongStream.of(value) : LongStream.empty(); }
    public boolean equals(Object obj) {
        if (this == obj) return true;
        if (!(obj instanceof OptionalLong)) return false;
        OptionalLong other = (OptionalLong) obj;
        return isPresent == other.isPresent && (!isPresent || value == other.value);
    }
    public int hashCode() { return isPresent ? Long.hashCode(value) : 0; }
    public String toString() { return isPresent ? "OptionalLong[" + value + "]" : "OptionalLong.empty"; }
}
