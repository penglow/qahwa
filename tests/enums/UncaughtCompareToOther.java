// compareTo of an enum and a constant of another enum, through a raw Enum.
class UncaughtCompareToOther {
    enum First {
        X,
        Y;
    }
    enum Second {
        P,
        Q;
    }
    @SuppressWarnings({ "rawtypes", "unchecked" })
    public static void main(String[] args) {
        Enum raw = First.X;
        System.out.println("comparing different enums");
        System.out.println(raw.compareTo(Second.P));
    }
}
