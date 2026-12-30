package java.lang;

public abstract class Enum<E extends Enum<E>> implements java.lang.constant.Constable, Comparable<E>, java.io.Serializable {
    // The compiler gives these two their values before the constructor runs. They have to be the first fields.
    private final String name;
    private final int ordinal;

    protected Enum(String name, int ordinal) { }

    public final String name() {
        return name;
    }
    public final int ordinal() {
        return ordinal;
    }
    public String toString() {
        return name;
    }
    public final boolean equals(Object other) {
        return this == other;
    }
    public final int hashCode() {
        return super.hashCode();
    }
    protected final Object clone() throws CloneNotSupportedException {
        throw new CloneNotSupportedException();
    }
    public final int compareTo(E o) {
        Enum other = o;
        return ordinal - other.ordinal;
    }

    // `valueOf` of an enum with these constants and this name.
    static Enum find(Enum[] all, String name, String type) {
        for (int i = 0; i < all.length; i++) if (all[i].name.equals(name)) return all[i];
        if (name == null) throw new NullPointerException("Name is null");
        throw new IllegalArgumentException("No enum constant " + type + "." + name);
    }
}
