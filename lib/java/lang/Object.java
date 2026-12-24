package java.lang;

public class Object {
    public Object() { }
    protected native Object clone();
    public native boolean equals(Object a);
    protected native void finalize();
    public final native Class getClass();
    public native int hashCode();
    public final native void notify();
    public final native void notifyAll();
    public native String toString();
    public final native void wait();
    public final native void wait(long a);
    public final native void wait(long a, int b);
}
