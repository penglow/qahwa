// compareTo with null.
class UncaughtCompareToNull {
    enum First {
        X,
        Y,
        Z;

        boolean after(First other) {
            return compareTo(other) > 0;
        }

        String tag() {
            return name() + "#" + ordinal();
        }
    }

    static void show(First a, First b) {
        System.out.println(a.tag() + " vs " + b.tag() + " = " + a.compareTo(b)
                + " after=" + a.after(b));
    }

    public static void main(String[] args) {
        System.out.println("count " + First.values().length);
        for (First f : First.values()) {
            System.out.println("item " + f.tag());
        }
        show(First.X, First.X);
        show(First.X, First.Y);
        show(First.Y, First.X);
        show(First.Z, First.Y);
        System.out.println("min check " + (First.X.compareTo(First.Z) < 0));
        System.out.println("max check " + (First.Z.compareTo(First.X) > 0));
        System.out.println("equals " + (First.X.compareTo(First.X) == 0));
        System.out.println("compare to null");
        System.out.println(First.X.compareTo(null));
    }
}
