package java.lang;

public class Object {
    public Object() { }
    protected native Object clone();
    public boolean equals(Object a) {
        return this == a;
    }
    protected native void finalize();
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
    public final native void wait();
    public final native void wait(long a);
    public final native void wait(long a, int b);
}
