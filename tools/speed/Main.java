// Input for tools/speed: a 5 KB program that uses all of its code. It is made of tests and is only compiled.
public class Main {
    public static void main(String[] args) {
        DanglingElse.main(args);
        DefiniteOk.main(args);
        FieldForward.main(args);
        FinalOnce.main(args);
        IfFalseAllowed.main(args);
        LabelNames.main(args);
        LabeledBlockBreak.main(args);
        LabeledBreakContinue.main(args);
        LocalScope.main(args);
        Loops.main(args);
        MainNoArgs.main();
        MainOtherOverload.main();
        MainPrefersArgs.main(args);
        EvaluationOrder.main(args);
    }
}
class DanglingElse {
    public static void main(String[] args) {
        for (int i = 0; i < 3; i++)
            if (i > 0)
                if (i > 1) System.out.println(2);
                else System.out.println(1);
    }
}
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
class FieldForward {
    public static void main(String[] args) { System.out.println(later); }
    static int later = 42;
}
class FinalOnce {
    public static void main(String[] args) {
        final int a;
        if (args.length == 0) a = 1; else a = 2;
        System.out.println(a);
    }
}
class IfFalseAllowed {
    public static void main(String[] args) {
        final boolean debug = false;
        if (false) System.out.println(1);
        if (debug) { System.out.println(2); }
        if (true) System.out.println(3); else System.out.println(4);
        while (args.length > 0) { if (false) return; break; }
        System.out.println(5);
    }
}
class LabelNames {
    public static void main(String[] args) {
        int a = 0;
        a: while (a < 3) { a++; continue a; }
        a: { if (a == 3) break a; System.out.println(-1); }
        System.out.println(a);
    }
}
class LabeledBlockBreak {
    public static void main(String[] args) {
        int x = 0;
        b: { x = 1; if (x == 1) break b; x = 2; }
        System.out.println(x);
        c: if (x == 1) { x = 3; break c; }
        System.out.println(x);
    }
}
class LabeledBreakContinue {
    public static void main(String[] args) {
        int sum = 0;
        outer: for (int i = 0; i < 6; i++) {
            for (int j = 0; j < 6; j++) {
                if (j > i) continue outer;
                if (i == 4) break outer;
                sum += 10 * i + j;
            }
        }
        System.out.println(sum);
    }
}
class LocalScope {
    public static void main(String[] args) {
        { int a = 1; System.out.println(a); }
        { int a = 2; System.out.println(a); }
        for (int i = 0; i < 2; i++) System.out.println(i);
        for (int i = 5; i < 7; i++) System.out.println(i);
        int i = 9;
        System.out.println(i);
    }
}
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
class MainNoArgs {
    static void main() { System.out.println(3); }
}
class MainOtherOverload {
    static void main(int n) { System.out.println(n); }
    static void main() { main(4); }
}
class MainPrefersArgs {
    static void main() { System.out.println(1); }
    static void main(String[] args) { System.out.println(2); }
}

class EvaluationOrder {
    static int v(int n) { System.out.println(n); return n; }
    static void sum(int a, int b) { System.out.println(a * 10 + b); }
    public static void main(String[] args) {
        System.out.println(v(1) + v(2) * v(3));
        System.out.println(v(8) - v(2) - v(1));
        sum(v(4), v(5));
    }
}
