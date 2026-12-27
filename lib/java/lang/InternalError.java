package java.lang;

public class InternalError extends VirtualMachineError {
    public InternalError() {
    }

    public InternalError(String s) {
        super(s);
    }

    public InternalError(String message, Throwable cause) {
        super(message, cause);
    }

    public InternalError(Throwable cause) {
        super(cause);
    }
}
