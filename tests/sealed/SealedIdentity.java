// Class names, equality and identity through a sealed hierarchy.
sealed interface Marker permits Alpha, Beta {
    int id();
}

record Alpha(int id) implements Marker {}

final class Beta implements Marker {
    private final int id;
    Beta(int id) { this.id = id; }
    public int id() { return id; }
    @Override public boolean equals(Object other) {
        return other instanceof Beta beta && beta.id == id;
    }
    @Override public int hashCode() { return id + 1; }
}

class SealedIdentity {
    static String nameOf(Marker marker) {
        if (marker instanceof Alpha alpha) return "A " + alpha.getClass().getSimpleName() + " " + alpha.getClass().getName();
        if (marker instanceof Beta beta) return "B " + beta.getClass().getSimpleName() + " " + beta.getClass().getName();
        return "none";
    }

    public static void main(String[] args) {
        Marker a1 = new Alpha(1);
        Marker a2 = new Alpha(1);
        Marker b1 = new Beta(2);
        Marker b2 = new Beta(2);
        Marker[] all = { a1, a2, b1, b2 };
        for (Marker marker : all) {
            System.out.println(nameOf(marker) + " id=" + marker.id() + " hash=" + marker.hashCode());
        }
        System.out.println("a1 equals a2=" + a1.equals(a2));
        System.out.println("b1 equals b2=" + b1.equals(b2));
        System.out.println("a1 equals b1=" + a1.equals(b1));
        System.out.println("same class=" + (a1.getClass() == a2.getClass()));
        System.out.println("different class=" + (a1.getClass() == b1.getClass()));
        System.out.println("a1 is Alpha=" + (a1 instanceof Alpha));
        System.out.println("b1 is Alpha=" + (b1 instanceof Alpha));
        Beta beta = (Beta) b1;
        System.out.println("cast beta=" + beta.id());
        Marker nullMarker = null;
        System.out.println("null is Marker=" + (nullMarker instanceof Marker));
    }
}
