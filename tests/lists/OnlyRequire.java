import java.util.Objects;

// Nothing else in this program can fail.
class OnlyRequire {
    public static void main(String[] args) {
        String s = "a";
        Objects.requireNonNull(s);
        Objects.requireNonNull(null);
    }
}
