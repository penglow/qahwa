// JLS 15.27.2: an assigned pattern variable is not effectively final.
import java.util.function.Supplier;

class BadCapturePattern {
    static Supplier<String> make(Object o) {
        if (o instanceof String s) {
            s = s + "!";
            return () -> s;
        }
        return () -> "";
    }
}
