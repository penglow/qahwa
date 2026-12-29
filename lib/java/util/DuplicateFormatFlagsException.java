package java.util;

public class DuplicateFormatFlagsException extends IllegalFormatException {
    private String flags;

    public DuplicateFormatFlagsException(String f) {
        flags = f;
    }

    public String getFlags() {
        return flags;
    }

    public String getMessage() {
        return "Flags = '" + flags + "'";
    }
}
