package java.lang;

public class Throwable implements java.io.Serializable {
    private String detailMessage;
    // Itself until it is known.
    private Throwable cause = this;
    // What the host noted when this was made, until somebody wants to read it, and then the lines of the stack.
    private Trace backtrace;
    private String stackTrace;
    // The same as objects, if somebody asked for them.
    private StackTraceElement[] elements;
    // The lines of the JDK's own code above those of the program, without `at java.base/`, or null if
    // the program made this.
    String inside;
    private Throwable[] suppressedExceptions = NONE;
    // How many there are.
    private int depth;
    // For programs that want no stack or no suppressed exceptions.
    private boolean still, deaf;

    private static final Throwable[] NONE = { };

    public Throwable() {
        fillInStackTrace();
    }

    public Throwable(String message) {
        detailMessage = message;
        fillInStackTrace();
    }

    public Throwable(String message, Throwable cause) {
        detailMessage = message;
        this.cause = cause;
        fillInStackTrace();
    }

    public Throwable(Throwable cause) {
        this.cause = cause;
        fillInStackTrace();
        detailMessage = cause == null ? null : cause.toString();
    }

    protected Throwable(String message, Throwable cause, boolean enableSuppression, boolean writableStackTrace) {
        detailMessage = message;
        this.cause = cause;
        deaf = !enableSuppression;
        if (writableStackTrace) fillInStackTrace();
        else {
            still = true;
            stackTrace = "";
        }
    }

    public String getMessage() {
        return detailMessage;
    }

    public String getLocalizedMessage() {
        return getMessage(); //@424
    }

    public Throwable getCause() {
        return cause == this ? null : cause;
    }

    public Throwable initCause(Throwable cause) {
        if (this.cause != this) throw new IllegalStateException("Can't overwrite cause with " + (cause == null ? "a null" : cause.toString()), this); //@490
        if (cause == this) throw new IllegalArgumentException("Self-causation not permitted", this); //@492
        this.cause = cause;
        return this;
    }

    public String toString() {
        String s = getClass().getName(), m = getLocalizedMessage(); //@523
        return m == null ? s : s + ": " + m;
    }

    public Throwable fillInStackTrace() {
        if (!still) {
            backtrace = Mem.trace();
            if (inside != null) inside = "";
            stackTrace = null;
            elements = null;
        }
        return this;
    }

    public StackTraceElement[] getStackTrace() {
        if (elements == null) elements = Traces.elements(lines());
        return elements.clone();
    }

    public void setStackTrace(StackTraceElement[] stackTrace) {
        if (stackTrace == null) Fail.nothing("Cannot invoke \"[Ljava.lang.StackTraceElement;.clone()\" because \"stackTrace\" is null"); //@905
        StackTraceElement[] all = stackTrace.clone();
        String s = "";
        for (int i = 0; i < all.length; i++) {
            if (all[i] == null) throw new NullPointerException("stackTrace[" + i + "]"); //@908
            s = s + "\tat " + all[i] + "\n";
        }
        if (still) return;
        elements = all;
        this.stackTrace = s;
    }

    public final void addSuppressed(Throwable exception) {
        if (exception == this) throw new IllegalArgumentException("Self-suppression not permitted", exception); //@1101
        if (exception == null) Fail.raise(new NullPointerException("Cannot suppress a null exception."), "java.util.Objects.requireNonNull(Objects.java:246)"); //@1103
        if (deaf) return;
        Throwable[] all = suppressedExceptions;
        if (depth == all.length) {
            all = new Throwable[depth * 2 + 1];
            for (int i = 0; i < depth; i++) all[i] = suppressedExceptions[i];
            suppressedExceptions = all;
        }
        all[depth++] = exception;
    }

    public final Throwable[] getSuppressed() {
        Throwable[] all = new Throwable[depth];
        for (int i = 0; i < depth; i++) all[i] = suppressedExceptions[i];
        return all;
    }

    public void printStackTrace() {
        printStackTrace(System.err);
    }

    public void printStackTrace(java.io.PrintStream s) {
        new Traces(s).print(this, "", "", "");
    }

    // Each line starts with a tab and `at` and ends with a line break.
    String lines() {
        // A class can replace `fillInStackTrace` so that nothing is noted.
        if (stackTrace == null) stackTrace = backtrace == null ? "" : Traces.lines(inside == null ? "" : inside, backtrace, this);
        return stackTrace;
    }
}
