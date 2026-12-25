/** Several variables of every kind, captured through several levels. */
class Captures {
    interface Get { String get(); }
    static Get all(int i, long l, double d, String s, char c, boolean z, int[] a, Integer x) {
        byte b = 1; short sh = 2; float fl = 3f;
        a[0]++;
        class One {
            Get two() {
                String more = s + i;
                return new Get() { public String get() { a[0]++; return more + l + d + c + z + b + sh + fl + a[0] + x; } };
            }
        }
        return new One().two();
    }
    static Get chain(int n) {
        if (n == 0) return new Get() { public String get() { return "."; } };
        Get rest = chain(n - 1);
        return new Get() { int calls; public String get() { return n + rest.get() + calls++; } };
    }
    public static void main(String[] args) {
        int[] a = {5};
        Get g = all(1, 2L, 2.5, "s", 'c', true, a, 9);
        System.out.println(g.get() + " " + g.get() + " " + a[0]);
        Get c = chain(3);
        System.out.println(c.get() + " " + c.get());
        int late;
        if (args.length == 0) late = 4; else late = 5;
        System.out.println(new Get() { public String get() { return "" + late; } }.get());
        Get[] all = new Get[3];
        for (int i = 0; i < 3; i++) { int j = i; all[i] = new Get() { public String get() { return "" + j; } }; }
        System.out.println(all[0].get() + all[1].get() + all[2].get());
    }
}
