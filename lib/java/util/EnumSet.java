package java.util;

public abstract sealed class EnumSet<E extends Enum<E>> extends AbstractSet<E> implements Cloneable, java.io.Serializable permits RegularEnumSet {
    Class<E> elementType;
    E[] universe;
    long[] bits;

    EnumSet() { }
    void invert() {
        for (int i = 0; i < bits.length; i++) bits[i] = ~bits[i];
        int n = universe.length & 63;
        if (n != 0) bits[bits.length - 1] &= (1L << n) - 1;
    }
    static void noEnum() {
        Fail.nothing("Cannot invoke \"java.lang.Class.getEnumConstantsShared()\" because \"klass\" is null");
    }
    public static <E extends Enum<E>> EnumSet<E> noneOf(Class<E> elementType) {
        if (elementType == null) noEnum();
        if (!elementType.isEnum()) throw new ClassCastException(elementType + " not an enum"); //@115
        return new RegularEnumSet<E>(elementType, elementType.getEnumConstants());
    }
    public static <E extends Enum<E>> EnumSet<E> allOf(Class<E> elementType) {
        EnumSet<E> s = noneOf(elementType);
        s.invert();
        return s;
    }
    public static <E extends Enum<E>> EnumSet<E> copyOf(EnumSet<E> s) {
        return s.clone();
    }
    public static <E extends Enum<E>> EnumSet<E> complementOf(EnumSet<E> s) {
        EnumSet<E> r = s.clone();
        r.invert();
        return r;
    }
    public static <E extends Enum<E>> EnumSet<E> copyOf(Collection<E> c) {
        if (c instanceof EnumSet) return (EnumSet<E>) ((EnumSet<E>) c).clone();
        if (c.isEmpty()) throw new IllegalArgumentException("Collection is empty"); //@177
        Iterator<E> it = c.iterator();
        EnumSet<E> s = of(it.next());
        while (it.hasNext()) s.add(it.next());
        return s;
    }
    public static <E extends Enum<E>> EnumSet<E> of(E e) {
        EnumSet<E> s = noneOf(e.getDeclaringClass()); //@218
        s.add(e);
        return s;
    }
    public static <E extends Enum<E>> EnumSet<E> of(E e1, E e2) {
        EnumSet<E> s = noneOf(e1.getDeclaringClass());
        s.add(e1);
        s.add(e2);
        return s;
    }
    public static <E extends Enum<E>> EnumSet<E> of(E e1, E e2, E e3) {
        EnumSet<E> s = noneOf(e1.getDeclaringClass());
        s.add(e1);
        s.add(e2);
        s.add(e3);
        return s;
    }
    public static <E extends Enum<E>> EnumSet<E> of(E e1, E e2, E e3, E e4) {
        EnumSet<E> s = noneOf(e1.getDeclaringClass());
        s.add(e1);
        s.add(e2);
        s.add(e3);
        s.add(e4);
        return s;
    }
    public static <E extends Enum<E>> EnumSet<E> of(E e1, E e2, E e3, E e4, E e5) {
        EnumSet<E> s = noneOf(e1.getDeclaringClass());
        s.add(e1);
        s.add(e2);
        s.add(e3);
        s.add(e4);
        s.add(e5);
        return s;
    }
    public static <E extends Enum<E>> EnumSet<E> of(E first, E... rest) {
        EnumSet<E> s = noneOf(first.getDeclaringClass());
        s.add(first);
        for (E e : rest) s.add(e);
        return s;
    }
    public static <E extends Enum<E>> EnumSet<E> range(E from, E to) {
        if (from.compareTo(to) > 0) //@363
            throw new IllegalArgumentException(from + " > " + to); //@364
        EnumSet<E> s = noneOf(from.getDeclaringClass());
        for (int i = from.ordinal(); i <= to.ordinal(); i++) s.bits[i >>> 6] |= 1L << i;
        return s;
    }
    public EnumSet<E> clone() {
        RegularEnumSet<E> c = new RegularEnumSet<E>(elementType, universe);
        c.bits = bits.clone();
        return c;
    }
}
