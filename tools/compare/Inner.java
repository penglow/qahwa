/** Null and other mistakes in inner, local and anonymous classes: what the message calls an outer object or a captured
 * variable, and on which line it happens. The argument is the number of the case. */
class Inner {
    int f;
    Inner other;
    String t;
    static int zero;

    static class Bad {
        Bad() { zero = 1 / zero; }
        Bad(int[] a) { int x = a[0]; }
        Bad(int x) { int y = 1 / x; }
    }
    class Deep {
        String u;
        class Deeper {
            String q;
            void g(int k) {
                switch (k) {
                    case 0 -> t.length();
                    case 1 -> Deep.this.toString().length();
                    case 2 -> Inner.this.t.length();
                    case 3 -> u.length();
                    case 4 -> q.length();
                    case 5 -> { Deep a = null; a.u.length(); }
                    case 6 -> other.f++;
                    case 7 -> { Deep a = null; a.new Deeper(); }
                }
            }
        }
        public String toString() { return null; }
    }
    class S { S(String s) { s.length(); } }
    class T extends S {
        T(String a) { super(a); }
        T() { super(t); }
        T(int z) { this(t); }
    }

    void local(int k, String s, int[] a) {
        class L {
            String t;
            class M { }
            L() { }
            L(int x) { s.length(); }
            void g() {
                switch (k) {
                    case 10 -> s.length();
                    case 11 -> other.f++;
                    case 12 -> Inner.this.other.f = 1;
                    case 13 -> a[0] = 1;
                    case 14 -> new Object() { void h() { s.length(); } }.h();
                    case 15 -> new Object() { void h() { t.length(); } }.h();
                    case 16 -> new Object() { void h() { other.f++; } }.h();
                    case 17 -> other.local(0, null, null);
                    case 18 -> new Object() { { s.length(); } };
                    case 19 -> new Object() { { other.f = 1; } };
                    case 20 -> Inner.this.other.other.f = 1;
                    case 21 -> new L(1) { void z() { } };
                    case 22 -> { L l = null; l.new M(); }
                }
            }
        }
        new L().g();
    }
    void create(int k, String c) {
        switch (k) {
            case 30 -> new T((String) null);
            case 31 -> new T();
            case 32 -> new T(3);
            case 33 ->
                new Bad(
                    0)
                {
                    int a = 4;
                };
            case 34 -> { class L extends Bad { L() { super(c.length()); } } new L(); }
            case 35 -> { class L { int n = c.length(); } new L(); }
            case 36 -> { class L { int n; L() { n = c.length(); } } new L(); }
            case 37 -> { class L { int n; L(int a, long b) { this(b); n = 1; } L(long b) { this.n = c.length(); } } new L(1, 2); }
            case 38 -> { class L { int n = t.length(); } new L(); }
            case 39 -> { class L { int n; L(int i) { n = t.length(); } } new L(4); }
            case 40 -> { Inner o = null; o.new T(); }
            case 41 -> (new Inner[1])[0].new T();
            case 42 -> { class L { int n; L(int i, long j) { class M { int z = c.length() + n + i; } new M(); } } new L(4, 5); }
            case 43 -> new Bad(null) { };
            case 44 ->
                new Bad()
                {
                    int q;
                };
            case 45 -> new Bad(c.length()) { int z = 1; };
        }
    }
    public static void main(String[] args) {
        int k = Integer.parseInt(args[0]);
        if (k < 10) new Inner().new Deep().new Deeper().g(k);
        else if (k < 30) new Inner().local(k, null, null);
        else new Inner().create(k, null);
        Integer.parseInt("nothing noticed");
    }
}
