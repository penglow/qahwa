package java.math;

public final class MathContext implements java.io.Serializable {
    public static final MathContext UNLIMITED = new MathContext(0, RoundingMode.HALF_UP);
    public static final MathContext DECIMAL32 = new MathContext(7, RoundingMode.HALF_EVEN);
    public static final MathContext DECIMAL64 = new MathContext(16, RoundingMode.HALF_EVEN);
    public static final MathContext DECIMAL128 = new MathContext(34, RoundingMode.HALF_EVEN);

    final int precision;
    final RoundingMode roundingMode;

    public MathContext(int setPrecision) {
        this(setPrecision, RoundingMode.HALF_UP);
    }

    public MathContext(int setPrecision, RoundingMode setRoundingMode) {
        if (setPrecision < 0) Fail.argument("Digits < 0");
        if (setRoundingMode == null) Fail.nothing("null RoundingMode");
        this.precision = setPrecision;
        this.roundingMode = setRoundingMode;
    }

    public MathContext(String val) {
        if (val == null) Fail.nothing("null String");
        int space = val.indexOf(' ');
        if (!val.startsWith("precision=") || space < 0) Fail.argument("bad string format");
        int p = 0;
        RoundingMode rm = null;
        try {
            p = Integer.parseInt(val.substring(10, space));
            String rest = val.substring(space + 1);
            if (!rest.startsWith("roundingMode=")) Fail.argument("bad string format");
            rm = RoundingMode.valueOf(rest.substring(13));
        } catch (RuntimeException e) {
            Fail.argument("bad string format");
        }
        if (p < 0) Fail.argument("Digits < 0");
        this.precision = p;
        this.roundingMode = rm;
    }

    public int getPrecision() {
        return precision;
    }

    public RoundingMode getRoundingMode() {
        return roundingMode;
    }

    public boolean equals(Object x) {
        if (!(x instanceof MathContext)) return false;
        MathContext o = (MathContext) x;
        return precision == o.precision && roundingMode == o.roundingMode;
    }

    public int hashCode() {
        return precision + roundingMode.hashCode() * 59;
    }

    public String toString() {
        return "precision=" + precision + " roundingMode=" + roundingMode.toString();
    }
}
