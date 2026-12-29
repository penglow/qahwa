package java.util;

public class IllegalFormatPrecisionException extends IllegalFormatException {
    private int p;

    public IllegalFormatPrecisionException(int p) {
        this.p = p;
    }

    public int getPrecision() {
        return p;
    }

    public String getMessage() {
        return Text.of(p);
    }
}
