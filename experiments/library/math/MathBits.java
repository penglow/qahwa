import java.io.*;
import java.util.Random;

/** Prints one line per case: function, input bits, Math result bits, StrictMath result bits. */
class MathBits {
    interface F { double f(double a, double b); }

    static final PrintWriter out = new PrintWriter(new BufferedWriter(new OutputStreamWriter(System.out)));

    static void run(String name, F math, F strict) {
        Random r = new Random(1);
        for (int i = 0; i < 20000; i++) {
            // Small "student program" values in one half, a wide exponent range in the other.
            double a = i % 2 == 0 ? (r.nextInt(2000) - 1000) / 8.0 : r.nextDouble() * Math.pow(10, r.nextInt(13) - 6);
            double b = i % 2 == 0 ? (r.nextInt(80) - 40) / 4.0 : r.nextDouble() * 10;
            out.println(name + " " + Long.toHexString(Double.doubleToLongBits(a)) + " "
                + Long.toHexString(Double.doubleToLongBits(b)) + " "
                + Long.toHexString(Double.doubleToLongBits(math.f(a, b))) + " "
                + Long.toHexString(Double.doubleToLongBits(strict.f(a, b))));
        }
    }

    public static void main(String[] args) {
        run("sin", (a, b) -> Math.sin(a), (a, b) -> StrictMath.sin(a));
        run("cos", (a, b) -> Math.cos(a), (a, b) -> StrictMath.cos(a));
        run("tan", (a, b) -> Math.tan(a), (a, b) -> StrictMath.tan(a));
        run("exp", (a, b) -> Math.exp(a), (a, b) -> StrictMath.exp(a));
        run("log", (a, b) -> Math.log(a), (a, b) -> StrictMath.log(a));
        run("log10", (a, b) -> Math.log10(a), (a, b) -> StrictMath.log10(a));
        run("cbrt", (a, b) -> Math.cbrt(a), (a, b) -> StrictMath.cbrt(a));
        run("atan2", (a, b) -> Math.atan2(a, b), (a, b) -> StrictMath.atan2(a, b));
        run("hypot", (a, b) -> Math.hypot(a, b), (a, b) -> StrictMath.hypot(a, b));
        run("pow", (a, b) -> Math.pow(a, b), (a, b) -> StrictMath.pow(a, b));
        out.flush();
    }
}
