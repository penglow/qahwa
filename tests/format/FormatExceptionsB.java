import java.util.*;

// The remaining format exceptions: flags, precision, width, code point and index.
class FormatExceptionsB {
    static void check(String format, Object... args) {
        System.out.println("format: " + format);
        try {
            System.out.println("  ok: " + String.format(format, args));
        } catch (RuntimeException e) {
            System.out.println(e);
        }
    }

    public static void main(String[] args) {
        check("%#g", 1.0);
        check("%#d", 1);
        check("%#s", "a");
        check("%+s", "a");
        check("% s", "a");
        check("%,x", 10);
        check("%,a", 1.0);
        check("%#c", 'a');
        check("%#b", true);
        check("%.2d", 1);
        check("%.3n");
        check("%.2%");
        check("%.1c", 'a');
        check("%5n");
        check("%99999999999d", 1);
        check("%-05f", 1.0);
        check("%+ f", 1.0);
        check("%-n");
        check("%--5d", 1);
        check("%,,d", 1);
        check("%++d", 1);
        check("%##x", 15);
        check("%c", -1);
        check("%c", 0x110000);
        check("%c", -2);
        check("%c", 0x7FFFFFFF);
        check("%0$s", "a");
        check("%99999999999$s", "a");
    }
}
