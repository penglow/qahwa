package java.util;

public abstract class AbstractQueue<E> extends AbstractCollection<E> implements Queue<E> {
    protected AbstractQueue() { }

    public boolean add(E e) {
        if (offer(e)) return true;
        Fail.raise(new IllegalStateException("Queue full"), ""); //@98
        return false;
    }
    public E remove() {
        E e = poll();
        if (e != null) return e;
        Fail.element(); //@117
        return null;
    }
    public E element() {
        E e = peek();
        if (e != null) return e;
        Fail.element(); //@136
        return null;
    }
    public void clear() {
        while (poll() != null) { }
    }
    public boolean addAll(Collection<? extends E> c) {
        if (c == null) Fail.nothing(null); //@182
        if (c == this) Fail.argument(null); //@184
        boolean changed = false;
        for (E e : c) if (add(e)) changed = true; //@187
        return changed;
    }
}
