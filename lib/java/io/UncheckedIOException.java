package java.io;

public class UncheckedIOException extends RuntimeException {
    public UncheckedIOException(String message, IOException cause) {
        super(message, java.util.Objects.requireNonNull(cause)); //@50
    }

    public UncheckedIOException(IOException cause) {
        super(java.util.Objects.requireNonNull(cause)); //@63
    }

    public IOException getCause() {
        return (IOException) super.getCause();
    }
}
