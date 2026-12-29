package java.util;

public class UnknownFormatConversionException extends IllegalFormatException {
    private String conversion;

    public UnknownFormatConversionException(String s) {
        conversion = s;
    }

    public String getConversion() {
        return conversion;
    }

    public String getMessage() {
        return "Conversion = '" + conversion + "'";
    }
}
