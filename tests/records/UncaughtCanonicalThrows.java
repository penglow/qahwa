// An uncaught exception inside a canonical constructor reached through a helper: which line is in <init>
// (JLS 8.10.4.1).
class UncaughtCanonicalThrows {
    record Temperature(int degrees, String scale) {
        Temperature(int degrees, String scale) {
            this.degrees = degrees;
            this.scale = scale;
            check(degrees, scale);
        }

        static void check(int degrees, String scale) {
            if (scale == null || scale.isEmpty()) {
                throw new IllegalStateException("missing scale");
            }
            if ("K".equals(scale) && degrees < 0) {
                throw new IllegalArgumentException("below absolute zero: " + degrees);
            }
        }

        String describe() {
            return degrees + " " + scale;
        }
    }

    static Temperature make(int degrees, String scale) {
        return new Temperature(degrees, scale);
    }

    public static void main(String[] args) {
        Temperature t1 = make(20, "C");
        Temperature t2 = make(300, "K");
        Temperature t3 = make(0, "K");
        System.out.println(t1.describe());
        System.out.println(t2.describe());
        System.out.println(t3.describe());
        System.out.println(t1 + " " + t2 + " " + t3);
        System.out.println(t1.equals(make(20, "C")));
        System.out.println("calling failing constructor");
        System.out.println(t1.describe().length() + t2.describe().length());
        make(-3, "K");
        System.out.println("not reached");
    }
}
