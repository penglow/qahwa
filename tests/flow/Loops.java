// JLS: 14.12-320, 14.13-300#1, 14.14-100-A, 14.9-100
// Tests: while, do and for run the expected number of times.
class Loops {
    public static void main(String[] args) {
        int i = 0;
        while (i < 3) i++;
        System.out.println(i);
        do i++; while (i < 0);
        System.out.println(i);
        int s = 0;
        for (int a = 0, b = 10; a < b; a++, b--) s += b - a;
        System.out.println(s);
        int k = 0;
        for (;;) { if (++k == 4) break; }
        System.out.println(k);
        int c = 0;
        do { c++; if (c < 3) continue; break; } while (true);
        System.out.println(c);
    }
}
