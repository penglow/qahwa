package java.lang;

public class LinkageError extends Error {
    public LinkageError() {
    }

    public LinkageError(String s) {
        super(s);
    }

    public LinkageError(String message, Throwable cause) {
        super(message, cause);
    }
}
