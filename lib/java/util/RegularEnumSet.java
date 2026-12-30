package java.util;

final class RegularEnumSet<E extends Enum<E>> extends EnumSet<E> {
    RegularEnumSet(Class<E> elementType, E[] universe) {
        this.elementType = elementType;
        this.universe = universe;
        bits = new long[(universe.length + 63) >>> 6];
    }
    public int size() {
        int n = 0;
        for (int i = 0; i < bits.length; i++) n += Long.bitCount(bits[i]);
        return n;
    }
    public boolean add(E e) {
        if (e == null) e.getClass(); //@399
        if (e.getDeclaringClass() != elementType)
            throw new ClassCastException("class " + e.getClass().getName() + " != class " + elementType.getName()); //@401
        int i = e.ordinal();
        if ((bits[i >>> 6] & (1L << i)) != 0) return false;
        bits[i >>> 6] |= 1L << i;
        return true;
    }
    public boolean contains(Object o) {
        if (!(o instanceof Enum)) return false;
        Enum e = (Enum) o;
        int i = e.ordinal();
        return e.getDeclaringClass() == elementType && (bits[i >>> 6] & (1L << i)) != 0;
    }
    public boolean remove(Object o) {
        if (!contains(o)) return false;
        int i = ((Enum) o).ordinal();
        bits[i >>> 6] &= ~(1L << i);
        return true;
    }
    public Iterator<E> iterator() {
        return new It<E>(this);
    }
    static final class It<E extends Enum<E>> implements Iterator<E> {
        final RegularEnumSet<E> set;
        final long[] left;
        int index = -1;
        It(RegularEnumSet<E> set) {
            this.set = set;
            left = set.bits.clone();
        }
        public boolean hasNext() {
            for (int i = 0; i < left.length; i++) if (left[i] != 0) return true;
            return false;
        }
        public E next() {
            for (int i = 0; i < left.length; i++) {
                if (left[i] != 0) {
                    int b = Long.numberOfTrailingZeros(left[i]);
                    left[i] &= left[i] - 1;
                    index = (i << 6) + b;
                    return set.universe[index];
                }
            }
            throw new NoSuchElementException();
        }
        public void remove() {
            if (index < 0) throw new IllegalStateException();
            set.bits[index >>> 6] &= ~(1L << index);
            index = -1;
        }
    }
}
