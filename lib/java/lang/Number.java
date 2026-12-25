package java.lang;

public abstract class Number implements java.io.Serializable {
    public Number() { }
    public byte byteValue() {
        return (byte) intValue();
    }
    public abstract double doubleValue();
    public abstract float floatValue();
    public abstract int intValue();
    public abstract long longValue();
    public short shortValue() {
        return (short) intValue();
    }
}
