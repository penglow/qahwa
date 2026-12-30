import java.util.HashMap;
import java.util.Map;

// Records as keys of a map: equals and hashCode of two numbers.
public class RecordKeys {
    record Point(int x, int y) { }

    public static void main(String[] args) {
        Map<Point, Integer> seen = new HashMap<>();
        int x = 0, y = 0;
        long r = 12345;
        for (int i = 0; i < 3_000_000; i++) {
            r = r * 25214903917L + 11 & (1L << 48) - 1;
            switch ((int) (r >> 40) & 3) {
                case 0 -> x++;
                case 1 -> x--;
                case 2 -> y++;
                default -> y--;
            }
            seen.merge(new Point(x & 255, y & 255), 1, Integer::sum);
        }
        int most = 0;
        for (int n : seen.values()) most = Math.max(most, n);
        System.out.println(seen.size() + " " + most);
    }
}
