package java.lang;

public class ClassNotFoundException extends ReflectiveOperationException {
    public ClassNotFoundException(String message, Throwable cause) {
        super(message, cause);
    }

    public ClassNotFoundException() {
        super((String) null, null);
    }

    public ClassNotFoundException(String s) {
        super(s, null);
    }

    public Throwable getException() {
        return getCause();
    }
}
