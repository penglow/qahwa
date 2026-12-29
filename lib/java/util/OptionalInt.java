package java.util;

public final class OptionalInt {
    private static final OptionalInt EMPTY = new OptionalInt();
    private final boolean isPresent;
    private final int value;

    private OptionalInt() {
        isPresent = false;
        value = 0;
    }

    private OptionalInt(int value) {
        isPresent = true;
        this.value = value;
    }

    public static OptionalInt empty() { return EMPTY; }
    public static OptionalInt of(int value) { return new OptionalInt(value); }
    public int getAsInt() { if (!isPresent) throw new NoSuchElementException("No value present"); return value; } //@130
    public boolean isPresent() { return isPresent; }
    public boolean isEmpty() { return !isPresent; }
    public void ifPresent(IntConsumer action) { if (isPresent) action.accept(value); } //@165
    public void ifPresentOrElse(IntConsumer action, Runnable emptyAction) {
        if (isPresent) action.accept(value); //@183
        else emptyAction.run(); //@185
    }
    public int orElse(int other) { return isPresent ? value : other; }
    public int orElseGet(IntSupplier supplier) { return isPresent ? value : supplier.getAsInt(); } //@234
    public int orElseThrow() { if (!isPresent) throw new NoSuchElementException("No value present"); return value; } //@247
    public <X extends Throwable> int orElseThrow(Supplier<? extends X> exceptionSupplier) throws X { if (isPresent) return value; throw exceptionSupplier.get(); } //@273
    public IntStream stream() { return isPresent ? IntStream.of(value) : IntStream.empty(); }
    public boolean equals(Object obj) {
        if (this == obj) return true;
        if (!(obj instanceof OptionalInt)) return false;
        OptionalInt other = (OptionalInt) obj;
        return isPresent == other.isPresent && (!isPresent || value == other.value);
    }
    public int hashCode() { return isPresent ? value : 0; }
    public String toString() { return isPresent ? "OptionalInt[" + value + "]" : "OptionalInt.empty"; }
}
