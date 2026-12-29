package java.util;

public interface Enumeration<E> {
    boolean hasMoreElements();
    E nextElement();
    default Iterator<E> asIterator() {
        return new Vector.Rest<E>(this);
    }
}
