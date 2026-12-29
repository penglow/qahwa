package java.util;

public class IllegalFormatFlagsException extends IllegalFormatException {
    private String flags;

    public IllegalFormatFlagsException(String f) {
        flags = f;
    }

    public String getFlags() {
        return flags;
    }

    public String getMessage() {
        return "Flags = '" + flags + "'";
    }
}
