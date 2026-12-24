import java.util.*;

/** Comparator call order, contract violations, PriorityQueue layout and StringBuilder capacity. */
public class SortProbe {
    static List<String> log = new ArrayList<>();
    static final Comparator<Integer> LOGGED = (a, b) -> { log.add(a + "," + b); return Integer.compare(a, b); };

    // Model of small sorts: leading run (strictly descending is reversed), then binary insertion.
    static void model(Integer[] a) {
        int n = a.length; if (n < 2) return;
        int run = 2;
        if (LOGGED.compare(a[1], a[0]) < 0) {
            while (run < n && LOGGED.compare(a[run], a[run - 1]) < 0) run++;
            Collections.reverse(Arrays.asList(a).subList(0, run));
        } else while (run < n && LOGGED.compare(a[run], a[run - 1]) >= 0) run++;
        for (int i = run; i < n; i++) {
            Integer x = a[i]; int lo = 0, hi = i;
            while (lo < hi) { int mid = (lo + hi) >>> 1; if (LOGGED.compare(x, a[mid]) < 0) hi = mid; else lo = mid + 1; }
            System.arraycopy(a, lo, a, lo + 1, i - lo); a[lo] = x;
        }
    }

    public static void main(String[] args) {
        Random r = new Random(2);
        int firstDiff = -1, trials = 0;
        for (int n = 0; n <= 80 && firstDiff < 0; n++)
            for (int t = 0; t < 400; t++) {
                Integer[] a = new Integer[n];
                for (int i = 0; i < n; i++) a[i] = r.nextInt(t % 2 == 0 ? 5 : 1000);
                if (t % 5 == 0) Arrays.sort(a, Collections.reverseOrder());
                Integer[] b = a.clone();
                log = new ArrayList<>(); Arrays.sort(a, LOGGED); var real = log;
                log = new ArrayList<>(); model(b);
                trials++;
                if (!real.equals(log) || !Arrays.equals(a, b)) { firstDiff = n; break; }
            }
        System.out.println("Arrays.sort call log == binary-insertion model for all n below " + firstDiff + " (" + trials + " trials)");

        int smallest = Integer.MAX_VALUE, thrown = 0; String msg = "";
        for (int n = 2; n <= 2000; n = n < 100 ? n + 1 : n + 50)
            for (int t = 0; t < 200; t++) {
                List<Integer> l = new ArrayList<>();
                for (int i = 0; i < n; i++) l.add(i);
                Collections.shuffle(l, r);
                try { l.sort((a, b) -> r.nextBoolean() ? 1 : -1); }
                catch (IllegalArgumentException e) { thrown++; smallest = Math.min(smallest, n); msg = e.getClass().getName() + ": " + e.getMessage(); }
            }
        System.out.println("random comparator: smallest n that threw=" + smallest + " throws=" + thrown + " " + msg);

        var pq = new PriorityQueue<Integer>();
        for (int x : new int[] {9, 4, 7, 1, 8, 2, 6, 3, 5}) pq.add(x);
        System.out.print("PriorityQueue after adds=" + pq);
        pq.poll();
        System.out.println(" after poll=" + pq + " fromList=" + new PriorityQueue<>(List.of(9, 4, 7, 1, 8, 2, 6, 3, 5)));

        var sb = new StringBuilder(); var caps = new StringBuilder("StringBuilder capacity:"); int last = 0;
        for (int i = 0; i < 1000; i++) { if (sb.capacity() != last) { last = sb.capacity(); caps.append(' ').append(last); } sb.append('x'); }
        var jump = new StringBuilder(); jump.append("y".repeat(100));
        System.out.println(caps + " | append(100 chars) to empty -> " + jump.capacity());
    }
}
