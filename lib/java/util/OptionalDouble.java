package java.util;

public final class OptionalDouble {
    private static final OptionalDouble EMPTY = new OptionalDouble();
    private final boolean isPresent;
    private final double value;

    private OptionalDouble() {
        isPresent = false;
        value = 0.0;
    }

    private OptionalDouble(double value) {
        isPresent = true;
        this.value = value;
    }

    public static OptionalDouble empty() { return EMPTY; }
    public static OptionalDouble of(double value) { return new OptionalDouble(value); }
    public double getAsDouble() { if (!isPresent) throw new NoSuchElementException("No value present"); return value; } //@130
    public boolean isPresent() { return isPresent; }
    public boolean isEmpty() { return !isPresent; }
    public void ifPresent(DoubleConsumer action) { if (isPresent) action.accept(value); } //@165
    public void ifPresentOrElse(DoubleConsumer action, Runnable emptyAction) {
        if (isPresent) action.accept(value); //@183
        else emptyAction.run(); //@185
    }
    public double orElse(double other) { return isPresent ? value : other; }
    public double orElseGet(DoubleSupplier supplier) { return isPresent ? value : supplier.getAsDouble(); } //@235
    public double orElseThrow() { if (!isPresent) throw new NoSuchElementException("No value present"); return value; } //@248
    public <X extends Throwable> double orElseThrow(Supplier<? extends X> exceptionSupplier) throws X { if (isPresent) return value; throw exceptionSupplier.get(); } //@274
    public DoubleStream stream() { return isPresent ? DoubleStream.of(value) : DoubleStream.empty(); }
    public boolean equals(Object obj) {
        if (this == obj) return true;
        if (!(obj instanceof OptionalDouble)) return false;
        OptionalDouble other = (OptionalDouble) obj;
        return isPresent == other.isPresent && (!isPresent || Double.compare(value, other.value) == 0);
    }
    public int hashCode() { return isPresent ? Double.hashCode(value) : 0; }
    public String toString() { return isPresent ? "OptionalDouble[" + value + "]" : "OptionalDouble.empty"; }
}
