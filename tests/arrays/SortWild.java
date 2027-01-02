import java.util.*;
public class SortWild {
    static int seed = 12345;
    static int next(int n) { seed = seed * 1103515245 + 12345; return (seed >>> 8) % n; }
    static int calls;
    public static void main(String[] args) {
        int failed = 0;
        for (int round = 0; round < 400; round++) {
            int n = next(8) == 0 ? next(1500) : next(130), kind = round % 6, spread = 1 + next(300);
            Integer[] a = new Integer[n];
            for (int i = 0; i < n; i++) a[i] = next(3) == 0 && i > 0 ? a[i - 1] + next(3) - 1 : next(spread);
            Integer[] copy = a.clone();
            int chaos = 2 + next(40);
            calls = 0;
            Comparator<Integer> c = switch (kind) {
                case 0 -> Comparator.naturalOrder();
                case 1 -> Comparator.reverseOrder();
                case 2 -> (x, y) -> next(chaos) == 0 ? next(3) - 1 : x.compareTo(y);
                case 3 -> (x, y) -> next(3) - 1;
                case 4 -> (x, y) -> { if (++calls % chaos == 0) a[next(n)] = copy[next(n)]; return x - y; };
                default -> (x, y) -> { if (++calls == chaos * 20) throw new IllegalStateException("stop"); return y - x; };
            };
            int from = n == 0 ? 0 : next(n), to = from + (n == from ? 0 : next(n - from + 1));
            String end = "";
            try {
                if (round % 4 == 0) Arrays.sort(a, from, to, c);
                else if (round % 4 == 1 && kind == 0) Arrays.sort(a);
                else Arrays.sort(a, c);
            } catch (IllegalArgumentException | IllegalStateException e) { end = e.toString(); failed++; }
            int h = 7;
            for (Integer x : a) h = h * 31 + x;
            System.out.println(round + " " + h + " " + end);
        }
        Object[] mixed = new Object[40];
        for (int i = 0; i < 40; i++) mixed[i] = i == 33 ? "x" : (Object) (i * 7 % 13);
        try { Arrays.sort(mixed); } catch (ClassCastException e) { System.out.println("cast"); }
        for (Object o : mixed) System.out.print(o + " ");
        System.out.println(failed);
    }
}
