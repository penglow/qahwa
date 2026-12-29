import java.util.Objects;

/** The failure of a class says the message that the program gave, but not one that the JVM wrote. */
public class StaticNullMessage {
    static class Given { static Object o = Objects.requireNonNull(null, "given"); }
    static class Lazy { static Object o = Objects.requireNonNull(null, () -> "lazy"); }
    static class Bare { static Object o = Objects.requireNonNull(null); }
    static class Thrown { static int x = fail(); static int fail() { throw new NullPointerException("thrown"); } }
    static class Written { static String s; static int n = s.length(); }

    interface Use { Object use(); }

    static void twice(Use u) {
        for (int i = 0; i < 2; i++) {
            try {
                u.use();
            } catch (Throwable t) {
                System.out.println(t + " / " + t.getCause());
            }
        }
    }

    public static void main(String[] args) {
        twice(() -> Given.o);
        twice(() -> Lazy.o);
        twice(() -> Bare.o);
        twice(() -> Thrown.x);
        twice(() -> Written.n);
    }
}
