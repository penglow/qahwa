package java.lang;

public abstract class Enum<E extends Enum<E>> implements java.lang.constant.Constable, Comparable<E>, java.io.Serializable {
    // The compiler gives these three their values before the constructor runs. They have to be the first fields.
    private final String name;
    private final int ordinal;
    private final int type;

    protected Enum(String name, int ordinal) { }

    public final String name() {
        return name;
    }
    public final int ordinal() {
        return ordinal;
    }
    public final Class<E> getDeclaringClass() {
        return (Class<E>) Class.of(type);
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
        if (other == null) Fail.raise(new NullPointerException("Cannot invoke \"Object.getClass()\" because \"other\" is null"), "java.lang.Enum.compareTo(Enum.java:218)");
        if (type != other.type) Fail.raise(new ClassCastException(), "java.lang.Enum.compareTo(Enum.java:220)");
        return ordinal - other.ordinal;
    }

    // `valueOf` of an enum with these constants and this name.
    static Enum find(Enum[] all, String name, String type) {
        for (int i = 0; i < all.length; i++) if (all[i].name.equals(name)) return all[i];
        if (name == null) Fail.raise(new NullPointerException("Name is null"), "java.lang.Enum.valueOf(Enum.java:291)");
        Fail.raise(new IllegalArgumentException("No enum constant " + type + "." + name), "java.lang.Enum.valueOf(Enum.java:293)");
        return null;
    }
}
