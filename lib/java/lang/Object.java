package java.lang;

public class Object {
    public Object() { }
    protected Object clone() throws CloneNotSupportedException {
        Object c = Mem.copyObject(this);
        if (c == null) throw new CloneNotSupportedException(getClass().getName());
        return c;
    }
    public boolean equals(Object a) {
        return this == a;
    }
    protected native void finalize() throws Throwable;
    public final Class<?> getClass() {
        return Class.of(Mem.number(this));
    }
    public int hashCode() {
        return System.identityHashCode(this);
    }
    public final native void notify();
    public final native void notifyAll();
    public String toString() {
        return getClass().getName() + "@" + Integer.toHexString(hashCode());
    }
    public final native void wait() throws InterruptedException;
    public final native void wait(long a) throws InterruptedException;
    public final native void wait(long a, int b) throws InterruptedException;
}
