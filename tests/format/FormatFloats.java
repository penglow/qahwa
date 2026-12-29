// Floats and doubles: special values, extremes, powers of ten and rounding.
class FormatFloats {
    public static void main(String[] args) {
        double[] values = {0.0, -0.0, 1.0, 0.5, 2.5, 0.125, 0.1, 1.005, 1e10, 1e20, 1e-5, Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY};
        for (int i = 0; i < values.length; i++) {
            double d = values[i];
            System.out.println(String.format("[%f][%.2f][%.0f][%e][%.3e][%g][%.3g][%a]", d, d, d, d, d, d, d, d));
        }
        double big = 1e300;
        System.out.println("big: " + String.format("%e %E %g %G %s %a", big, big, big, big, big, big));
        double tiny = 4.9e-324;
        System.out.println("tiny: " + String.format("%e %g %f %.30f", tiny, tiny, tiny, tiny));
        double[] halves = {0.5, 1.5, 2.5, -0.5, -1.5, -2.5, 0.25, 0.35, 0.05, 0.125, 1.005, 1.0005, 9.995, 99999.95};
        for (int i = 0; i < halves.length; i++) {
            double h = halves[i];
            System.out.println(h + ": " + String.format("%.0f %.1f %.2f %.3f", h, h, h, h));
        }
        float f = 1.1f;
        float g = 2.0005f;
        float h = 0.1f;
        System.out.println(String.format("%f %e %g %a", f, f, f, f));
        System.out.println(String.format("%.3f %.17f %.1f %.0f", g, h, h, 0.5f));
        System.out.println(String.format("%f %f %f", Float.NaN, Float.POSITIVE_INFINITY, Float.NEGATIVE_INFINITY));
        System.out.println(String.format("[%a][%.2a][%#a][%+a][%A]", 1.5, 0x1.fffp3, 1.0, 1.0, 1.5));
        System.out.println(String.format("[%05f][%+f][% f][%(f]", Double.NaN, Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY));
        System.out.println(String.format("[%#.0f][%#e][%#.0e][%012.3f][%+,.2f]", 1.0, 1.0, 1.0, -1.5, 1234.5));
    }
}
