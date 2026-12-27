/** A full stack, caught in every shape of recursion, several times, and with little and much in each frame. */
class OverflowShapes {
    static int deep, fin;
    static int simple(int n) { deep = n; return simple(n + 1) + 1; }
    static int big(int n, long a, long b, long c, long d, long e, long f, long g, long h, long i, long j, long k, long l) {
        long q = a + n, r = b * n, s = c - n, t = d ^ n, u = e, v = f + 1, w = g + 2, x = h + 3;
        deep = n;
        int z = big(n + 1, q, r, s, t, u, v, w, x, a, b, c, d) + big(n + 1, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12);
        return (int) (z + q + r + s + t + u + v + w + x);
    }
    static int withFin(int n) { try { return withFin(n + 1) + 1; } finally { fin++; } }
    static class Node { Node next; Node() { } Node(Node n) { next = n; } public String toString() { return "N(" + next + ")"; } }
    static class Rec { Rec r; int d; Rec(int n) { deep = n; r = new Rec(n + 1); } }
    static class Fld { Fld f = new Fld(); }
    interface G<T> { void go(T t); }
    static class H implements G<String> { public void go(String s) { deep++; G g = this; g.go(s); } }
    static void prints(int n) { try { prints(n + 1); } finally { fin++; } }
    static int wide(int n) { deep = n; return n + (n * 2 + (n * 3 + (n * 4 + (n * 5 + (n * 6 + (n * 7 + wide(n + 1))))))); }
    static class Late { static int v = simple(0); }
    static class Held implements AutoCloseable { public void close() { System.out.println("closed"); } }
    static void run(int k) {
        switch (k) {
            case 0 -> simple(0);
            case 1 -> big(0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12);
            case 2 -> withFin(0);
            case 3 -> { Node a = new Node(); a.next = a; ("" + a).length(); }
            case 4 -> new Rec(0);
            case 5 -> new Fld();
            case 6 -> new H().go("");
            case 7 -> prints(0);
            case 8 -> wide(0);
            case 9 -> System.out.println(Late.v);
            case 10 -> { try (Held h = new Held()) { simple(0); } }
            case 11 -> { try { simple(0); } catch (RuntimeException e) { System.out.println("no"); } finally { System.out.println("after"); } }
        }
    }
    public static void main(String[] args) {
        for (int i = 0; i < 3; i++) for (int k = 0; k < 12; k++) {
            deep = 0; fin = 0;
            try { run(k); } catch (StackOverflowError e) { System.out.println("caught " + k + " " + e.getMessage() + " " + e.getStackTrace().length + " " + (deep > 1000) + " " + (fin > 0)); }
            catch (Error e) { System.out.println(e); }
        }
    }
}
