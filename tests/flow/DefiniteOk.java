// JLS: 16.1.2-100-A, 16.1.3-100-A, 16.1.5-100, 16.2.7-110-A, 16.2.9-100-A
// Tests: Locals assigned on every path through if, switch, &&, || and ?: may be read.
class DefiniteOk {
    static boolean yes() { return true; }
    public static void main(String[] args) {
        int a, b, c, d, e, f;
        if (yes()) a = 1; else a = 2;
        switch (a) { case 1: b = 3; break; default: b = 4; }
        if (yes() && (c = 5) > 0) System.out.println(c);
        if (!(yes() || (d = 6) > 0)) return; 
        boolean r = a > 0 ? (e = 7) > 0 : (e = 8) > 0;
        f = switch (b) { case 3 -> 9; default -> 10; };
        System.out.println(a); System.out.println(b); System.out.println(e); System.out.println(f);
        int g;
        if (false) System.out.println(g);
        int h;
        while (true) { h = 11; break; }
        System.out.println(h);
        int i;
        if ((i = 12) > 0 || yes()) System.out.println(i);
        int j;
        for (;;) { if (yes()) { j = 13; break; } }
        System.out.println(j);
    }
}
