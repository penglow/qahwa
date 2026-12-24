// JLS: 8.4.7-240, 14.22-300-R-A, 14.22-300-I.2
// Tests: A value method needs no final return after an infinite loop or a two-way return.
class NoReturnNeeded {
    static int a(int n) { while (true) { if (n > 3) return n; n++; } }
    static int b(int n) { for (;;) { if (n > 5) return n; n++; } }
    static int c(int n) { if (n > 0) return 1; else return -1; }
    static int d(int n) { do { return n; } while (n > 0); }
    public static void main(String[] args) { System.out.println(a(0)); System.out.println(b(0)); System.out.println(c(0)); System.out.println(d(7)); }
}
