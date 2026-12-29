import java.util.*;

// Wrong formats and arguments: unknown, missing, wrong type and missing width.
class FormatExceptionsA {
    static void check(String format, Object... args) {
        System.out.println("format: " + format);
        try {
            System.out.println("  ok: " + String.format(format, args));
        } catch (RuntimeException e) {
            System.out.println(e);
        }
    }

    public static void main(String[] args) {
        check("%z");
        check("%");
        check("%q");
        check("%i", 1);
        check("%D", 1);
        check("%5");
        check("%d");
        check("%2$s", "a");
        check("%<s", "a");
        check("%s %s", "a");
        check("%d", "text");
        check("%f", 3);
        check("%x", 1.5);
        check("%c", "a");
        check("%e", 5L);
        check("%c", 97L);
        check("%d", true);
        check("%o", 1.5f);
        check("%-d", 1);
        check("%-s", "a");
        check("%0d", 1);
        check("%-,d", 1234);
        check("%-%");
    }
}
