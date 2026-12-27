package java.lang;

public class ExceptionInInitializerError extends LinkageError {
    // For the list in `Fail`.
    int name;
    ExceptionInInitializerError next;

    public ExceptionInInitializerError() {
        super((String) null, null);
    }

    public ExceptionInInitializerError(String s) {
        super(s, null);
    }

    public ExceptionInInitializerError(Throwable thrown) {
        super(null, thrown);
    }

    public Throwable getException() {
        return getCause();
    }
}
