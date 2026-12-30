// compareTo of an enum and a constant of another enum, through a raw Enum.
class UncaughtCompareToOther {
    enum First {
        X,
        Y,
        Z;

        int position() {
            return ordinal() + 10;
        }
    }

    enum Second {
        P,
        Q;

        int position() {
            return ordinal() + 20;
        }
    }

    static void showFirst() {
        for (First f : First.values()) {
            System.out.println("first " + f + " " + f.position());
        }
    }

    static void showSecond() {
        for (Second s : Second.values()) {
            System.out.println("second " + s + " " + s.position());
        }
    }

    @SuppressWarnings({ "rawtypes", "unchecked" })
    public static void main(String[] args) {
        showFirst();
        showSecond();
        System.out.println("same enum compare " + First.X.compareTo(First.Z));
        System.out.println("same enum compare " + Second.Q.compareTo(Second.P));
        Enum raw = First.X;
        System.out.println("raw name " + raw.name() + " ordinal " + raw.ordinal());
        System.out.println("raw self compare " + raw.compareTo(First.Y));
        System.out.println("comparing different enums");
        System.out.println(raw.compareTo(Second.P));
    }
}
