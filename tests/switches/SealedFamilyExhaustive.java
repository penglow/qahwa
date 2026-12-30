// Exhaustiveness through an abstract sealed class chain and a concrete sealed class.
class SealedFamilyExhaustive {
    sealed abstract static class Root permits End, Middle {}
    static final class End extends Root {
        final int n;
        End(int n) { this.n = n; }
    }
    sealed abstract static class Middle extends Root permits Inner {}
    static final class Inner extends Middle {
        final String text;
        Inner(String text) { this.text = text; }
    }

    sealed static class Concrete permits Left, Right {}
    static final class Left extends Concrete {}
    static final class Right extends Concrete {}

    static String root(Root r) {
        return switch (r) {
            case End e -> "end:" + e.n;
            case Inner i -> "inner:" + i.text;
        };
    }

    static String onlyEndAndInner(Root r) {
        return switch (r) {
            case End e -> "e" + e.n;
            case Inner i -> "i" + i.text.length();
        };
    }

    static String concreteSelf(Concrete c) {
        return switch (c) {
            case Concrete value -> "concrete";
        };
    }

    static int classify(Concrete c) {
        if (c instanceof Left) return 1;
        if (c instanceof Right) return 2;
        return 0;
    }

    public static void main(String[] args) {
        Root[] roots = { new End(5), new Inner("abc"), new End(0), new Inner("") };
        for (Root r : roots) {
            System.out.println(r.getClass().getSimpleName() + " " + root(r) + " " + onlyEndAndInner(r));
        }
        Concrete[] concrete = { new Left(), new Right(), new Left() };
        for (Concrete c : concrete) {
            System.out.println(c.getClass().getSimpleName() + " " + concreteSelf(c) + " " + classify(c));
        }
        Root root = roots[1];
        Inner inner = (Inner) root;
        System.out.println("cast=" + inner.text);
        System.out.println("end is Inner=" + (roots[0] instanceof Inner));
        System.out.println("inner is Middle=" + (inner instanceof Middle));
    }
}
