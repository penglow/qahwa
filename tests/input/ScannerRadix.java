import java.util.*;

// What `hasNextInt(16)` found is forgotten when a later look at a number has another radix.
class ScannerRadix {
    static String look(Scanner s, int radix) {
        return radix == 0 ? "double " + s.hasNextDouble() : radix == 1 ? "long " + s.hasNextLong() : radix == 2 ? "true " + s.hasNextBoolean() : radix + " " + s.hasNextInt(radix);
    }
    public static void main(String[] args) {
        int[] all = {0, 1, 2, 8, 10, 16};
        for (String text : new String[] {"ff", "17", "19", "7f x"})
            for (int first : all)
                for (int second : all)
                    for (int last : new int[] {8, 10, 16}) {
                        Scanner s = new Scanner(text).useLocale(Locale.US);
                        StringBuilder b = new StringBuilder(look(s, first) + ", ");
                        s.useDelimiter("(?<=f)");
                        b.append(look(s, second)).append(", ").append(last).append(": ");
                        try {
                            b.append(s.nextInt(last));
                        } catch (RuntimeException e) {
                            b.append(e);
                        }
                        System.out.println(b);
                    }
    }
}
