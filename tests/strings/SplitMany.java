// Texts with many parts: even ones, ones that are dense only at the start or at the end, and limits.
import java.util.Arrays;

public class SplitMany {
    static void check(String name, String text, String by, int limit) {
        String[] parts = text.split(by, limit);
        long hash = 0;
        for (String p : parts) hash = hash * 31 + p.hashCode() + p.length();
        System.out.println(name + " " + limit + ": " + parts.length + " " + hash + " [" + parts[0].length() + "] [" + parts[parts.length - 1].length() + "] "
            + parts.getClass().getSimpleName() + " " + (limit != 0 || String.join(by, parts).length() <= text.length()));
    }

    public static void main(String[] args) {
        String even = "word ".repeat(5_000);
        String start = ",".repeat(40) + "x".repeat(100_000) + ",end";
        String end = "x".repeat(100_000) + ",y".repeat(3_000);
        String empty = ",".repeat(1_000);
        String growing = "";
        for (int i = 0; i < 200; i++) growing += "a".repeat(200 - i) + "--";
        for (int limit : new int[] {0, -1, 1, 2, 8, 9, 10, 17, 100_000}) {
            check("even", even, " ", limit);
            check("start", start, ",", limit);
            check("end", end, ",", limit);
            check("growing", growing, "--", limit);
            check("dot", "1.2.3.4.5.6.7.8.9.10.11.12", "\\.", limit);
            System.out.println("empty " + limit + ": " + empty.split(",", limit).length);
        }
        for (int n = 6; n < 20; n++) {
            String[] parts = "ab;".repeat(n).split(";");
            System.out.print(parts.length + " " + "ab;".repeat(n).split(";", -1).length + " " + parts[n - 1] + "  ");
        }
        System.out.println();
        System.out.println(Arrays.toString("a1b22c333d4444e5f6g7h8i9j".split("[0-9]+")));
        System.out.println(Arrays.toString(";;a;;b;;;;;;;;;;;;;".split(";")));
    }
}
