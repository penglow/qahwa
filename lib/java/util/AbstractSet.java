package java.util;

public abstract class AbstractSet<E> extends AbstractCollection<E> implements Set<E> {
    protected AbstractSet() { }

    public boolean equals(Object o) {
        if (o == this) return true;
        if (!(o instanceof Set)) return false;
        Collection<?> c = (Collection<?>) o;
        if (c.size() != size()) return false; //@92
        try {
            return containsAll(c); //@95
        } catch (ClassCastException e) {
            return false;
        } catch (NullPointerException e) {
            return false;
        }
    }
    public int hashCode() {
        int h = 0;
        for (E e : this) h += (e == null ? 0 : e.hashCode()); //@124
        return h;
    }
    public boolean removeAll(Collection<?> c) {
        Objects.requireNonNull(c); //@167
        boolean modified = false;
        if (size() > c.size()) { //@170
            for (Iterator<?> i = c.iterator(); i.hasNext(); ) //@171
                modified |= remove(i.next()); //@172
        } else {
            for (Iterator<?> i = iterator(); i.hasNext(); ) {
                if (c.contains(i.next())) { //@175
                    i.remove();
                    modified = true;
                }
            }
        }
        return modified;
    }
}
